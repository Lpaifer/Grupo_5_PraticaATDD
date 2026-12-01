package br.af.treinamento;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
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
                Instant.EPOCH, "ml-" + UUID.randomUUID(), 0.91, null);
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

    private static Treinamentos.Job job(Treinamentos.Status estado, UUID origem) {
        return new Treinamentos.Job(UUID.randomUUID(), "comunicacao-v2", estado, null, null, null,
                Instant.EPOCH, Instant.EPOCH, origem);
    }
}
