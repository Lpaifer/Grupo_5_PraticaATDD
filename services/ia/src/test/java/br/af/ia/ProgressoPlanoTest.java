package br.af.ia;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ProgressoPlanoTest {
    @ParameterizedTest
    @CsvSource({"0,0,0", "3,0,0", "3,1,33", "3,2,67", "3,3,100"})
    void calculaResumoSemDividirPorZero(int total, int concluidas, int percentual) {
        var acoes = IntStream.range(0, total)
                .mapToObj(i -> new Orientacao.Acao(i + 1, "Praticar", 1, "Curso", i < concluidas)).toList();
        var plano = new Orientacao.Plano(UUID.randomUUID(), "Objetivo", "Plano", Orientacao.Estado.ATIVO,
                List.of(), Instant.now(), null, null, acoes);
        assertEquals(new Orientacao.Progresso(total, concluidas, percentual), plano.getProgresso());
    }
}
