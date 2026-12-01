<script setup>
import { onMounted, reactive, ref } from 'vue'
import { apiRequest } from '../../services/api'
import { dataCurta, enviar, niveis } from '../../services/af'

const notas = reactive({ teoria: '', pratica: '', aplicacao: '' })
const criterios = { teoria: 'Teoria', pratica: 'Prática', aplicacao: 'Aplicação' }
const itens = ref([])
const erro = ref('')
const aviso = ref('')
const ocupado = ref(false)
const classificando = ref(null)

async function carregar() {
  try {
    itens.value = await apiRequest('/api/avaliacoes')
  } catch (falha) {
    erro.value = falha.message
  }
}

async function registrar() {
  ocupado.value = true
  erro.value = ''
  aviso.value = ''
  try {
    const avaliacao = await enviar('/api/avaliacoes', { competencia: 'COMUNICACAO', ...notas })
    itens.value.unshift(avaliacao)
    Object.keys(notas).forEach(criterio => { notas[criterio] = '' })
    aviso.value = 'Avaliação salva. Você já pode consultar a classificação.'
  } catch (falha) {
    erro.value = falha.message
  } finally {
    ocupado.value = false
  }
}

async function classificar(item) {
  erro.value = ''
  aviso.value = ''
  classificando.value = item.id
  try {
    const resultado = await apiRequest(`/api/avaliacoes/${item.id}/classificacao`, { method: 'POST' })
    itens.value = itens.value.map(avaliacao => avaliacao.id === item.id ? resultado : avaliacao)
    aviso.value = `Nível ${niveis[resultado.nivel]} registrado no histórico.`
  } catch (falha) {
    erro.value = falha.message
  } finally {
    classificando.value = null
  }
}

onMounted(carregar)
</script>

<template>
  <section>
    <h1>Avaliação de competências</h1>
    <div class="af-grid">
      <section class="af-card">
        <h2>Nova avaliação</h2>
        <form class="af-form" @submit.prevent="registrar">
          <label>Competência <select><option>Comunicação</option></select></label>
          <div class="af-notas">
            <label v-for="(rotulo, chave) in criterios" :key="chave">
              {{ rotulo }}
              <input v-model.number="notas[chave]" :name="chave" type="number" min="0" max="10" step="1" required />
            </label>
          </div>
          <button :disabled="ocupado">{{ ocupado ? 'Salvando…' : 'Salvar avaliação' }}</button>
        </form>
      </section>
      <section class="af-card">
        <div class="af-inline af-spread">
          <h2>Meu histórico</h2>
          <button type="button" class="af-secondary" @click="carregar">Atualizar</button>
        </div>
        <p v-if="itens.length === 0">Você ainda não registrou avaliações.</p>
        <ul v-else class="af-lista">
          <li v-for="item in itens" :key="item.id">
            <strong>Comunicação · {{ dataCurta(item.criadaEm) }}</strong>
            <span>Teoria {{ item.notas.teoria }} · Prática {{ item.notas.pratica }} · Aplicação {{ item.notas.aplicacao }}</span>
            <span v-if="item.nivel">Nível <strong>{{ niveis[item.nivel] }}</strong> · Modelo <code>{{ item.versaoModelo }}</code></span>
            <span v-else>Aguardando classificação</span>
            <button type="button" class="af-secondary" :disabled="classificando !== null" @click="classificar(item)">
              {{ classificando === item.id ? 'Consultando ML…' : item.nivel ? 'Reclassificar' : 'Consultar classificação' }}
            </button>
          </li>
        </ul>
      </section>
    </div>
    <p v-if="aviso" class="af-aviso" role="status">{{ aviso }}</p>
    <p v-if="erro" class="af-erro" role="alert">{{ erro }}</p>
  </section>
</template>
