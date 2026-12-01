package br.af.ia;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class OllamaAssistenteTest {
    @Test
    void chamaLeiturasPermitidasUmaVezEValidaRascunhoEstruturado() {
        ChatModel modelo = mock(ChatModel.class);
        var pedido = AssistantMessage.builder().content("").toolCalls(List.of(
                new AssistantMessage.ToolCall("1", "function", "listar_historico", "{}"),
                new AssistantMessage.ToolCall("2", "function", "excluir_avaliacao", "{}"))).build();
        var rascunho = new AssistantMessage("""
                {"titulo":"Praticar comunicação","acoes":[{"descricao":"Escrever mensagem clara","cursoId":1}]}
                """);
        when(modelo.call(any(Prompt.class))).thenReturn(
                new ChatResponse(List.of(new Generation(pedido))),
                new ChatResponse(List.of(new Generation(rascunho))));
        var assistente = new OllamaAssistente(modelo, "qwen3:1.7b");
        var historicos = new AtomicInteger();
        var cursos = new AtomicInteger();

        var plano = assistente.propor("Praticar comunicação", () -> {
            cursos.incrementAndGet();
            return List.of(new Orientacao.Curso(1, "Comunicação Clara"));
        }, () -> {
            historicos.incrementAndGet();
            return List.of(new Orientacao.Resumo("COMUNICACAO", "BASICO"));
        });

        assertEquals(1, historicos.get());
        assertEquals(1, cursos.get());
        assertEquals(1, plano.acoes().getFirst().cursoId());
        verify(modelo, times(2)).call(any(Prompt.class));
    }
}
