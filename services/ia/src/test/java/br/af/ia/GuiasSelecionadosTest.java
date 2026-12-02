package br.af.ia;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GuiasSelecionadosTest {
    private final Orientacao.Indice indice = mock(Orientacao.Indice.class);
    private final Orientacao orientacao = new Orientacao(indice, mock(Orientacao.Aprendizagem.class),
            mock(Orientacao.Assistente.class), mock(Orientacao.Planos.class));
    private final Orientacao.Identidade ana = new Orientacao.Identidade("ana", "token");
    private final Orientacao.Fonte guia =
            new Orientacao.Fonte("guia-feedback", "Guia", "1.0", "Feedback e Escuta Ativa", "Texto");

    @Test
    void repassaApenasOsGuiasSelecionadosAoIndice() {
        when(indice.prontas()).thenReturn(List.of(guia));
        when(indice.recuperar("feedback", Set.of("guia-feedback"))).thenReturn(List.of());
        assertEquals("SEM_EVIDENCIA", orientacao.recomendar(ana, "feedback", Set.of("guia-feedback")).estado());
        verify(indice).recuperar("feedback", Set.of("guia-feedback"));
    }

    @Test
    void guiaDesconhecidoNaoDisparaBusca() {
        when(indice.prontas()).thenReturn(List.of(guia));
        assertThrows(Orientacao.FonteNaoEncontrada.class,
                () -> orientacao.recomendar(ana, "feedback", Set.of("outro")));
        verify(indice, never()).recuperar(anyString(), anySet());
    }

    @Test
    void selecaoVaziaNaRequisicaoEhRejeitada() throws Exception {
        MockMvcBuilders.standaloneSetup(new OrientacaoHttp(orientacao))
                .setCustomArgumentResolvers(new org.springframework.web.method.support.HandlerMethodArgumentResolver() {
                    public boolean supportsParameter(org.springframework.core.MethodParameter p) {
                        return p.getParameterType() == org.springframework.security.oauth2.jwt.Jwt.class;
                    }
                    public Object resolveArgument(org.springframework.core.MethodParameter p,
                            org.springframework.web.method.support.ModelAndViewContainer m,
                            org.springframework.web.context.request.NativeWebRequest r,
                            org.springframework.web.bind.support.WebDataBinderFactory b) {
                        return org.springframework.security.oauth2.jwt.Jwt.withTokenValue("token")
                                .header("alg", "RS256").subject("ana").build();
                    }
                }).build()
                .perform(post("/api/ia/recomendacoes").contentType("application/json")
                        .content("{\"objetivo\":\"feedback\",\"guias\":[]}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(indice);
    }
}
