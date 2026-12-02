package org.example.grupo_5_praticaatdd.af;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@Profile("af")
class AvaliacoesJdbc implements Competencias.Avaliacoes {
    private final JdbcClient banco;

    AvaliacoesJdbc(JdbcClient banco) { this.banco = banco; }

    @Override
    public Competencias.Avaliacao salvar(String titular, String competencia, Competencias.Notas notas) {
        return banco.sql("""
                insert into af_avaliacoes(titular, competencia, teoria, pratica, aplicacao)
                values (?, ?, ?, ?, ?) returning *
                """).param(titular).param(competencia).param(notas.teoria()).param(notas.pratica())
                .param(notas.aplicacao()).query(AvaliacoesJdbc::mapear).single();
    }

    @Override
    public List<Competencias.Avaliacao> listar(String titular) {
        return banco.sql("select * from af_avaliacoes where titular = ? order by criada_em desc, id desc")
                .param(titular).query(AvaliacoesJdbc::mapear).list();
    }

    @Override
    public Optional<Competencias.Avaliacao> buscar(String titular, long id) {
        return banco.sql("select * from af_avaliacoes where titular = ? and id = ?")
                .param(titular).param(id).query(AvaliacoesJdbc::mapear).optional();
    }

    @Override
    @org.springframework.transaction.annotation.Transactional
    public Competencias.Avaliacao classificar(String titular, long id, Competencias.Previsao previsao, Instant instante) {
        var atual = banco.sql("""
                update af_avaliacoes set nivel = ?, versao_modelo = ?, classificada_em = ?, probabilidade = ?
                where titular = ? and id = ? returning *
                """).param(previsao.nivel().name()).param(previsao.versaoModelo())
                .param(OffsetDateTime.ofInstant(instante, ZoneOffset.UTC)).param(previsao.probabilidade()).param(titular).param(id)
                .query(AvaliacoesJdbc::mapear).optional().orElseThrow(Competencias.NaoEncontrada::new);
        banco.sql("""
                insert into af_classificacoes(avaliacao_id, nivel, versao_modelo, probabilidade, classificada_em)
                select id, nivel, versao_modelo, probabilidade, classificada_em from af_avaliacoes where id = ?
                """).param(id).update();
        return atual;
    }

    @Override
    public List<Competencias.Classificacao> classificacoes(String titular, long id) {
        return banco.sql("""
                select c.* from af_classificacoes c join af_avaliacoes a on a.id = c.avaliacao_id
                where a.titular = ? and a.id = ? order by c.id desc
                """).param(titular).param(id).query((rs, linha) -> {
                    var instante = rs.getObject("classificada_em", OffsetDateTime.class);
                    return new Competencias.Classificacao(rs.getLong("id"), Competencias.Nivel.valueOf(rs.getString("nivel")),
                            rs.getString("versao_modelo"), instante == null ? null : instante.toInstant(),
                            rs.getObject("probabilidade", Double.class));
                }).list();
    }

    private static Competencias.Avaliacao mapear(ResultSet rs, int linha) throws SQLException {
        var nivel = rs.getString("nivel");
        var classificada = rs.getObject("classificada_em", OffsetDateTime.class);
        return new Competencias.Avaliacao(rs.getLong("id"), rs.getString("competencia"),
                new Competencias.Notas(rs.getInt("teoria"), rs.getInt("pratica"), rs.getInt("aplicacao")),
                rs.getObject("criada_em", OffsetDateTime.class).toInstant(),
                nivel == null ? null : Competencias.Nivel.valueOf(nivel), rs.getString("versao_modelo"),
                classificada == null ? null : classificada.toInstant(), rs.getObject("probabilidade", Double.class));
    }
}
