<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import LegacyApp from '../../LegacyApp.vue'
import { usarToken } from '../../services/api'
import { enviar } from '../../services/af'
import AfAvaliacoes from './AfAvaliacoes.vue'
import AfRecomendacoes from './AfRecomendacoes.vue'
import AfPlanos from './AfPlanos.vue'
import AfTreinos from './AfTreinos.vue'
import './af.css'

const sessao = ref(null)
const login = ref('')
const senha = ref('')
const tela = ref('')
const erro = ref('')
const aguardando = ref(false)
const telas = {
  avaliacoes: { rotulo: 'Avaliações', componente: AfAvaliacoes },
  recomendacoes: { rotulo: 'Recomendações', componente: AfRecomendacoes },
  planos: { rotulo: 'Orientação', componente: AfPlanos },
  treinos: { rotulo: 'Treinamentos de ML', componente: AfTreinos },
  legado: { rotulo: 'Cadastros e Ranking', componente: LegacyApp },
}
const navegacao = computed(() => sessao.value?.perfil === 'GESTOR'
  ? ['treinos', 'legado', 'recomendacoes']
  : ['avaliacoes', 'recomendacoes', 'planos'])

async function entrar() {
  aguardando.value = true
  erro.value = ''
  try {
    const dados = await enviar('/api/auth/login', { login: login.value.trim(), senha: senha.value })
    usarToken(dados.token)
    sessao.value = { nome: dados.nome, perfil: dados.perfil }
    tela.value = navegacao.value[0]
  } catch (falha) {
    erro.value = falha.message
  } finally {
    senha.value = ''
    aguardando.value = false
  }
}

function sair() {
  usarToken('')
  sessao.value = null
  tela.value = ''
  erro.value = ''
}

function expirar() {
  sair()
  erro.value = 'Sua sessão expirou. Entre novamente.'
}

onMounted(() => window.addEventListener('af-sessao-expirada', expirar))
onUnmounted(() => window.removeEventListener('af-sessao-expirada', expirar))
</script>

<template>
  <div class="af-shell">
    <header class="af-bar">
      <strong>AF grupo 5 prática ATDD</strong>
      <div v-if="sessao" class="af-inline">
        <span>{{ sessao.nome }} · {{ sessao.perfil === 'GESTOR' ? 'Gestor' : 'Colaborador' }}</span>
        <button type="button" class="af-secondary" @click="sair">Sair</button>
      </div>
    </header>
    <main v-if="!sessao" class="af-login af-card">
      <h1>Entrar</h1>
      <form class="af-form" @submit.prevent="entrar">
        <label>Usuário <input v-model="login" name="login" autocomplete="username" required /></label>
        <label>Senha <input v-model="senha" name="senha" type="password" autocomplete="current-password" required /></label>
        <button :disabled="aguardando">{{ aguardando ? 'Entrando…' : 'Entrar' }}</button>
        <p v-if="erro" class="af-erro" role="alert">{{ erro }}</p>
      </form>
      <details class="af-demo">
        <summary>Contas da demonstração</summary>
        <p>Colaboradores: <code>ana</code> e <code>bruno</code>. Gestor: <code>gestor</code>.</p>
        <p>Senha padrão de laboratório: <code>AfGrupo5Demo!</code></p>
      </details>
    </main>
    <main v-else class="af-conteudo">
      <nav class="af-nav" aria-label="Áreas do projeto">
        <button v-for="item in navegacao" :key="item" type="button"
                :aria-current="tela === item ? 'page' : undefined"
                @click="tela = item">{{ telas[item].rotulo }}</button>
      </nav>
      <component :is="telas[tela].componente" v-if="tela" />
    </main>
  </div>
</template>
