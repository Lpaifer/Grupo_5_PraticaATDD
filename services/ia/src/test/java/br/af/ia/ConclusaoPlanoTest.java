package br.af.ia;

import com.zaxxer.hikari.HikariDataSource;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import static org.junit.jupiter.api.Assertions.*;

class ConclusaoPlanoTest {
    private static final String MIGRACAO = "V20261202233010__af10_conclusao_do_plano.sql";
    private static final Instant AUTORIZACAO = Instant.parse("2026-12-01T18:30:12.123456Z");
    private HikariDataSource conexoes;
    private JdbcClient banco;
    private Orientacao.Planos planos;

    @BeforeEach
    void preparar() throws Exception {
        // Pool com conexões independentes e proxy transacional real, inclusive nos testes concorrentes.
        conexoes = new HikariDataSource();
        conexoes.setJdbcUrl("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;LOCK_TIMEOUT=10000");
        conexoes.setUsername("sa");
        conexoes.setPassword("");
        conexoes.setMaximumPoolSize(4);
        banco = JdbcClient.create(conexoes);
        var base = sql("V1__corpus_e_orientacao.sql");
        executar(base.substring(base.indexOf("CREATE TABLE af_planos"))
                .replace("CHECK (estado", "CONSTRAINT af_planos_estado_check CHECK (estado"));
        executar(sql("V20261201233009__af09_autorizacao_do_historico.sql"));
        executar(sql(MIGRACAO));
        planos = repositorio();
    }

    @AfterEach
    void fechar() {
        conexoes.close();
    }

    private Orientacao.Planos repositorio() {
        var transacoes = new TransactionInterceptor();
        transacoes.setTransactionManager(new DataSourceTransactionManager(conexoes));
        transacoes.setTransactionAttributeSource(new AnnotationTransactionAttributeSource());
        transacoes.afterPropertiesSet();
        var proxy = new ProxyFactory(new PlanosJdbc(banco));
        proxy.addAdvice(transacoes);
        return (Orientacao.Planos) proxy.getProxy();
    }

    @Test
    void progressoInicialParcialEFinalPersistemSemAlterarAutorizacao() {
        var plano = criar(3, Orientacao.Estado.ATIVO);
        assertEquals(new Orientacao.Progresso(3, 0, 0), plano.getProgresso());
        var parcial = planos.concluir("ana", plano.id(), 1);
        assertEquals(Orientacao.Estado.ATIVO, parcial.estado());
        assertEquals(new Orientacao.Progresso(3, 1, 33), parcial.getProgresso());
        assertEquals(parcial, repositorio().buscar("ana", plano.id()).orElseThrow());
        assertEquals(67, planos.concluir("ana", plano.id(), 2).getProgresso().percentual());
        var finalizado = planos.concluir("ana", plano.id(), 3);
        assertEquals(Orientacao.Estado.CONCLUIDO, finalizado.estado());
        assertEquals(new Orientacao.Progresso(3, 3, 100), finalizado.getProgresso());
        assertEquals(AUTORIZACAO, finalizado.autorizadoEm());
        assertEquals(plano.decididoEm(), finalizado.decididoEm());
        assertEquals(finalizado, repositorio().buscar("ana", plano.id()).orElseThrow());
        assertEquals(List.of(finalizado), repositorio().listar("ana"));
        assertEquals("CONCLUIDO", banco.sql("select estado from af_planos where id = ?")
                .param(plano.id()).query(String.class).single());
    }

    @Test
    void outroTitularNaoConsultaNemConclui() {
        var plano = criar(1, Orientacao.Estado.ATIVO);
        assertThrows(Orientacao.NaoEncontrado.class, () -> planos.concluir("bia", plano.id(), 1));
        assertTrue(planos.buscar("bia", plano.id()).isEmpty());
        assertTrue(planos.listar("bia").isEmpty());
        assertEquals(plano, planos.buscar("ana", plano.id()).orElseThrow());
        planos.concluir("ana", plano.id(), 1);
        assertThrows(Orientacao.NaoEncontrado.class, () -> planos.concluir("bia", plano.id(), 1));
    }

    @ParameterizedTest
    @EnumSource(value = Orientacao.Estado.class, names = {"RASCUNHO", "REJEITADO"})
    void bloqueiaPlanoNaoAprovado(Orientacao.Estado estado) {
        var plano = criar(1, estado);
        assertThrows(Orientacao.Conflito.class, () -> planos.concluir("ana", plano.id(), 1));
        assertEquals(plano, planos.buscar("ana", plano.id()).orElseThrow());
    }

    @Test
    void repeticaoEhIdempotenteInclusiveDepoisDaConclusaoDoPlano() {
        var plano = criar(2, Orientacao.Estado.ATIVO);
        var parcial = planos.concluir("ana", plano.id(), 1);
        assertEquals(parcial, planos.concluir("ana", plano.id(), 1));
        var finalizado = planos.concluir("ana", plano.id(), 2);
        assertEquals(finalizado, planos.concluir("ana", plano.id(), 2));
        assertEquals(finalizado, planos.concluir("ana", plano.id(), 1));
        assertThrows(Orientacao.NaoEncontrado.class, () -> planos.concluir("ana", plano.id(), 99));
    }

