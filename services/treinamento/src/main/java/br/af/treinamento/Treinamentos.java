package br.af.treinamento;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

final class Treinamentos {
    private static final Set<String> DATASETS = Set.of("comunicacao-v1", "comunicacao-v2");
    enum Status { PENDENTE, EM_EXECUCAO, CONCLUIDO, FALHOU }
    record Job(UUID jobId, String versaoDataset, Status status, String versaoModelo, Double acuracia,
               String codigoErro, Instant criadoEm, Instant atualizadoEm, UUID jobOrigemId, List<MetricaClasse> metricasPorClasse) { }
    record Resultado(UUID eventId, UUID jobId, String tipo, Instant ocorridoEm,
                     String versaoModelo, Double acuracia, String codigoErro, List<MetricaClasse> metricasPorClasse) {
        Status estado() {
            if (eventId == null || jobId == null || ocorridoEm == null || tipo == null) {
                throw new IllegalArgumentException("Evento incompleto");
            }
            return switch (tipo) {
                case "training.started.v1" -> Status.EM_EXECUCAO;
                case "training.completed.v1" -> concluir();
                case "training.failed.v1" -> falhar();
                default -> throw new IllegalArgumentException("Tipo de evento desconhecido");
            };
        }

        private Status concluir() {
            if (versaoModelo == null || !versaoModelo.equals("ml-" + jobId)
                    || acuracia == null || !Double.isFinite(acuracia) || acuracia < 0 || acuracia > 1) {
                throw new IllegalArgumentException("Resultado de treino inválido");
            }
            if (metricasPorClasse != null) {
                if (metricasPorClasse.size() != 3 || metricasPorClasse.stream().anyMatch(java.util.Objects::isNull)
                        || !metricasPorClasse.stream().map(MetricaClasse::nivel).collect(java.util.stream.Collectors.toSet())
                                .equals(Set.of("BASICO", "INTERMEDIARIO", "AVANCADO"))) {
                    throw new IllegalArgumentException("Classes de treinamento inválidas");
                }
                metricasPorClasse.forEach(MetricaClasse::validar);
            }
            return Status.CONCLUIDO;
        }

        private Status falhar() {
            if (!"TREINO_FALHOU".equals(codigoErro)) {
                throw new IllegalArgumentException("Falha desconhecida");
            }
            return Status.FALHOU;
        }
    }

    record MetricaClasse(String nivel, double precisao, double recall, double f1,
                         int suporte, int acertos, int erros, Map<String, Integer> previsoes) {
        void validar() {
            if (!proporcao(precisao) || !proporcao(recall) || !proporcao(f1)
                    || suporte < 0 || acertos < 0 || erros < 0 || (long) acertos + erros != suporte
                    || previsoes == null || !previsoes.keySet().equals(Set.of("BASICO", "INTERMEDIARIO", "AVANCADO"))
                    || previsoes.values().stream().anyMatch(n -> n == null || n < 0)
                    || previsoes.values().stream().mapToLong(Integer::longValue).sum() != suporte
                    || previsoes.get(nivel) != acertos) {
                throw new IllegalArgumentException("Métricas por classe inválidas");
            }
        }

        private static boolean proporcao(double valor) {
            return Double.isFinite(valor) && valor >= 0 && valor <= 1;
        }
    }

    interface Jobs {
        Job registrar(String gestor, String chave, String dataset, UUID jobOrigemId);
        List<Job> listar(String gestor);
        Optional<Job> buscar(String gestor, UUID id);
        void aplicar(Resultado evento, Status estado);
    }

    private final Jobs jobs;

    Treinamentos(Jobs jobs) { this.jobs = jobs; }

    Job solicitar(String gestor, String chave, String dataset) {
        validarChave(chave);
        if (!DATASETS.contains(dataset)) {
            throw new IllegalArgumentException("Informe uma versão de dataset válida");
        }
        return jobs.registrar(gestor, chave, dataset, null);
    }

    Job tentarNovamente(String gestor, UUID id, String chave) {
        validarChave(chave);
        var origem = buscar(gestor, id).orElseThrow(NaoEncontrado::new);
        if (origem.status() != Status.FALHOU) {
            throw new RetentativaInvalida();
        }
        return jobs.registrar(gestor, chave, origem.versaoDataset(), origem.jobId());
    }

    private static void validarChave(String chave) {
        if (chave.isBlank() || chave.length() > 100) {
            throw new IllegalArgumentException("Informe uma chave de idempotência de até 100 caracteres");
        }
    }

    List<Job> listar(String gestor) { return jobs.listar(gestor); }

    Optional<Job> buscar(String gestor, UUID id) { return jobs.buscar(gestor, id); }

    void aplicar(Resultado evento) { jobs.aplicar(evento, evento.estado()); }

    static final class ChaveEmUso extends RuntimeException { }
    static final class NaoEncontrado extends RuntimeException { }
    static final class RetentativaInvalida extends RuntimeException { }
}
