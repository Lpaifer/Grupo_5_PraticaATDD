<script setup>
import { onMounted, ref } from 'vue'
import { apiRequest } from '../../services/api'
import { dataCurta, enviar } from '../../services/af'

const objetivo = ref('')
const autorizado = ref(false)
const planos = ref([])
const ocupado = ref(false)
const erro = ref('')
const estados = { RASCUNHO: 'Aguardando sua decisão', ATIVO: 'Ativo', REJEITADO: 'Rejeitado', CONCLUIDO: 'Concluído' }

function progresso(plano) {
  if (plano.progresso) return plano.progresso
  // Compatibilidade com respostas anteriores que ainda não incluem o resumo.
  const totalAcoes = plano.acoes.length
  const acoesConcluidas = plano.acoes.filter(acao => acao.concluida).length
  return { totalAcoes, acoesConcluidas, percentual: totalAcoes ? Math.round(100 * acoesConcluidas / totalAcoes) : 0 }
}

function inserir(plano) {
  const indice = planos.value.findIndex(item => item.id === plano.id)
  if (indice === -1) {
    planos.value.unshift(plano)
  } else {
    planos.value[indice] = plano
  }
}

async function executar(operacao) {
  erro.value = ''
  ocupado.value = true
  try {
    inserir(await operacao())
  } catch (falha) {
    erro.value = falha.message
  } finally {
    ocupado.value = false
  }
}

async function propor() {
  await executar(async () => {
    const plano = await enviar('/api/ia/planos', { objetivo: objetivo.value.trim(), autorizaLeitura: autorizado.value })
    objetivo.value = ''
    autorizado.value = false
    return plano
  })
}

function decidir(plano, aprovado) {
  return executar(() => enviar(`/api/ia/planos/${plano.id}/decisao`, { aprovado }))
}

function concluir(plano, acao) {
  return executar(() => enviar(`/api/ia/planos/${plano.id}/acoes/${acao.id}`, { concluida: true }, 'PATCH'))
}

onMounted(async () => {
  try {
    planos.value = await apiRequest('/api/ia/planos')
  } catch (falha) {
    erro.value = falha.message
  }
})
</script>

<template>
  <section>
    <h1>Orientação de aprendizagem</h1>
    <div class="af-grid">
      <section class="af-card">
        <h2>Novo plano</h2>
        <form class="af-form" @submit.prevent="propor">
          <label>Objetivo <textarea v-model="objetivo" maxlength="500" rows="3" required /></label>
          <label class="af-checkbox">
            <input v-model="autorizado" type="checkbox" required />
            Autorizo o agente a consultar meu histórico de avaliações para esta proposta.
          </label>
          <button :disabled="ocupado || !autorizado || !objetivo.trim()">{{ ocupado ? 'Aguarde…' : 'Gerar rascunho' }}</button>
        </form>
      </section>
      <section class="af-card">
        <h2>Meus planos</h2>
        <p v-if="planos.length === 0">Você ainda não tem planos de orientação.</p>
        <ul v-else class="af-lista">
          <li v-for="plano in planos" :key="plano.id">
            <div class="af-inline af-spread">
              <strong>{{ plano.titulo }}</strong>
              <span class="af-status">{{ estados[plano.estado] }}</span>
            </div>
            <span>{{ plano.objetivo }}</span>
            <small>Gerado em {{ dataCurta(plano.criadoEm) }}</small>
            <small v-if="plano.autorizadoEm">Leitura do histórico autorizada em {{ dataCurta(plano.autorizadoEm) }}</small>
            <small v-else>Autorização não registrada</small>
            <div class="af-progresso" aria-live="polite">
              <small :id="`progresso-${plano.id}`">
                {{ progresso(plano).acoesConcluidas }} de {{ progresso(plano).totalAcoes }} ações concluídas
                · {{ progresso(plano).percentual }}%
              </small>
              <progress :value="progresso(plano).percentual" max="100"
                        :aria-labelledby="`progresso-${plano.id}`" />
            </div>
            <ul class="af-acoes">
              <li v-for="acao in plano.acoes" :key="acao.id">
                {{ acao.descricao }}
                <small>{{ acao.curso }} · {{ acao.concluida ? 'Concluída' : 'Pendente' }}</small>
                <button v-if="plano.estado === 'ATIVO' && !acao.concluida" type="button"
                        class="af-secondary" :disabled="ocupado" @click="concluir(plano, acao)">Marcar concluída</button>
              </li>
            </ul>
            <div v-if="plano.estado === 'RASCUNHO'" class="af-inline">
              <button type="button" :disabled="ocupado" @click="decidir(plano, true)">Aprovar</button>
              <button type="button" class="af-secondary" :disabled="ocupado" @click="decidir(plano, false)">Rejeitar</button>
            </div>
          </li>
        </ul>
      </section>
    </div>
    <p v-if="erro" class="af-erro" role="alert">{{ erro }}</p>
  </section>
</template>
