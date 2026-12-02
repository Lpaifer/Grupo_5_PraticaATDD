describe('AF-07 e AF-08 — guias institucionais', () => {
  const guias = [
    { id: 'guia-comunicacao', titulo: 'Guia de comunicação', versao: '1.0', curso: 'Comunicação Clara', trecho: 'Resumir em três frases.' },
    { id: 'guia-feedback', titulo: 'Guia de feedback', versao: '1.0', curso: 'Feedback e Escuta Ativa', trecho: 'Usar fatos observáveis.' },
  ]

  beforeEach(() => {
    cy.intercept('POST', '/api/auth/login', { token: 'teste', nome: 'Ana', perfil: 'COLABORADOR' })
    cy.intercept('GET', '/api/avaliacoes', [])
    cy.intercept('GET', '/api/ia/fontes', guias)
    cy.intercept('GET', '/api/ia/fontes/guia-feedback', guias[1]).as('abrir')
    cy.intercept('POST', '/api/ia/recomendacoes', { estado: 'SEM_EVIDENCIA', explicacao: 'Nada.', referencias: [] }).as('recomendar')
    cy.visit('/')
    cy.get('input[name=login]').type('ana')
    cy.get('input[name=senha]').type('teste')
    cy.contains('button', /^Entrar$/).click()
    cy.contains('button', 'Recomendações').click()
  })

  it('abre um guia com conteúdo e versão', () => {
    cy.get('button[aria-label="Abrir Guia de feedback"]').click()
    cy.wait('@abrir')
    cy.get('.af-guia').should('contain.text', 'Versão 1.0').and('contain.text', 'Usar fatos observáveis.')
  })

  it('envia somente os guias selecionados', () => {
    cy.get('textarea').type('Melhorar feedback')
    cy.contains('label', 'Guia de feedback').find('input').check()
    cy.contains('button', 'Recomendar cursos').click()
    cy.wait('@recomendar').its('request.body').should('deep.equal', { objetivo: 'Melhorar feedback', guias: ['guia-feedback'] })
    cy.contains('label', 'Guia de feedback').find('input').uncheck()
    cy.contains('button', 'Recomendar cursos').click()
    cy.wait('@recomendar').its('request.body').should('deep.equal', { objetivo: 'Melhorar feedback' })
  })
})
