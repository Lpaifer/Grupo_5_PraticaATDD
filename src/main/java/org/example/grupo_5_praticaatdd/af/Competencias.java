package org.example.grupo_5_praticaatdd.af;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

final class Competencias {
    enum Nivel { BASICO, INTERMEDIARIO, AVANCADO }

    record Notas(int teoria, int pratica, int aplicacao) {
        Notas {
            if (invalida(teoria) || invalida(pratica) || invalida(aplicacao)) {
                throw new IllegalArgumentException("As notas devem estar entre 0 e 10");
            }
        }

        private static boolean invalida(int nota) { return nota < 0 || nota > 10; }
    }

    record Previsao(Nivel nivel, String versaoModelo, Double probabilidade) { }
    record Avaliacao(long id, String competencia, Notas notas, Instant criadaEm, Nivel nivel,
                     String versaoModelo, Instant classificadaEm, Double probabilidade) { }
    record Classificacao(long id, Nivel nivel, String versaoModelo, Instant classificadaEm, Double probabilidade) { }

    interface Avaliacoes {
        Avaliacao salvar(String titular, String competencia, Notas notas);
        List<Avaliacao> listar(String titular);
        List<Classificacao> classificacoes(String titular, long id);
        Optional<Avaliacao> buscar(String titular, long id);
        Avaliacao classificar(String titular, long id, Previsao previsao, Instant instante);
    }

    interface Modelo {
        Previsao prever(Notas notas);
    }

    private final Avaliacoes avaliacoes;
    private final Modelo modelo;

    Competencias(Avaliacoes avaliacoes, Modelo modelo) {
        this.avaliacoes = avaliacoes;
        this.modelo = modelo;
    }

    Avaliacao registrar(String titular, String competencia, Notas notas) {
        if (!"COMUNICACAO".equals(competencia)) {
            throw new IllegalArgumentException("Competência não cadastrada");
        }
        return avaliacoes.salvar(titular, competencia, notas);
    }

    List<Avaliacao> historico(String titular) {
        return avaliacoes.listar(titular);
    }

    Avaliacao buscar(String titular, long id) {
        return avaliacoes.buscar(titular, id).orElseThrow(NaoEncontrada::new);
    }

    List<Classificacao> classificacoes(String titular, long id) {
        buscar(titular, id);
        return avaliacoes.classificacoes(titular, id);
    }

    Avaliacao classificar(String titular, long id) {
        var avaliacao = buscar(titular, id);
        var resultado = modelo.prever(avaliacao.notas());
        return avaliacoes.classificar(titular, id, resultado, Instant.now());
    }

    static final class NaoEncontrada extends RuntimeException { }

    static final class ModeloIndisponivel extends RuntimeException {
        ModeloIndisponivel(Throwable causa) { super(causa); }
    }
}
