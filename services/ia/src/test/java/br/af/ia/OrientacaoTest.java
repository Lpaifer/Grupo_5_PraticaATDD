package br.af.ia;

import java.util.List;
import java.time.Instant;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.*;

class OrientacaoTest {
    private final Orientacao.Indice indice = mock(Orientacao.Indice.class);
    private final Orientacao.Aprendizagem aprendizagem = mock(Orientacao.Aprendizagem.class);
    private final Orientacao.Assistente assistente = mock(Orientacao.Assistente.class);
    private final Orientacao.Planos planos = mock(Orientacao.Planos.class);
    private final Orientacao casos = new Orientacao(indice, aprendizagem, assistente, planos);
    private final Orientacao.Identidade identidade = new Orientacao.Identidade("ana", "contexto-titular");

    @Test
    void semConsentimentoNaoConsultaDadosNemModelo() {
        assertThrows(Orientacao.SemAutorizacao.class, () -> casos.propor(identidade, "Melhorar comunicação", false));
        verifyNoInteractions(aprendizagem, assistente, planos);
    }

    @Test
    void registraHorarioDoServidorAntesDeConsultarDadosEVinculaAoTitular() {
        var antes = Instant.now();
        var inicioConsulta = new Instant[1];
        when(aprendizagem.cursos(identidade.token())).thenAnswer(invocacao -> {
            inicioConsulta[0] = Instant.now();
            return List.of(new Orientacao.Curso(1, "Curso"));
        });
        when(assistente.propor(eq("Objetivo"), any(), any())).thenReturn(
                new Orientacao.Rascunho("Plano", List.of(new Orientacao.AcaoProposta("Praticar", 1))));

        casos.propor(identidade, "Objetivo", true);

        var instante = ArgumentCaptor.forClass(Instant.class);
        verify(planos).criar(eq("ana"), eq("Objetivo"), eq("Plano"), anyList(), instante.capture());
        assertFalse(instante.getValue().isBefore(antes));
        assertFalse(instante.getValue().isAfter(inicioConsulta[0]));
    }

    @Test
    void planoInvalidoNaoPersisteAutorizacao() {
        when(aprendizagem.cursos(identidade.token())).thenReturn(List.of(new Orientacao.Curso(1, "Curso")));
        when(assistente.propor(anyString(), any(), any())).thenReturn(
                new Orientacao.Rascunho("Plano", List.of(new Orientacao.AcaoProposta("Praticar", 99))));
        assertThrows(Orientacao.Indisponivel.class, () -> casos.propor(identidade, "Objetivo", true));
        verifyNoInteractions(planos);
    }

    @Test
    void cursoAusenteDoCatalogoNaoProduzRecomendacao() {
        when(indice.recuperar("Quero praticar", java.util.Set.of())).thenReturn(List.of(
                new Orientacao.Fonte("fonte", "Guia", "1", "Curso indisponível", "Trecho correspondente")));
        when(aprendizagem.cursos("contexto-titular")).thenReturn(List.of(new Orientacao.Curso(1, "Curso atual")));
        assertEquals("SEM_EVIDENCIA", casos.recomendar(identidade, "Quero praticar", java.util.Set.of()).estado());
        verifyNoInteractions(assistente);
    }
}
