package br.af.ia;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.bind.support.WebDataBinderFactory;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class OrientacaoHttpTest {
    private final Orientacao orientacao = mock(Orientacao.class);
    private MockMvc http;

    @BeforeEach
    void preparar() {
        // Principal autenticado simulado, sem substituir a configuração de segurança de produção.
        http = MockMvcBuilders.standaloneSetup(new OrientacaoHttp(orientacao))
                .setCustomArgumentResolvers(new HandlerMethodArgumentResolver() {
                    public boolean supportsParameter(MethodParameter parametro) {
                        return parametro.getParameterType() == Jwt.class;
                    }
                    public Object resolveArgument(MethodParameter parametro, ModelAndViewContainer modelo,
                                                  NativeWebRequest pedido, WebDataBinderFactory binder) {
                        return Jwt.withTokenValue("token").header("alg", "RS256").subject("ana").build();
                    }
                }).build();
    }

    @Test
    void criacaoListagemEDetalheRetornamDataDoServidor() throws Exception {
        var plano = plano(Instant.parse("2026-12-01T18:30:00Z"));
        when(orientacao.propor(new Orientacao.Identidade("ana", "token"), "Objetivo", true)).thenReturn(plano);
        when(orientacao.listar("ana")).thenReturn(List.of(plano));
        when(orientacao.buscar("ana", plano.id())).thenReturn(plano);
        http.perform(post("/api/ia/planos").contentType("application/json")
                .content("{\"objetivo\":\"Objetivo\",\"autorizaLeitura\":true}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.autorizadoEm").value("2026-12-01T18:30:00Z"));
        http.perform(get("/api/ia/planos")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].autorizadoEm").value("2026-12-01T18:30:00Z"));
        http.perform(get("/api/ia/planos/" + plano.id())).andExpect(status().isOk())
                .andExpect(jsonPath("$.autorizadoEm").value("2026-12-01T18:30:00Z"));
    }

    @Test
    void planoAntigoRetornaDataNula() throws Exception {
        when(orientacao.listar("ana")).thenReturn(List.of(plano(null)));
        http.perform(get("/api/ia/planos")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].autorizadoEm").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    void consentimentoAusenteOuNuloEhRejeitado() throws Exception {
        for (var corpo : List.of("{\"objetivo\":\"Objetivo\"}",
                "{\"objetivo\":\"Objetivo\",\"autorizaLeitura\":null}")) {
            http.perform(post("/api/ia/planos").contentType("application/json").content(corpo))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(orientacao);
    }

    @Test
    void consentimentoNegadoRetornaProibido() throws Exception {
        when(orientacao.propor(any(), anyString(), eq(false))).thenThrow(new Orientacao.SemAutorizacao());
        http.perform(post("/api/ia/planos").contentType("application/json")
                .content("{\"objetivo\":\"Objetivo\",\"autorizaLeitura\":false}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void conclusaoRetornaEstadoEResumoAtualizadosInclusiveNaConsulta() throws Exception {
        var id = UUID.randomUUID();
        var finalizado = new Orientacao.Plano(id, "Objetivo", "Plano", Orientacao.Estado.CONCLUIDO,
                List.of("listar_historico"), Instant.now(), Instant.now(), Instant.parse("2026-12-01T18:30:00Z"),
                List.of(new Orientacao.Acao(1, "Praticar", 1, "Curso", true)));
        when(orientacao.concluir("ana", id, 1)).thenReturn(finalizado);
        when(orientacao.buscar("ana", id)).thenReturn(finalizado);
        when(orientacao.listar("ana")).thenReturn(List.of(finalizado));
        for (int tentativa = 0; tentativa < 2; tentativa++) {
            http.perform(patch("/api/ia/planos/" + id + "/acoes/1")
                    .contentType("application/json").content("{\"concluida\":true}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.estado").value("CONCLUIDO"))
                    .andExpect(jsonPath("$.progresso.totalAcoes").value(1))
                    .andExpect(jsonPath("$.progresso.acoesConcluidas").value(1))
                    .andExpect(jsonPath("$.progresso.percentual").value(100))
                    .andExpect(jsonPath("$.autorizadoEm").value("2026-12-01T18:30:00Z"));
        }
        http.perform(get("/api/ia/planos/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.progresso.percentual").value(100));
        http.perform(get("/api/ia/planos")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estado").value("CONCLUIDO"))
                .andExpect(jsonPath("$[0].progresso.percentual").value(100));
        verify(orientacao, times(2)).concluir("ana", id, 1);
    }

    @Test
    void conclusaoSemTitularidadeRetorna404EEstadoInvalidoRetorna409() throws Exception {
        var id = UUID.randomUUID();
        when(orientacao.concluir("ana", id, 1)).thenThrow(new Orientacao.NaoEncontrado());
        http.perform(patch("/api/ia/planos/" + id + "/acoes/1")
                .contentType("application/json").content("{\"concluida\":true}"))
                .andExpect(status().isNotFound());
        doThrow(new Orientacao.Conflito()).when(orientacao).concluir("ana", id, 1);
        http.perform(patch("/api/ia/planos/" + id + "/acoes/1")
                .contentType("application/json").content("{\"concluida\":true}"))
                .andExpect(status().isConflict());
    }

    @Test
    void naoPermiteDesfazerConclusaoNemOmitirConfirmacao() throws Exception {
        for (var corpo : List.of("{}", "{\"concluida\":null}", "{\"concluida\":false}")) {
            http.perform(patch("/api/ia/planos/" + UUID.randomUUID() + "/acoes/1")
                    .contentType("application/json").content(corpo)).andExpect(status().isBadRequest());
        }
        verifyNoInteractions(orientacao);
    }

    private Orientacao.Plano plano(Instant autorizadoEm) {
        return new Orientacao.Plano(UUID.randomUUID(), "Objetivo", "Plano", Orientacao.Estado.RASCUNHO,
                List.of("listar_historico"), Instant.now(), null, autorizadoEm, List.of());
    }
}
