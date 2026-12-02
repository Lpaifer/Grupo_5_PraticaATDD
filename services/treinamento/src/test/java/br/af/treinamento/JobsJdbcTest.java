package br.af.treinamento;

import java.util.List;
import java.util.Properties;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "AF_TEST_DATABASE_URL", matches = ".+")
class JobsJdbcTest {
    @Test
    void migraJobAntigoEPreservaMetricasDoWorkerAposReentrega() throws Exception {
        var url = System.getenv("AF_TEST_DATABASE_URL");
        var usuario = System.getenv().getOrDefault("AF_TEST_DATABASE_USER", "postgres");
        var senha = System.getenv().getOrDefault("AF_TEST_DATABASE_PASSWORD", "");
        var admin = new JdbcTemplate(new DriverManagerDataSource(url, usuario, senha));
        var schema = "teste_metricas_" + UUID.randomUUID().toString().replace("-", "");
        admin.execute("create schema " + schema);
        try {
            var ds = new DriverManagerDataSource(url, usuario, senha);
            var propriedades = new Properties();
            propriedades.setProperty("currentSchema", schema);
            ds.setConnectionProperties(propriedades);
            var sql = new JdbcTemplate(ds);
            Flyway.configure().dataSource(ds).defaultSchema(schema).target("2").load().migrate();
            var antigo = UUID.randomUUID();
            sql.update("insert into af_jobs(id, gestor, chave, dataset, status) values (?, ?, ?, ?, ?)",
                    antigo, "gestor", "antigo", "comunicacao-v1", "CONCLUIDO");
            Flyway.configure().dataSource(ds).defaultSchema(schema).load().migrate();
            var jdbc = new JobsJdbc(JdbcClient.create(ds));
            assertNull(jdbc.buscar("gestor", antigo).orElseThrow().metricasPorClasse());
            assertTrue(jdbc.buscar("outro", antigo).isEmpty());

            var json = JsonMapper.builder().build();
            var recurso = getClass().getResourceAsStream("/resultado-por-classe.json");
            assertNotNull(recurso);
            Treinamentos.Resultado evento;
            try (recurso) {
                evento = json.readValue(recurso, Treinamentos.Resultado.class);
            }
            sql.update("insert into af_jobs(id, gestor, chave, dataset, status) values (?, ?, ?, ?, ?)",
                    evento.jobId(), "gestor", "novo", "comunicacao-v2", "EM_EXECUCAO");
            var casos = new Treinamentos(jdbc);
            casos.aplicar(evento);
            casos.aplicar(evento);
            casos.aplicar(new Treinamentos.Resultado(UUID.randomUUID(), evento.jobId(), "training.failed.v1",
                    evento.ocorridoEm(), null, null, "TREINO_FALHOU", null));
            var recuperado = new JobsJdbc(JdbcClient.create(ds)).buscar("gestor", evento.jobId()).orElseThrow();
            assertEquals(Treinamentos.Status.CONCLUIDO, recuperado.status());
            assertEquals(evento.metricasPorClasse(), recuperado.metricasPorClasse());
            assertEquals(evento.acuracia(), recuperado.acuracia());
            assertEquals(2, jdbc.listar("gestor").size());
            assertTrue(jdbc.listar("outro").isEmpty());
            var resposta = json.readTree(json.writeValueAsString(recuperado));
            assertEquals(3, resposta.get("metricasPorClasse").size());
            assertEquals(List.of("BASICO", "INTERMEDIARIO", "AVANCADO"),
                    recuperado.metricasPorClasse().stream().map(Treinamentos.MetricaClasse::nivel).toList());
        } finally {
            admin.execute("drop schema " + schema + " cascade");
        }
    }
}
