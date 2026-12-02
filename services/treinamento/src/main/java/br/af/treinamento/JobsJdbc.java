package br.af.treinamento;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import tools.jackson.databind.json.JsonMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class JobsJdbc implements Treinamentos.Jobs {
    private final JdbcClient banco;
    private static final JsonMapper JSON = JsonMapper.builder().build();
    record Pendente(UUID eventId, UUID jobId, String dataset, Instant criadoEm) { }

    JobsJdbc(JdbcClient banco) { this.banco = banco; }

    @Override
    @Transactional
    public Treinamentos.Job registrar(String gestor, String chave, String dataset, UUID jobOrigemId) {
        var novo = banco.sql("""
                insert into af_jobs(id, gestor, chave, dataset, job_origem_id, status)
                values (?, ?, ?, ?, ?, 'PENDENTE')
                on conflict (gestor, chave) do nothing returning *
                """).param(UUID.randomUUID()).param(gestor).param(chave).param(dataset).param(jobOrigemId)
                .query(JobsJdbc::mapear).optional();
        if (novo.isEmpty()) {
            var existente = banco.sql("select * from af_jobs where gestor = ? and chave = ?")
                    .param(gestor).param(chave).query(JobsJdbc::mapear).single();
            if (!existente.versaoDataset().equals(dataset) || !Objects.equals(existente.jobOrigemId(), jobOrigemId)) {
                throw new Treinamentos.ChaveEmUso();
            }
            return existente;
        }
        banco.sql("insert into af_outbox(event_id, job_id, dataset) values (?, ?, ?)")
                .param(UUID.randomUUID()).param(novo.get().jobId()).param(dataset).update();
        return novo.get();
    }

    @Override
    public List<Treinamentos.Job> listar(String gestor) {
        return banco.sql("select * from af_jobs where gestor = ? order by criado_em desc, id")
                .param(gestor).query(JobsJdbc::mapear).list();
    }

    @Override
    public Optional<Treinamentos.Job> buscar(String gestor, UUID id) {
        return banco.sql("select * from af_jobs where gestor = ? and id = ?")
                .param(gestor).param(id).query(JobsJdbc::mapear).optional();
    }

    @Override
    public void aplicar(Treinamentos.Resultado evento, Treinamentos.Status estado) {
        banco.sql("""
                update af_jobs set status = :novo, modelo = :modelo, acuracia = :acuracia,
                    codigo_erro = :erro, metricas_por_classe = cast(:metricas as jsonb), atualizado_em = now()
                where id = :id and (status = 'PENDENTE'
                    or (status = 'EM_EXECUCAO' and :novo in ('CONCLUIDO', 'FALHOU')))
                """).param("novo", estado.name())
                .param("modelo", estado == Treinamentos.Status.CONCLUIDO ? evento.versaoModelo() : null)
                .param("acuracia", estado == Treinamentos.Status.CONCLUIDO ? evento.acuracia() : null)
                .param("metricas", estado == Treinamentos.Status.CONCLUIDO && evento.metricasPorClasse() != null
                        ? JSON.writeValueAsString(evento.metricasPorClasse()) : null)
                .param("erro", estado == Treinamentos.Status.FALHOU ? evento.codigoErro() : null)
                .param("id", evento.jobId()).update();
    }

    List<Pendente> pendentes() {
        return banco.sql("""
                select event_id, job_id, dataset, criado_em from af_outbox
                where enviado_em is null order by criado_em, event_id limit 20
                """).query((rs, n) -> new Pendente(rs.getObject("event_id", UUID.class),
                rs.getObject("job_id", UUID.class), rs.getString("dataset"), instante(rs, "criado_em"))).list();
    }

    void confirmado(UUID eventId) {
        banco.sql("update af_outbox set enviado_em = now() where event_id = ? and enviado_em is null")
                .param(eventId).update();
    }

    private static Treinamentos.Job mapear(ResultSet rs, int linha) throws SQLException {
        return new Treinamentos.Job(rs.getObject("id", UUID.class), rs.getString("dataset"),
                Treinamentos.Status.valueOf(rs.getString("status")), rs.getString("modelo"),
                rs.getObject("acuracia", Double.class), rs.getString("codigo_erro"),
                instante(rs, "criado_em"), instante(rs, "atualizado_em"), rs.getObject("job_origem_id", UUID.class),
                metricas(rs.getString("metricas_por_classe")));
    }

    private static List<Treinamentos.MetricaClasse> metricas(String valor) {
        return valor == null ? null : List.of(JSON.readValue(valor, Treinamentos.MetricaClasse[].class));
    }

    private static Instant instante(ResultSet rs, String coluna) throws SQLException {
        return rs.getObject(coluna, OffsetDateTime.class).toInstant();
    }
}
