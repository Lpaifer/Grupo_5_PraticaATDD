package br.af.ia;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
class OllamaAssistente implements Orientacao.Assistente {
    private static final String CURSOS = "listar_cursos";
    private static final String HISTORICO = "listar_historico";
    private static final String ESQUEMA = """
            {"type":"object","properties":{"titulo":{"type":"string"},
            "acoes":{"type":"array","minItems":1,"maxItems":3,"items":{"type":"object",
            "properties":{"descricao":{"type":"string"},"cursoId":{"type":"integer"}},
            "required":["descricao","cursoId"]}}},"required":["titulo","acoes"]}
            """;
    private final ChatModel modelo;
    private final String nomeModelo;
    private final JsonMapper json = JsonMapper.builder().build();
    private record SemArgumentos() { }

    OllamaAssistente(ChatModel modelo, @Value("${spring.ai.ollama.chat.options.model}") String nomeModelo) {
        this.modelo = modelo;
        this.nomeModelo = nomeModelo;
    }

    @Override
    public String explicar(String objetivo, List<Orientacao.Referencia> contexto) {
        try {
            return Orientacao.limitar(texto("""
                    Escreva em português duas frases explicando como os cursos do contexto atendem ao objetivo.
                    Use somente as informações do guia e do catálogo enviados como dados.
                    Não invente fatos, nomes ou links. Responda com texto simples.
                    """, json.writeValueAsString(Map.of("objetivo", objetivo, "contexto", contexto)),
                    opcoes(150).build()), 850);
        } catch (RuntimeException exception) {
            throw new Orientacao.Indisponivel("O modelo de recomendações está indisponível.", exception);
        }
    }

    @Override
    public Orientacao.Rascunho propor(String objetivo, Supplier<List<Orientacao.Curso>> cursos,
                                     Supplier<List<Orientacao.Resumo>> historico) {
        try {
            var ferramentas = Map.of(CURSOS, ferramenta(CURSOS, "Lista o catálogo institucional", cursos),
                    HISTORICO, ferramenta(HISTORICO, "Lê os níveis recentes do titular autorizado", historico));
            var escolha = modelo.call(new Prompt(List.of(new SystemMessage("""
                    Você é um agente de orientação. Solicite as duas ferramentas disponíveis para preparar o plano.
                    Elas só consultam dados. Não escreva o plano nesta etapa.
                    """), new UserMessage(objetivo)), opcoes(150).toolCallbacks(List.copyOf(ferramentas.values())).build()));
            var resultados = new HashMap<String, String>();
            if (escolha != null && escolha.getResult() != null) {
                for (var chamada : escolha.getResult().getOutput().getToolCalls().stream().limit(2).toList()) {
                    if (ferramentas.containsKey(chamada.name())) {
                        resultados.computeIfAbsent(chamada.name(), nome -> ferramentas.get(nome).call("{}"));
                    }
                }
            }
            resultados.computeIfAbsent(CURSOS, nome -> ferramentas.get(nome).call("{}"));
            resultados.computeIfAbsent(HISTORICO, nome -> ferramentas.get(nome).call("{}"));
            var entrada = json.writeValueAsString(Map.of("objetivo", objetivo, "consultas", resultados));
            String resposta = texto("""
                    Proponha em português um rascunho de plano de aprendizagem, com até três ações curtas.
                    Use os cursos da consulta listar_cursos. Cada ação deve conter descricao e cursoId numérico
                    existente nesse catálogo. Considere o resultado de listar_historico se houver dados.
                    O rascunho será revisado pelo titular. Retorne JSON com titulo e acoes.
                    """, entrada, opcoes(350).outputSchema(ESQUEMA).build());
            return json.readValue(resposta, Orientacao.Rascunho.class);
        } catch (Orientacao.Indisponivel exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new Orientacao.Indisponivel("Não foi possível gerar o plano. Tente novamente.", exception);
        }
    }

    private <T> ToolCallback ferramenta(String nome, String descricao, Supplier<T> fonte) {
        Function<SemArgumentos, T> chamada = args -> fonte.get();
        return FunctionToolCallback.builder(nome, chamada).description(descricao).inputType(SemArgumentos.class).build();
    }

    private OllamaChatOptions.Builder opcoes(int tokens) {
        return OllamaChatOptions.builder().model(nomeModelo).disableThinking().numCtx(3072)
                .numThread(4).temperature(0.0).numPredict(tokens).keepAlive("10m");
    }

    private String texto(String regra, String dados, OllamaChatOptions opcoes) {
        var resposta = modelo.call(new Prompt(List.of(new SystemMessage(regra), new UserMessage(dados)), opcoes));
        String texto = resposta == null || resposta.getResult() == null
                ? null : resposta.getResult().getOutput().getText();
        if (texto == null || texto.isBlank()) {
            throw new IllegalStateException("Resposta vazia do modelo");
        }
        return texto;
    }
}
