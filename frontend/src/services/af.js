import { apiRequest } from './api'

export function enviar(rota, corpo, method = 'POST', headers = {}) {
  return apiRequest(rota, { method, body: JSON.stringify(corpo), headers })
}

export function dataCurta(valor) {
  return valor ? new Date(valor).toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' }) : '—'
}

export const niveis = {
  BASICO: 'Básico',
  INTERMEDIARIO: 'Intermediário',
  AVANCADO: 'Avançado',
}
