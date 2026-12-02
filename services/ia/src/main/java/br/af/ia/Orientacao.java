package br.af.ia;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

final class Orientacao {
    enum Estado { RASCUNHO, ATIVO, REJEITADO, CONCLUIDO }
    record Identidade(String titular, String token) { }
    record Fonte(String id, String titulo, String versao, String curso, String trecho) { }
    record Curso(long id, String nome) { }
    record Resumo(String competencia, String nivel) { }
    record Referencia(Curso curso, Fonte fonte) { }
    record Recomendacao(String estado, String explicacao, List<Referencia> referencias) { }
    record AcaoProposta(String descricao, long cursoId) { }
    record Rascunho(String titulo, List<AcaoProposta> acoes) { }
    record Acao(int id, String descricao, long cursoId, String curso, boolean concluida) { }
    record Progresso(int totalAcoes, long acoesConcluidas, int percentual) { }
    record Plano(UUID id, String objetivo, String titulo, Estado estado, List<String> ferramentas,
                 Instant criadoEm, Instant decididoEm, Instant autorizadoEm, List<Acao> acoes) {
        public Progresso getProgresso() {
            long concluidas = acoes.stream().filter(Acao::concluida).count();
            int percentual = acoes.isEmpty() ? 0 : (int) Math.round(100.0 * concluidas / acoes.size());
            return new Progresso(acoes.size(), concluidas, percentual);
        }
    }

    interface Indice {
        List<Fonte> prontas();
        /** Seleção vazia significa todos os guias. */
        List<Fonte> recuperar(String consulta, Set<String> guias);
    }

    interface Aprendizagem {
        List<Curso> cursos(String token);
        List<Resumo> historico(String token);
    }

    interface Assistente {
        String explicar(String objetivo, List<Referencia> contexto);
        Rascunho propor(String objetivo, Supplier<List<Curso>> cursos, Supplier<List<Resumo>> historico);
    }

    interface Planos {
        Plano criar(String titular, String objetivo, String titulo, List<Acao> acoes, Instant autorizadoEm);
        List<Plano> listar(String titular);
        Optional<Plano> buscar(String titular, UUID id);
        Plano decidir(String titular, UUID id, Estado estado);
        Plano concluir(String titular, UUID id, int acaoId);
    }

    private final Indice indice;
    private final Aprendizagem aprendizagem;
    private final Assistente assistente;
    private final Planos planos;

    Orientacao(Indice indice, Aprendizagem aprendizagem, Assistente assistente, Planos planos) {
        this.indice = indice;
        this.aprendizagem = aprendizagem;
        this.assistente = assistente;
        this.planos = planos;
    }

    List<Fonte> fontes() { return indice.prontas(); }
    Fonte fonte(String id) {
        return indice.prontas().stream().filter(fonte -> fonte.id().equals(id)).findFirst()
                .orElseThrow(FonteNaoEncontrada::new);
    }

    Recomendacao recomendar(Identidade identidade, String objetivo, Set<String> guias) {
        if (!guias.isEmpty() && !indice.prontas().stream().map(Fonte::id).toList().containsAll(guias)) {
            throw new FonteNaoEncontrada();
        }
        var fontes = indice.recuperar(objetivo, guias);
        if (fontes.isEmpty()) {
            return semEvidencia();
        }
        var cursos = aprendizagem.cursos(identidade.token());
        var referencias = fontes.stream().flatMap(fonte -> cursos.stream()
                .filter(curso -> curso.nome().equals(fonte.curso())).limit(1)
                .map(curso -> new Referencia(curso, fonte))).toList();
        if (referencias.isEmpty()) {
            return semEvidencia();
        }
        return new Recomendacao("OK", assistente.explicar(objetivo, referencias), referencias);
    }

    private Recomendacao semEvidencia() {
        return new Recomendacao("SEM_EVIDENCIA", "Nenhum trecho relevante do guia foi encontrado.", List.of());
    }

    Plano propor(Identidade identidade, String objetivo, boolean autorizacao) {
        if (!autorizacao) {
            throw new SemAutorizacao();
        }
        var autorizadoEm = Instant.now();
        var cursos = aprendizagem.cursos(identidade.token());
        if (cursos.isEmpty()) {
            throw new Indisponivel("Cadastre cursos antes de gerar um plano.");
        }
        var rascunho = assistente.propor(objetivo, () -> cursos, () -> aprendizagem.historico(identidade.token()));
        if (rascunho == null || rascunho.titulo() == null || rascunho.titulo().isBlank()
                || rascunho.acoes() == null || rascunho.acoes().isEmpty() || rascunho.acoes().size() > 3) {
            throw new Indisponivel("A IA não gerou um plano válido. Tente novamente.");
        }
        var acoes = new java.util.ArrayList<Acao>();
        for (var proposta : rascunho.acoes()) {
            if (proposta == null || proposta.descricao() == null || proposta.descricao().isBlank()) {
                throw new Indisponivel("A IA gerou uma ação incompleta.");
            }
            var curso = cursos.stream().filter(c -> c.id() == proposta.cursoId()).findFirst()
                    .orElseThrow(() -> new Indisponivel("A IA indicou um curso fora do catálogo."));
            acoes.add(new Acao(acoes.size() + 1, limitar(proposta.descricao(), 260), curso.id(), curso.nome(), false));
        }
        return planos.criar(identidade.titular(), objetivo, limitar(rascunho.titulo(), 160), acoes, autorizadoEm);
    }

    List<Plano> listar(String titular) { return planos.listar(titular); }
    Plano buscar(String titular, UUID id) { return planos.buscar(titular, id).orElseThrow(NaoEncontrado::new); }
    Plano decidir(String titular, UUID id, boolean aprovado) {
        return planos.decidir(titular, id, aprovado ? Estado.ATIVO : Estado.REJEITADO);
    }
    Plano concluir(String titular, UUID id, int acaoId) { return planos.concluir(titular, id, acaoId); }

    static String limitar(String texto, int tamanho) {
        return texto.strip().substring(0, Math.min(tamanho, texto.strip().length()));
    }

    static final class NaoEncontrado extends RuntimeException { }
    static final class FonteNaoEncontrada extends RuntimeException { }
    static final class Conflito extends RuntimeException { }
    static final class SemAutorizacao extends RuntimeException { }
    static final class Indisponivel extends RuntimeException {
        Indisponivel(String motivo) { super(motivo); }
        Indisponivel(String motivo, Throwable causa) { super(motivo, causa); }
    }
}
