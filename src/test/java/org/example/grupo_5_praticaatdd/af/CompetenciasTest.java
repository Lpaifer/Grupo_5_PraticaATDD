package org.example.grupo_5_praticaatdd.af;

import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class CompetenciasTest {
    private final Competencias.Avaliacoes repositorio = mock(Competencias.Avaliacoes.class);
    private final Competencias.Modelo modelo = mock(Competencias.Modelo.class);
    private final Competencias casos = new Competencias(repositorio, modelo);

    @Test
    void historicoExigeTitular() {
        assertThrows(Competencias.NaoEncontrada.class, () -> casos.classificacoes("bruno", 10L));
        verify(repositorio).buscar("bruno", 10L);
        verifyNoMoreInteractions(repositorio);
        verifyNoInteractions(modelo);
    }

    @Test
    void naoChamaModeloParaAvaliacaoDeOutroTitular() {
        when(repositorio.buscar("bruno", 10L)).thenReturn(Optional.empty());
        assertThrows(Competencias.NaoEncontrada.class, () -> casos.classificar("bruno", 10L));
        verifyNoInteractions(modelo);
        verify(repositorio).buscar("bruno", 10L);
        verifyNoMoreInteractions(repositorio);
    }

    @Test
    void preservaAvaliacaoQuandoModeloFalha() {
        var notas = new Competencias.Notas(5, 6, 7);
        var avaliacao = new Competencias.Avaliacao(10, "COMUNICACAO", notas, Instant.EPOCH, null, null, null, null);
        when(repositorio.buscar("ana", 10L)).thenReturn(Optional.of(avaliacao));
        when(modelo.prever(notas)).thenThrow(new Competencias.ModeloIndisponivel(new IllegalStateException()));
        assertThrows(Competencias.ModeloIndisponivel.class, () -> casos.classificar("ana", 10L));
        verify(repositorio).buscar("ana", 10L);
        verifyNoMoreInteractions(repositorio);
    }
}
