package br.af.ia;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
    void cursoAusenteDoCatalogoNaoProduzRecomendacao() {
        when(indice.recuperar("Quero praticar")).thenReturn(List.of(
                new Orientacao.Fonte("fonte", "Guia", "1", "Curso indisponível", "Trecho correspondente")));
        when(aprendizagem.cursos("contexto-titular")).thenReturn(List.of(new Orientacao.Curso(1, "Curso atual")));
        assertEquals("SEM_EVIDENCIA", casos.recomendar(identidade, "Quero praticar").estado());
        verifyNoInteractions(assistente);
    }
}
