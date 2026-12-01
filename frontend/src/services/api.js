const API_URL = ''
let token = ''

export function usarToken(valor) {
  token = valor
}

export async function apiRequest(endpoint, options = {}) {
  let response

  try {
    response = await fetch(`${API_URL}${endpoint}`, {
      ...options,
      headers: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...options.headers,
      },
    })
  } catch (error) {
    throw new Error('Backend indisponível', { cause: error })
  }

  if (!response.ok) {
    if (response.status === 401 && token) {
      window.dispatchEvent(new Event('af-sessao-expirada'))
    }
    const problema = await response.json().catch(() => ({}))
    const mensagem = problema.detail
      || (response.status === 401 ? 'Credenciais inválidas ou sessão expirada.' : `Erro na API: ${response.status}`)
    throw new Error(mensagem)
  }

  try {
    return await response.json()
  } catch (error) {
    throw new Error('Resposta inválida do backend', { cause: error })
  }
}

async function criarAluno(aluno) {
  return apiRequest('/api/alunos', {
    method: 'POST',
    body: JSON.stringify(aluno),
  })
}

async function criarCurso(curso) {
  return apiRequest('/api/cursos', {
    method: 'POST',
    body: JSON.stringify(curso),
  })
}

async function processarConclusao(conclusao) {
  return apiRequest('/api/conclusoes', {
    method: 'POST',
    body: JSON.stringify(conclusao),
  })
}

async function buscarAluno(id) {
  return apiRequest(`/api/alunos/${id}`)
}

async function listarAlunos() {
  return apiRequest('/api/alunos')
}

async function listarCursos() {
  return apiRequest('/api/cursos')
}

export {
  API_URL,
  criarAluno,
  criarCurso,
  processarConclusao,
  buscarAluno,
  listarAlunos,
  listarCursos,
}

export async function listarRanking() {
  return apiRequest('/api/ranking')
}
