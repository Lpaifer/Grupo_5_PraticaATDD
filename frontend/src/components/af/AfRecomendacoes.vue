<script setup>
import { onMounted, ref } from 'vue'
import { apiRequest } from '../../services/api'
import { enviar } from '../../services/af'

const objetivo = ref('')
const fontes = ref([])
const resultado = ref(null)
const consultando = ref(false)
const erro = ref('')

async function carregarFontes() {
  try {
    fontes.value = await apiRequest('/api/ia/fontes')
    erro.value = ''
  } catch (falha) {
    erro.value = falha.message
  }
}

async function recomendar() {
  consultando.value = true
  resultado.value = null
  erro.value = ''
  try {
    resultado.value = await enviar('/api/ia/recomendacoes', { objetivo: objetivo.value.trim() })
  } catch (falha) {
    erro.value = falha.message
  } finally {
    consultando.value = false
  }
}

onMounted(carregarFontes)
</script>

<template>
  <section>
    <h1>Recomendações de cursos</h1>
    <div class="af-grid">
      <section class="af-card">
        <h2>Consultar os guias</h2>
        <form class="af-form" @submit.prevent="recomendar">
          <label>O que você quer melhorar?
            <textarea v-model="objetivo" maxlength="500" rows="3" required
                      placeholder="Quero escrever mensagens claras no trabalho." />
          </label>
          <button :disabled="consultando || !objetivo.trim()">{{ consultando ? 'Consultando fontes…' : 'Recomendar cursos' }}</button>
        </form>
        <div v-if="resultado" class="af-result" aria-live="polite">
          <h3>{{ resultado.estado === 'OK' ? 'Sugestão' : 'Sem evidência' }}</h3>
          <p>{{ resultado.explicacao }}</p>
          <ul class="af-lista">
            <li v-for="{ curso, fonte } in resultado.referencias" :key="fonte.id">
              <strong>{{ curso.nome }}</strong>
              <small>{{ fonte.titulo }} · v{{ fonte.versao }}</small>
              <blockquote>{{ fonte.trecho }}</blockquote>
            </li>
          </ul>
        </div>
      </section>
      <section class="af-card">
        <div class="af-inline af-spread">
          <h2>Fontes institucionais</h2>
          <button type="button" class="af-secondary" @click="carregarFontes">Atualizar</button>
        </div>
        <p v-if="fontes.length === 0">Nenhuma fonte disponível. No primeiro acesso, aguarde a indexação.</p>
        <ul v-else class="af-lista">
          <li v-for="fonte in fontes" :key="fonte.id">
            <strong>{{ fonte.titulo }}</strong>
            <small>Versão {{ fonte.versao }}</small>
          </li>
        </ul>
      </section>
    </div>
    <p v-if="erro" class="af-erro" role="alert">{{ erro }}</p>
  </section>
</template>
