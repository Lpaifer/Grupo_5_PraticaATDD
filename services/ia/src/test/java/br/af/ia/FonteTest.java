package br.af.ia;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class FonteTest {
    private final Orientacao.Indice indice = mock(Orientacao.Indice.class);
    private final Orientacao orientacao = new Orientacao(indice, mock(Orientacao.Aprendizagem.class),
            mock(Orientacao.Assistente.class), mock(Orientacao.Planos.class));

    @Test
    void abreGuiaIndexadoComConteudoEVersao() throws Exception {
        when(indice.prontas()).thenReturn(List.of(
                new Orientacao.Fonte("guia-comunicacao", "Guia", "1.0", "Comunicação Clara", "Conteúdo do guia")));
        MockMvcBuilders.standaloneSetup(new OrientacaoHttp(orientacao)).build()
                .perform(get("/api/ia/fontes/guia-comunicacao"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.versao").value("1.0"))
                .andExpect(jsonPath("$.trecho").value("Conteúdo do guia"));
    }

    @Test
    void guiaInexistenteOuNaoIndexadoRetornaNaoEncontrado() throws Exception {
        when(indice.prontas()).thenReturn(List.of());
        MockMvcBuilders.standaloneSetup(new OrientacaoHttp(orientacao)).build()
                .perform(get("/api/ia/fontes/outro"))
                .andExpect(status().isNotFound());
    }
}
