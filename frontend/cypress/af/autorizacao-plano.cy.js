describe('AF-09 — data de autorização', () => {
  it('exibe a data recebida da API e mantém planos antigos sem data', () => {
    const autorizadoEm = '2026-12-01T18:30:00Z'
    const antigo = {
      id: 'antigo', titulo: 'Plano antigo', objetivo: 'Objetivo anterior',
      estado: 'RASCUNHO', criadoEm: '2026-11-01T12:00:00Z', autorizadoEm: null, acoes: [],
    }
    const novo = { ...antigo, id: 'novo', titulo: 'Plano novo', autorizadoEm }
    const planos = [antigo]
    cy.intercept('POST', '/api/auth/login', { token: 'teste', nome: 'Ana', perfil: 'COLABORADOR' })
    cy.intercept('GET', '/api/avaliacoes', [])
    cy.intercept('GET', '/api/ia/planos', pedido => pedido.reply({ body: planos }))
    cy.intercept('POST', '/api/ia/planos', pedido => {
      expect(pedido.body).to.deep.equal({ objetivo: 'Praticar comunicação', autorizaLeitura: true })
      planos.unshift(novo)
      pedido.reply({ statusCode: 201, body: novo })
    }).as('gerar')
    cy.visit('/')
    cy.get('input[name=login]').type('ana')
    cy.get('input[name=senha]').type('teste')
    cy.contains('button', /^Entrar$/).click()
    cy.contains('button', 'Orientação').click()
    cy.contains('.af-lista > li', 'Plano antigo').should('contain.text', 'Autorização não registrada')
    cy.get('textarea').type('Praticar comunicação')
    cy.contains('button', 'Gerar rascunho').should('be.disabled')
    cy.get('input[type=checkbox]').check()
    cy.contains('button', 'Gerar rascunho').click()
    cy.wait('@gerar')
    const data = new Date(autorizadoEm).toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' })
    cy.contains('.af-lista > li', 'Plano novo')
      .should('contain.text', `Leitura do histórico autorizada em ${data}`)
    cy.contains('button', 'Avaliações').click()
    cy.contains('button', 'Orientação').click()
    cy.contains('.af-lista > li', 'Plano novo').should('contain.text', data)
    cy.contains('.af-lista > li', 'Plano antigo').should('contain.text', 'Autorização não registrada')
  })
})
