<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { apiRequest } from '../../services/api'
import { dataCurta, niveis } from '../../services/af'

const versaoDataset = ref('comunicacao-v2')
const chaves = new Map()
const jobs = ref([])
const filtroEstado = ref('')
const enviando = ref(false)
const erro = ref('')
const aviso = ref('')
const estados = { PENDENTE: 'Pendente', EM_EXECUCAO: 'Em execução', CONCLUIDO: 'Concluído', FALHOU: 'Falhou' }
const jobsVisiveis = computed(() => filtroEstado.value
  ? jobs.value.filter(job => job.status === filtroEstado.value)
  : jobs.value)
let intervalo
let carregando = false

async function carregar() {
  if (carregando) return
  carregando = true
  try {
    jobs.value = await apiRequest('/api/treinamentos')
  } catch (falha) {
    erro.value = falha.message
  } finally {
    carregando = false
  }
}

function chaveDaSolicitacao(acao) {
  if (!chaves.has(acao)) {
    const bytes = crypto.getRandomValues(new Uint8Array(16))
    const valor = Array.from(bytes, byte => byte.toString(16).padStart(2, '0')).join('')
    chaves.set(acao, valor)
  }
  return chaves.get(acao)
}

async function registrar(rota, acao, corpo, mensagem) {
  erro.value = ''
  aviso.value = ''
  enviando.value = true
  try {
    const job = await apiRequest(rota, {
      method: 'POST',
      body: corpo,
      headers: { 'Idempotency-Key': chaveDaSolicitacao(acao) },
    })
    chaves.delete(acao)
    aviso.value = `${mensagem}: ${job.jobId}`
    await carregar()
  } catch (falha) {
    erro.value = falha.message
  } finally {
    enviando.value = false
  }
}

function solicitar() {
  const dataset = versaoDataset.value
  return registrar('/api/treinamentos', dataset, JSON.stringify({ versaoDataset: dataset }), 'Solicitação registrada')
}

function tentarNovamente(job) {
  return registrar(`/api/treinamentos/${job.jobId}/retentativas`, job.jobId, undefined, 'Nova tentativa registrada')
}

onMounted(() => {
  carregar()
  intervalo = setInterval(carregar, 2500)
})
onUnmounted(() => clearInterval(intervalo))
</script>

<template>
  <section>
    <h1>Treinamentos de ML</h1>
    <div class="af-grid">
      <section class="af-card">
        <h2>Solicitar treinamento</h2>
        <form class="af-form" @submit.prevent="solicitar">
          <label>Dataset de demonstração
            <select v-model="versaoDataset" :disabled="enviando">
              <option value="comunicacao-v1">Comunicação v1</option>
              <option value="comunicacao-v2">Comunicação v2</option>
            </select>
          </label>
          <button :disabled="enviando">{{ enviando ? 'Enviando…' : 'Solicitar treino' }}</button>
        </form>
      </section>
      <section class="af-card">
        <div class="af-inline af-spread">
          <h2>Minhas solicitações</h2>
          <button type="button" class="af-secondary" @click="carregar">Atualizar</button>
        </div>
        <div class="af-form">
          <label>Filtrar por estado
            <select v-model="filtroEstado" name="estado-treino">
              <option value="">Todos os estados</option>
              <option v-for="(rotulo, valor) in estados" :key="valor" :value="valor">{{ rotulo }}</option>
            </select>
          </label>
        </div>
        <p v-if="jobs.length === 0">Nenhuma solicitação registrada.</p>
        <p v-else-if="jobsVisiveis.length === 0" role="status">Nenhuma solicitação com este estado.</p>
        <ul v-else class="af-lista" aria-live="polite">
          <li v-for="job in jobsVisiveis" :key="job.jobId">
            <div class="af-inline af-spread">
              <strong>{{ job.versaoDataset }}</strong>
              <span class="af-status">{{ estados[job.status] }}</span>
            </div>
            <small>{{ dataCurta(job.criadoEm) }} · <code>{{ job.jobId }}</code></small>
            <small v-if="job.jobOrigemId">Tentativa do treino <code>{{ job.jobOrigemId }}</code></small>
            <span v-if="job.versaoModelo">Modelo <code>{{ job.versaoModelo }}</code></span>
            <span v-if="job.acuracia != null">Acurácia no conjunto sintético: {{ (job.acuracia * 100).toFixed(1) }}%</span>
            <details v-if="job.metricasPorClasse?.length" class="af-metricas">
              <summary>Métricas por nível</summary>
              <p>Resultados no conjunto sintético de teste. Suporte é a quantidade de exemplos reais de cada nível.</p>
              <table>
                <caption>Qualidade por nível</caption>
                <thead><tr><th scope="col">Nível</th><th scope="col">Suporte</th><th scope="col">Acertos</th><th scope="col">Erros</th><th scope="col">Precisão</th><th scope="col">Recall</th><th scope="col">F1</th></tr></thead>
                <tbody>
                  <tr v-for="metrica in job.metricasPorClasse" :key="metrica.nivel">
                    <th scope="row">{{ niveis[metrica.nivel] }}</th>
                    <td>{{ metrica.suporte }}</td><td>{{ metrica.acertos }}</td><td>{{ metrica.erros }}</td>
                    <td>{{ (metrica.precisao * 100).toFixed(1) }}%</td>
                    <td>{{ (metrica.recall * 100).toFixed(1) }}%</td>
                    <td>{{ (metrica.f1 * 100).toFixed(1) }}%</td>
                  </tr>
                </tbody>
              </table>
              <table>
                <caption>Matriz de confusão: nível real nas linhas, previsão nas colunas</caption>
                <thead><tr><th scope="col">Real / Previsto</th><th v-for="(rotulo, nivel) in niveis" :key="nivel" scope="col">{{ rotulo }}</th></tr></thead>
                <tbody>
                  <tr v-for="metrica in job.metricasPorClasse" :key="metrica.nivel">
                    <th scope="row">{{ niveis[metrica.nivel] }}</th>
                    <td v-for="(_, nivel) in niveis" :key="nivel">{{ metrica.previsoes[nivel] }}</td>
                  </tr>
                </tbody>
              </table>
              <p>Precisão: acertos entre as previsões do nível. Recall: acertos entre os exemplos reais do nível. F1: equilíbrio entre precisão e recall.</p>
            </details>
            <span v-else-if="job.status === 'CONCLUIDO'">Métricas por nível não disponíveis para este treinamento.</span>
            <span v-if="job.codigoErro">Falha: {{ job.codigoErro }}</span>
            <button v-if="job.status === 'FALHOU'" type="button" class="af-secondary"
              :disabled="enviando" @click="tentarNovamente(job)">Tentar novamente</button>
          </li>
        </ul>
      </section>
    </div>
    <p v-if="aviso" class="af-aviso" role="status">{{ aviso }}</p>
    <p v-if="erro" class="af-erro" role="alert">{{ erro }}</p>
  </section>
</template>
