package org.example.grupo_5_praticaatdd.af;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.Executors;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import static org.junit.jupiter.api.Assertions.*;

class HistoricoPostgresIT {
    @Test
    void migraLegadoSerializaReclassificacoesEReverteFalha() throws Exception {
        var url = System.getenv().getOrDefault("CI_DATABASE_URL", "jdbc:postgresql://localhost:55436/gamificacao_ci");
        var user = System.getenv().getOrDefault("CI_DATABASE_USER", "gamificacao");
        var senha = System.getenv().getOrDefault("CI_DATABASE_PASSWORD", "gamificacao_ci");
        var schema = "af_it_" + UUID.randomUUID().toString().replace("-", "");
        var admin = JdbcClient.create(new DriverManagerDataSource(url, user, senha));
        admin.sql("create schema " + schema).update();
        try {
            var ds = new DriverManagerDataSource(url + (url.contains("?") ? "&" : "?") + "currentSchema=" + schema, user, senha);
            var config = Flyway.configure().dataSource(ds).schemas(schema).locations("classpath:db/af-aprendizagem");
            config.target("1").load().migrate();
            var jdbc = JdbcClient.create(ds);
            jdbc.sql("insert into af_contas(login,nome,senha_hash,perfil) values ('ana','Ana','x','COLABORADOR')").update();
            var id = jdbc.sql("""
                    insert into af_avaliacoes(titular,competencia,teoria,pratica,aplicacao,nivel)
                    values ('ana','COMUNICACAO',5,6,7,'BASICO') returning id
                    """).query(Long.class).single();
            config.target("latest").load().migrate();
            var proxy = new ProxyFactory(new AvaliacoesJdbc(jdbc));
            var transacao = new TransactionInterceptor();
            transacao.setTransactionManager(new JdbcTransactionManager(ds));
            transacao.setTransactionAttributeSource(new AnnotationTransactionAttributeSource());
            proxy.addAdvice(transacao);
            var repo = (Competencias.Avaliacoes) proxy.getProxy();
            var legado = repo.classificacoes("ana", id).getFirst();
            assertNull(legado.probabilidade());
            assertNull(legado.classificadaEm());
            assertTrue(repo.classificacoes("bruno", id).isEmpty());
            var instante = Instant.EPOCH;
            var previsao = new Competencias.Previsao(Competencias.Nivel.AVANCADO, "teste", 0.85);
            try (var pool = Executors.newFixedThreadPool(2)) {
                var primeira = pool.submit(() -> repo.classificar("ana", id, previsao, instante));
                var segunda = pool.submit(() -> repo.classificar("ana", id, previsao, instante));
                primeira.get();
                segunda.get();
            }
            var registros = repo.classificacoes("ana", id);
            assertEquals(3, registros.size());
            assertTrue(registros.get(0).id() > registros.get(1).id());
            var atual = repo.buscar("ana", id).orElseThrow();
            assertEquals(registros.getFirst().probabilidade(), atual.probabilidade());
            jdbc.sql("alter table af_classificacoes add check (versao_modelo <> 'rejeitada')").update();
            var rejeitada = new Competencias.Previsao(Competencias.Nivel.BASICO, "rejeitada", 0.5);
            assertThrows(DataAccessException.class, () -> repo.classificar("ana", id, rejeitada, instante));
            assertEquals(atual, repo.buscar("ana", id).orElseThrow());
            assertEquals(registros, repo.classificacoes("ana", id));
        } finally {
            admin.sql("drop schema " + schema + " cascade").update();
        }
    }
}
