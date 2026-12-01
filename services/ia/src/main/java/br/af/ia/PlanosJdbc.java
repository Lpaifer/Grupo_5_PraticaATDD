package br.af.ia;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

@Repository
class PlanosJdbc implements Orientacao.Planos {
    private final JdbcClient banco;
    private record Cabecalho(UUID id, String objetivo, String titulo, Orientacao.Estado estado,
                             String ferramentas, Instant criadoEm, Instant decididoEm, Instant autorizadoEm) { }

    PlanosJdbc(JdbcClient banco) { this.banco = banco; }

    @Override
    @Transactional
    public Orientacao.Plano criar(String titular, String objetivo, String titulo, List<Orientacao.Acao> acoes,
                                 Instant autorizadoEm) {
        UUID id = UUID.randomUUID();
        banco.sql("""
                insert into af_planos(id, titular, objetivo, titulo, estado, ferramentas, autorizado_em)
                values (?, ?, ?, ?, 'RASCUNHO', 'listar_cursos,listar_historico', ?)
                """).param(id).param(titular).param(objetivo).param(titulo)
                .param(autorizadoEm.atOffset(java.time.ZoneOffset.UTC)).update();
        for (var acao : acoes) {
            banco.sql("insert into af_acoes(plano_id, id, descricao, curso_id, curso) values (?, ?, ?, ?, ?)")
                    .param(id).param(acao.id()).param(acao.descricao()).param(acao.cursoId())
                    .param(Orientacao.limitar(acao.curso(), 160)).update();
        }
        return obter(titular, id);
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public List<Orientacao.Plano> listar(String titular) {
        var cabecalhos = banco.sql("select * from af_planos where titular = ? order by criado_em desc limit 30")
                .param(titular).query(PlanosJdbc::cabecalho).list();
        return cabecalhos.stream().map(this::carregarAcoes).toList();
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Optional<Orientacao.Plano> buscar(String titular, UUID id) {
        return banco.sql("select * from af_planos where titular = ? and id = ?")
                .param(titular).param(id).query(PlanosJdbc::cabecalho).optional().map(this::carregarAcoes);
    }

    @Override
    @Transactional
    public Orientacao.Plano decidir(String titular, UUID id, Orientacao.Estado estado) {
        banco.sql("update af_planos set estado = ?, decidido_em = now() where titular = ? and id = ? and estado = 'RASCUNHO'")
                .param(estado.name()).param(titular).param(id).update();
        var plano = obter(titular, id);
        if (plano.estado() != estado) {
            throw new Orientacao.Conflito();
        }
        return plano;
    }

    @Override
    @Transactional
    public Orientacao.Plano concluir(String titular, UUID id, int acaoId) {
        // Serializa as conclusões do mesmo plano antes de ler suas ações.
        banco.sql("select id from af_planos where titular = ? and id = ? for update")
                .param(titular).param(id).query(UUID.class).optional().orElseThrow(Orientacao.NaoEncontrado::new);
        var plano = obter(titular, id);
        if (plano.estado() != Orientacao.Estado.ATIVO && plano.estado() != Orientacao.Estado.CONCLUIDO) {
            throw new Orientacao.Conflito();
        }
        var acao = plano.acoes().stream().filter(item -> item.id() == acaoId).findFirst()
                .orElseThrow(Orientacao.NaoEncontrado::new);
        if (plano.estado() == Orientacao.Estado.CONCLUIDO) {
            if (!acao.concluida()) throw new Orientacao.Conflito();
            return plano;
        }
        int alteradas = banco.sql("update af_acoes set concluida = true where plano_id = ? and id = ?")
                .param(id).param(acaoId).update();
        if (alteradas == 0) {
            throw new Orientacao.NaoEncontrado();
        }
        banco.sql("""
                update af_planos set estado = 'CONCLUIDO'
                where titular = ? and id = ? and estado = 'ATIVO'
                  and exists (select 1 from af_acoes where plano_id = af_planos.id)
                  and not exists (select 1 from af_acoes where plano_id = af_planos.id and concluida = false)
                """).param(titular).param(id).update();
        return obter(titular, id);
    }

    private Orientacao.Plano obter(String titular, UUID id) {
        return buscar(titular, id).orElseThrow(Orientacao.NaoEncontrado::new);
    }

    private Orientacao.Plano carregarAcoes(Cabecalho plano) {
        var acoes = banco.sql("select * from af_acoes where plano_id = ? order by id")
                .param(plano.id()).query((rs, n) -> new Orientacao.Acao(rs.getInt("id"), rs.getString("descricao"),
                        rs.getLong("curso_id"), rs.getString("curso"), rs.getBoolean("concluida"))).list();
        return new Orientacao.Plano(plano.id(), plano.objetivo(), plano.titulo(), plano.estado(),
                List.of(plano.ferramentas().split(",")), plano.criadoEm(), plano.decididoEm(), plano.autorizadoEm(), acoes);
    }

    private static Cabecalho cabecalho(ResultSet rs, int linha) throws SQLException {
        var decidido = rs.getObject("decidido_em", OffsetDateTime.class);
        var autorizado = rs.getObject("autorizado_em", OffsetDateTime.class);
        return new Cabecalho(rs.getObject("id", UUID.class), rs.getString("objetivo"), rs.getString("titulo"),
                Orientacao.Estado.valueOf(rs.getString("estado")), rs.getString("ferramentas"),
                rs.getObject("criado_em", OffsetDateTime.class).toInstant(),
                decidido == null ? null : decidido.toInstant(),
                autorizado == null ? null : autorizado.toInstant());
    }
}
