package br.af.ia;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.StringJoiner;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Repository;

@Repository
class CorpusPgvector implements Orientacao.Indice {
    private static final Logger LOG = LoggerFactory.getLogger(CorpusPgvector.class);
    private final JdbcClient banco;
    private final EmbeddingModel embeddings;
    private final double limiar;
    private record Temas(String id, String[] termos) { }

    CorpusPgvector(JdbcClient banco, EmbeddingModel embeddings, @Value("${af.rag.limiar}") double limiar) {
        this.banco = banco;
        this.embeddings = embeddings;
        this.limiar = limiar;
    }

    @Scheduled(initialDelay = 2000, fixedDelay = 12000)
    void indexar() {
        var fontes = banco.sql("select * from af_fontes where embedding is null order by id")
                .query(CorpusPgvector::fonte).list();
        for (var fonte : fontes) {
            try {
                var vetor = vetor("search_document: " + fonte.titulo() + " " + fonte.trecho());
                banco.sql("update af_fontes set embedding = cast(? as vector) where id = ? and embedding is null")
                        .param(vetor).param(fonte.id()).update();
                LOG.info("Fonte indexada: {}", fonte.id());
            } catch (RuntimeException exception) {
                LOG.info("Indexação aguardando modelo de embeddings ({})", exception.getClass().getSimpleName());
                return;
            }
        }
    }

    @Override
    public List<Orientacao.Fonte> prontas() {
        return banco.sql("select * from af_fontes where embedding is not null order by titulo")
                .query(CorpusPgvector::fonte).list();
    }

    @Override
    public List<Orientacao.Fonte> recuperar(String consulta, Set<String> guias) {
        if (prontas().isEmpty()) {
            throw new Orientacao.Indisponivel("As fontes ainda estão sendo indexadas.");
        }
        var temasDaConsulta = Arrays.stream(Normalizer.normalize(consulta.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").split("[^a-z0-9]+")).collect(Collectors.toSet());
        var candidatas = banco.sql("select id, temas from af_fontes where embedding is not null")
                .query((rs, linha) -> new Temas(rs.getString("id"), (String[]) rs.getArray("temas").getArray()))
                .list().stream()
                .filter(fonte -> Arrays.stream(fonte.termos()).anyMatch(temasDaConsulta::contains))
                .map(Temas::id)
                .filter(id -> guias.isEmpty() || guias.contains(id))
                .toList();
        if (candidatas.isEmpty()) {
            return List.of();
        }
        String consultaVetorial;
        try {
            consultaVetorial = vetor("search_query: " + consulta);
        } catch (RuntimeException exception) {
            throw new Orientacao.Indisponivel("Modelo de embeddings indisponível.", exception);
        }
        return banco.sql("""
                select * from (
                    select id, titulo, versao, curso, trecho,
                        1 - (embedding <=> cast(:vetor as vector)) as relevancia
                    from af_fontes where embedding is not null and id in (:candidatas)
                ) resultados where relevancia >= :limiar
                order by relevancia desc, id limit 2
                """).param("vetor", consultaVetorial).param("limiar", limiar).param("candidatas", candidatas)
                .query(CorpusPgvector::fonte).list();
    }

    private String vetor(String texto) {
        var vetor = new StringJoiner(",", "[", "]");
        for (var valor : embeddings.embed(texto)) {
            vetor.add(Float.toString(valor));
        }
        return vetor.toString();
    }

    private static Orientacao.Fonte fonte(ResultSet rs, int linha) throws SQLException {
        return new Orientacao.Fonte(rs.getString("id"), rs.getString("titulo"), rs.getString("versao"),
                rs.getString("curso"), rs.getString("trecho"));
    }
}
