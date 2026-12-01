<script setup>
import { onMounted, onUnmounted, ref } from 'vue'
import { apiRequest } from '../../services/api'
import { dataCurta, enviar } from '../../services/af'

const versaoDataset = ref('comunicacao-v2')
const chave = ref(null)
const jobs = ref([])
const enviando = ref(false)
const erro = ref('')
const aviso = ref('')
const estados = { PENDENTE: 'Pendente', EM_EXECUCAO: 'Em execução', CONCLUIDO: 'Concluído', FALHOU: 'Falhou' }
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

function chaveDaSolicitacao() {
  if (chave.value?.dataset !== versaoDataset.value) {
    const bytes = crypto.getRandomValues(new Uint8Array(16))
    const valor = Array.from(bytes, byte => byte.toString(16).padStart(2, '0')).join('')
    chave.value = { dataset: versaoDataset.value, valor }
  }
  return chave.value.valor
}

async function solicitar() {
  erro.value = ''
  aviso.value = ''
  enviando.value = true
  try {
    const job = await enviar('/api/treinamentos', { versaoDataset: versaoDataset.value }, 'POST',
      { 'Idempotency-Key': chaveDaSolicitacao() })
    chave.value = null
    aviso.value = `Solicitação registrada: ${job.jobId}`
    await carregar()
  } catch (falha) {
    erro.value = falha.message
  } finally {
    enviando.value = false
  }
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
        <p v-if="jobs.length === 0">Nenhuma solicitação registrada.</p>
        <ul v-else class="af-lista" aria-live="polite">
          <li v-for="job in jobs" :key="job.jobId">
            <div class="af-inline af-spread">
              <strong>{{ job.versaoDataset }}</strong>
              <span class="af-status">{{ estados[job.status] }}</span>
            </div>
            <small>{{ dataCurta(job.criadoEm) }} · <code>{{ job.jobId }}</code></small>
            <span v-if="job.versaoModelo">Modelo <code>{{ job.versaoModelo }}</code></span>
            <span v-if="job.acuracia != null">Acurácia no conjunto sintético: {{ (job.acuracia * 100).toFixed(1) }}%</span>
            <span v-if="job.codigoErro">Falha: {{ job.codigoErro }}</span>
          </li>
        </ul>
      </section>
    </div>
    <p v-if="aviso" class="af-aviso" role="status">{{ aviso }}</p>
    <p v-if="erro" class="af-erro" role="alert">{{ erro }}</p>
  </section>
</template>
