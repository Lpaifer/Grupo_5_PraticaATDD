package br.af.ia;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import static org.junit.jupiter.api.Assertions.*;

class PlanosJdbcTest {
    private JdbcClient banco;
    private PlanosJdbc planos;
    private SingleConnectionDataSource conexao;
    private final UUID antigo = UUID.randomUUID();
    private final Instant autorizacao = Instant.parse("2026-12-01T18:30:12.123456Z");

    @BeforeEach
    void preparar() throws Exception {
        conexao = new SingleConnectionDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL", "sa", "", true);
        banco = JdbcClient.create(conexao);
        // Apenas as tabelas de planos: o corpus utiliza a extensão pgvector do PostgreSQL.
        executar(sql("V1__corpus_e_orientacao.sql").split("CREATE TABLE af_planos", 2)[1]
                .transform(restante -> "CREATE TABLE af_planos" + restante)
                .replace("CHECK (estado", "CONSTRAINT af_planos_estado_check CHECK (estado"));
        banco.sql("insert into af_planos(id, titular, objetivo, titulo, estado, ferramentas) "
                + "values (?, 'ana', 'Antigo', 'Antigo', 'RASCUNHO', 'listar_historico')").param(antigo).update();
        executar(sql("V20261201233009__af09_autorizacao_do_historico.sql"));
        executar(sql("V20261202233010__af10_conclusao_do_plano.sql"));
        planos = new PlanosJdbc(banco);
    }

    @AfterEach
    void fechar() {
        conexao.destroy();
    }

    @Test
    void persisteERecuperaAutorizacaoSemAlterarNasDecisoesEConclusoes() {
        var plano = criar();
        assertEquals(autorizacao, plano.autorizadoEm());
        assertEquals(autorizacao, planos.buscar("ana", plano.id()).orElseThrow().autorizadoEm());
        assertEquals(autorizacao, planos.listar("ana").stream()
                .filter(p -> p.id().equals(plano.id())).findFirst().orElseThrow().autorizadoEm());
        assertEquals(autorizacao, planos.decidir("ana", plano.id(), Orientacao.Estado.ATIVO).autorizadoEm());
        assertEquals(autorizacao, planos.concluir("ana", plano.id(), 1).autorizadoEm());
        assertEquals("ana", banco.sql("select titular from af_planos where id = ?")
                .param(plano.id()).query(String.class).single());
    }

    @Test
    void migracaoPreservaPlanoAntigoSemInventarData() {
        assertNull(planos.buscar("ana", antigo).orElseThrow().autorizadoEm());
        assertNull(planos.decidir("ana", antigo, Orientacao.Estado.REJEITADO).autorizadoEm());
    }

    @Test
    void outroTitularNaoConsultaNemModificaPlano() {
        var plano = criar();
        assertTrue(planos.buscar("bia", plano.id()).isEmpty());
        assertTrue(planos.listar("bia").isEmpty());
        assertThrows(Orientacao.NaoEncontrado.class,
                () -> planos.decidir("bia", plano.id(), Orientacao.Estado.ATIVO));
        assertThrows(Orientacao.NaoEncontrado.class, () -> planos.concluir("bia", plano.id(), 1));
        assertEquals(Orientacao.Estado.RASCUNHO, planos.buscar("ana", plano.id()).orElseThrow().estado());
        assertEquals(autorizacao, planos.buscar("ana", plano.id()).orElseThrow().autorizadoEm());
    }

    private Orientacao.Plano criar() {
        return planos.criar("ana", "Objetivo", "Plano",
                List.of(new Orientacao.Acao(1, "Praticar", 1, "Curso", false)), autorizacao);
    }

    private String sql(String arquivo) throws Exception {
        try (var recurso = getClass().getResourceAsStream("/db/migration/" + arquivo)) {
            return new String(recurso.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private void executar(String sql) {
        // H2 exige a grafia SQL padrão; produção executa o arquivo original em PostgreSQL.
        for (var comando : sql.replace("timestamptz", "timestamp with time zone").split(";")) {
            if (!comando.isBlank()) banco.sql(comando).update();
        }
    }
}