    @Test
    void acaoInexistenteNaoModificaPlano() {
        var plano = criar(1, Orientacao.Estado.ATIVO);
        assertThrows(Orientacao.NaoEncontrado.class, () -> planos.concluir("ana", plano.id(), 99));
        assertEquals(plano, planos.buscar("ana", plano.id()).orElseThrow());
    }

    @Test
    void falhaAoConcluirPlanoDesfazConclusaoDaAcaoNaMesmaTransacao() {
        var plano = criar(1, Orientacao.Estado.ATIVO);
        banco.sql("alter table af_planos add constraint simula_falha check (estado <> 'CONCLUIDO')").update();
        assertThrows(DataIntegrityViolationException.class, () -> planos.concluir("ana", plano.id(), 1));
        assertEquals(plano, planos.buscar("ana", plano.id()).orElseThrow());
    }

    @Test
    void conclusoesConcorrentesDeAcoesDistintasFinalizamPlano() throws Exception {
        var plano = criar(2, Orientacao.Estado.ATIVO);
        concorrentes(plano.id(), 1, 2);
        var salvo = planos.buscar("ana", plano.id()).orElseThrow();
        assertEquals(Orientacao.Estado.CONCLUIDO, salvo.estado());
        assertEquals(new Orientacao.Progresso(2, 2, 100), salvo.getProgresso());
    }

    @Test
    void repeticoesConcorrentesDaUltimaAcaoSaoIdempotentes() throws Exception {
        var plano = criar(1, Orientacao.Estado.ATIVO);
        concorrentes(plano.id(), 1, 1);
        var salvo = planos.buscar("ana", plano.id()).orElseThrow();
        assertEquals(Orientacao.Estado.CONCLUIDO, salvo.estado());
        assertEquals(new Orientacao.Progresso(1, 1, 100), salvo.getProgresso());
    }

    private void concorrentes(UUID id, int primeira, int segunda) throws Exception {
        var prontas = new CountDownLatch(2);
        var inicio = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var resultados = List.of(primeira, segunda).stream().map(acao -> executor.submit(() -> {
                prontas.countDown();
                assertTrue(inicio.await(5, TimeUnit.SECONDS));
                return planos.concluir("ana", id, acao);
            })).toList();
            assertTrue(prontas.await(5, TimeUnit.SECONDS));
            inicio.countDown();
            for (var resultado : resultados) assertNotNull(resultado.get(15, TimeUnit.SECONDS));
        } finally {
            inicio.countDown();
        }
    }

    @Test
    void migracaoCorrigeSomenteAtivosAntigosComTodasAsAcoesConcluidas() throws Exception {
        var completo = criar(2, Orientacao.Estado.ATIVO);
        var parcial = criar(2, Orientacao.Estado.ATIVO);
        var vazio = criar(0, Orientacao.Estado.ATIVO);
        var rascunho = criar(1, Orientacao.Estado.RASCUNHO);
        var rejeitado = criar(1, Orientacao.Estado.REJEITADO);
        for (var plano : List.of(completo, rascunho, rejeitado)) {
            banco.sql("update af_acoes set concluida = true where plano_id = ?").param(plano.id()).update();
        }
        banco.sql("update af_acoes set concluida = true where plano_id = ? and id = 1").param(parcial.id()).update();
        banco.sql("update af_planos set autorizado_em = null where id = ?").param(completo.id()).update();
        executar(sql(MIGRACAO));
        var migrado = planos.buscar("ana", completo.id()).orElseThrow();
        assertEquals(Orientacao.Estado.CONCLUIDO, migrado.estado());
        assertNull(migrado.autorizadoEm());
        assertEquals(completo.decididoEm(), migrado.decididoEm());
        for (var plano : List.of(parcial, vazio, rascunho, rejeitado)) {
            assertEquals(plano.estado(), planos.buscar("ana", plano.id()).orElseThrow().estado());
        }
        assertThrows(DataIntegrityViolationException.class,
                () -> banco.sql("update af_planos set estado = 'INVALIDO' where id = ?").param(vazio.id()).update());
    }

    private Orientacao.Plano criar(int quantidade, Orientacao.Estado estado) {
        var acoes = IntStream.rangeClosed(1, quantidade)
                .mapToObj(i -> new Orientacao.Acao(i, "Praticar " + i, 1, "Curso", false)).toList();
        var plano = planos.criar("ana", "Objetivo", "Plano", acoes, AUTORIZACAO);
        return estado == Orientacao.Estado.RASCUNHO ? plano : planos.decidir("ana", plano.id(), estado);
    }

    private String sql(String arquivo) throws Exception {
        try (var recurso = getClass().getResourceAsStream("/db/migration/" + arquivo)) {
            return new String(recurso.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private void executar(String sql) {
        // Adapta somente o alias de tipo do PostgreSQL para H2, sem alterar os arquivos de produção.
        for (var comando : sql.replace("timestamptz", "timestamp with time zone").split(";")) {
            if (!comando.isBlank()) banco.sql(comando).update();
        }
    }
}
