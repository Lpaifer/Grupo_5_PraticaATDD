package br.af.treinamento;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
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
}
