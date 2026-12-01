function entrar(usuario) {
  cy.visit('/')
  cy.get('input[name=login]').type(usuario)
  cy.env(['senhaAf']).then(({ senhaAf }) => {
    cy.get('input[name=senha]').type(senhaAf, { log: false })
  })
  cy.contains('button', /^Entrar$/).click()
}

describe('AF pelo gateway', () => {
  it('registra uma avaliação e salva a classificação real no histórico', () => {
    entrar('ana')
    cy.contains('h1', 'Avaliação de competências')
    cy.get('input[name=teoria]').type('8')
    cy.get('input[name=pratica]').type('9')
    cy.get('input[name=aplicacao]').type('8')
    cy.intercept('POST', '/api/avaliacoes').as('avaliacao')
    cy.contains('button', 'Salvar avaliação').click()
    cy.wait('@avaliacao').its('response.statusCode').should('eq', 201)
    cy.get('.af-lista > li').first().within(() => {
      cy.contains('button', 'Consultar classificação').click()
      cy.contains('Avançado').should('be.visible')
      cy.contains('Modelo').should('be.visible')
    })
  })

  it('mostra a recomendação com uma fonte do guia institucional', () => {
    entrar('ana')
    cy.contains('button', 'Recomendações').click()
    cy.contains('Guia institucional de comunicação').should('be.visible')
    cy.get('textarea').type('Quero escrever mensagens claras no trabalho.')
    cy.intercept('POST', '/api/ia/recomendacoes').as('recomendacao')
    cy.contains('button', 'Recomendar cursos').click()
    cy.wait('@recomendacao', { responseTimeout: 120000 }).its('response.statusCode').should('eq', 200)
    cy.get('.af-result').should('contain.text', 'Comunicação Clara')
      .and('contain.text', 'Guia institucional de comunicação')
  })

  it('exige autorização para gerar o plano e permite aprovar e concluir uma ação', () => {
    const objetivo = `Quero praticar a escrita de mensagens claras. Caso ${Date.now()}.`
    entrar('ana')
    cy.contains('button', 'Orientação').click()
    cy.get('textarea').type(objetivo)
    cy.contains('button', 'Gerar rascunho').should('be.disabled')
    cy.get('input[type=checkbox]').check()
    cy.contains('button', 'Gerar rascunho').click()
    cy.contains('.af-lista > li', objetivo, { timeout: 120000 }).within(() => {
      cy.contains('Aguardando sua decisão').should('be.visible')
      cy.contains('button', 'Aprovar').click()
      cy.contains('.af-status', 'Ativo').should('be.visible')
      cy.contains('button', 'Marcar concluída').first().click()
      cy.contains('Concluída').should('be.visible')
    })
  })

  it('permite ao gestor solicitar e acompanhar um trabalho de treinamento', () => {
    entrar('gestor')
    cy.contains('h1', 'Treinamentos de ML')
    cy.intercept('POST', '/api/treinamentos').as('solicitar')
    cy.contains('button', 'Solicitar treino').click()
    cy.wait('@solicitar').then(({ response }) => {
      expect(response.statusCode).to.eq(202)
      cy.contains('.af-lista > li', response.body.jobId, { timeout: 20000 })
        .should('contain.text', 'Concluído')
        .and('contain.text', 'ml-')
    })
  })
})
