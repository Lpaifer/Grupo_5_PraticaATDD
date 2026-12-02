function preparar(duracao = 120) {
  cy.intercept('POST', '/api/auth/login', {
    token: 'teste', nome: 'Ana', perfil: 'COLABORADOR', expiraEmSegundos: duracao,
  })
  cy.intercept('GET', '/api/avaliacoes', []).as('avaliacoes')
  cy.visit('/')
  cy.clock(Date.now())
  entrar()
}

function entrar() {
  cy.get('input[name=login]').clear().type('ana')
  cy.get('input[name=senha]').type('teste')
  cy.contains('button', /^Entrar$/).click()
  cy.wait('@avaliacoes')
}

describe('AF-11 — aviso de expiração da sessão', () => {
  it('usa o prazo do login, avisa no último minuto e expira sem precisar de uma chamada à API', () => {
    preparar()
    cy.contains('Sua sessão expira em').should('not.exist')
    cy.tick(59000)
    cy.contains('Sua sessão expira em').should('not.exist')
    cy.tick(1000)
    cy.get('[role=alert]').should('contain.text', 'Sua sessão expira em 60 segundos')
    cy.screenshot('rafael-af11-aviso', { capture: 'viewport' })
    cy.tick(59000)
    cy.get('[role=alert]').should('contain.text', 'Sua sessão expira em 1 segundo')
    cy.tick(1000)
    cy.contains('Sua sessão expirou. Entre novamente.').should('be.visible')
    cy.get('input[name=login]').should('be.visible')
  })

  it('avisa imediatamente para prazo curto e cancela o relógio anterior ao sair e entrar de novo', () => {
    preparar(30)
    cy.contains('Sua sessão expira em 30 segundos').should('be.visible')
    cy.tick(10000)
    cy.contains('button', 'Sair e entrar novamente').click()
    cy.tick(25000)
    cy.contains('Sua sessão expirou.').should('not.exist')
    entrar()
    cy.tick(29000)
    cy.contains('Sua sessão expira em 1 segundo').should('be.visible')
    cy.tick(1000)
    cy.contains('Sua sessão expirou. Entre novamente.').should('be.visible')
  })

  it('considera o tempo real após a suspensão da aba', () => {
    preparar(120)
    cy.window().then(janela => {
      const depoisDaSuspensao = janela.Date.now() + 180000
      cy.clock().invoke('setSystemTime', depoisDaSuspensao)
    })
    cy.tick(1000)
    cy.contains('Sua sessão expirou. Entre novamente.').should('be.visible')
  })

  it('continua encerrando a sessão quando a API responde 401', () => {
    preparar()
    cy.intercept('GET', '/api/ia/planos', { statusCode: 401, body: {} })
    cy.contains('button', 'Orientação').click()
    cy.contains('Sua sessão expirou. Entre novamente.').should('be.visible')
    cy.tick(120000)
    cy.get('input[name=login]').should('be.visible')
  })
})
