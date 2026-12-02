package br.af.treinamento;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class TreinamentosTest {
    private final Treinamentos.Jobs jobs = mock(Treinamentos.Jobs.class);
    private final Treinamentos casos = new Treinamentos(jobs);

    @Test
    void rejeitaDatasetDesconhecidoAntesDeRegistrar() {
        assertThrows(IllegalArgumentException.class, () -> casos.solicitar("gestor", "chave", "externo"));
        verifyNoInteractions(jobs);
    }

    @Test
    void rejeitaResultadoQueAtivaModeloDeOutroJob() {
        var evento = new Treinamentos.Resultado(UUID.randomUUID(), UUID.randomUUID(), "training.completed.v1",
                Instant.EPOCH, "ml-" + UUID.randomUUID(), 0.91, null, null);
        assertThrows(IllegalArgumentException.class, () -> casos.aplicar(evento));
        verifyNoInteractions(jobs);
    }

    @Test
    void novaTentativaUsaOMesmoDatasetEVinculaAFalhaOriginal() {
        var origem = job(Treinamentos.Status.FALHOU, null);
        var tentativa = job(Treinamentos.Status.PENDENTE, origem.jobId());
        when(jobs.buscar("gestor", origem.jobId())).thenReturn(Optional.of(origem));
        when(jobs.registrar("gestor", "retentativa", origem.versaoDataset(), origem.jobId())).thenReturn(tentativa);

        assertSame(tentativa, casos.tentarNovamente("gestor", origem.jobId(), "retentativa"));
    }

    @Test
    void rejeitaNovaTentativaParaTreinoConcluido() {
        var origem = job(Treinamentos.Status.CONCLUIDO, null);
        when(jobs.buscar("gestor", origem.jobId())).thenReturn(Optional.of(origem));

        assertThrows(Treinamentos.RetentativaInvalida.class,
                () -> casos.tentarNovamente("gestor", origem.jobId(), "retentativa"));
        verify(jobs).buscar("gestor", origem.jobId());
        verifyNoMoreInteractions(jobs);
    }

    @Test
    void rejeitaNovaTentativaQuandoATentativaOriginalNaoPertenceAoGestor() {
        var id = UUID.randomUUID();
        when(jobs.buscar("outro-gestor", id)).thenReturn(Optional.empty());

        assertThrows(Treinamentos.NaoEncontrado.class,
                () -> casos.tentarNovamente("outro-gestor", id, "retentativa"));
        verify(jobs).buscar("outro-gestor", id);
        verifyNoMoreInteractions(jobs);
    }

    @Test
    void aceitaEventoComMetricasEComprovacaoDosErros() {
        var id = UUID.randomUUID();
        var evento = new Treinamentos.Resultado(UUID.randomUUID(), id, "training.completed.v1",
                Instant.EPOCH, "ml-" + id, 1.0, null, metricas());
        var json = JsonMapper.builder().build();
        var recebido = json.readValue(json.writeValueAsString(evento), Treinamentos.Resultado.class);
        casos.aplicar(recebido);
        assertEquals(evento, recebido);
        verify(jobs).aplicar(recebido, Treinamentos.Status.CONCLUIDO);
    }

    @Test
    void preservaCompatibilidadeComEventoAnteriorSemMetricas() {
        var id = UUID.randomUUID();
        var evento = new Treinamentos.Resultado(UUID.randomUUID(), id, "training.completed.v1",
                Instant.EPOCH, "ml-" + id, 0.85, null, null);
        casos.aplicar(evento);
        verify(jobs).aplicar(evento, Treinamentos.Status.CONCLUIDO);
    }

    @Test
    void rejeitaContagensInconsistentesAntesDePersistir() {
        var id = UUID.randomUUID();
        var invalidas = new java.util.ArrayList<>(metricas());
        invalidas.set(0, new Treinamentos.MetricaClasse("BASICO", 1, 1, 1, 2, 2, 1,
                Map.of("BASICO", 2, "INTERMEDIARIO", 0, "AVANCADO", 0)));
        var evento = new Treinamentos.Resultado(UUID.randomUUID(), id, "training.completed.v1",
                Instant.EPOCH, "ml-" + id, 0.85, null, invalidas);
        assertThrows(IllegalArgumentException.class, () -> casos.aplicar(evento));
        verifyNoInteractions(jobs);
    }

    private static List<Treinamentos.MetricaClasse> metricas() {
        return List.of("BASICO", "INTERMEDIARIO", "AVANCADO").stream()
                .map(nivel -> new Treinamentos.MetricaClasse(nivel, 1, 1, 1, 2, 2, 0,
                        Map.of("BASICO", nivel.equals("BASICO") ? 2 : 0,
                               "INTERMEDIARIO", nivel.equals("INTERMEDIARIO") ? 2 : 0,
                               "AVANCADO", nivel.equals("AVANCADO") ? 2 : 0))).toList();
    }

    private static Treinamentos.Job job(Treinamentos.Status estado, UUID origem) {
        return new Treinamentos.Job(UUID.randomUUID(), "comunicacao-v2", estado, null, null, null,
                Instant.EPOCH, Instant.EPOCH, origem, null);
    }
}
