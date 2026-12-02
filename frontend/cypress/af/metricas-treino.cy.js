describe('AF-12 — métricas de treinamento por classe', () => {
  it('mostra acertos, erros e matriz por nível e aceita treinamentos antigos', () => {
    const metricasPorClasse = [
      { nivel: 'BASICO', suporte: 2, acertos: 1, erros: 1, precisao: 1, recall: 0.5, f1: 0.6667,
        previsoes: { BASICO: 1, INTERMEDIARIO: 1, AVANCADO: 0 } },
      { nivel: 'INTERMEDIARIO', suporte: 2, acertos: 1, erros: 1, precisao: 0.5, recall: 0.5, f1: 0.5,
        previsoes: { BASICO: 0, INTERMEDIARIO: 1, AVANCADO: 1 } },
      { nivel: 'AVANCADO', suporte: 1, acertos: 1, erros: 0, precisao: 0.5, recall: 1, f1: 0.6667,
        previsoes: { BASICO: 0, INTERMEDIARIO: 0, AVANCADO: 1 } },
    ]
    cy.intercept('POST', '/api/auth/login', { token: 'teste', nome: 'Gestor', perfil: 'GESTOR', expiraEmSegundos: 1800 })
    cy.intercept('GET', '/api/treinamentos', [
      { jobId: 'novo', versaoDataset: 'comunicacao-v2', status: 'CONCLUIDO', acuracia: 0.6, metricasPorClasse },
      { jobId: 'antigo', versaoDataset: 'comunicacao-v1', status: 'CONCLUIDO', acuracia: 0.85 },
    ])
    cy.visit('/')
    cy.get('input[name=login]').type('gestor')
    cy.get('input[name=senha]').type('teste')
    cy.contains('button', /^Entrar$/).click()
    cy.contains('summary', 'Métricas por nível').click()
    cy.contains('caption', 'Qualidade por nível').parent().within(() => {
      cy.get('tbody tr').should('have.length', 3)
      cy.contains('tbody tr', 'Básico').should('contain.text', '100.0%').and('contain.text', '50.0%').and('contain.text', '66.7%')
      cy.contains('tbody tr', 'Básico').find('td').then(celulas => {
        expect([...celulas].slice(0, 3).map(c => c.textContent)).to.deep.equal(['2', '1', '1'])
      })
    })
    cy.contains('caption', 'Matriz de confusão').parent().within(() => {
      cy.contains('tbody tr', 'Básico').find('td').then(celulas => {
        expect([...celulas].map(c => c.textContent)).to.deep.equal(['1', '1', '0'])
      })
    })
    cy.screenshot('rafael-af12-metricas', { capture: 'fullPage' })
    cy.contains('Métricas por nível não disponíveis para este treinamento.').should('be.visible')
    cy.contains('button', 'Atualizar').click()
    cy.get('.af-metricas').should('have.length', 1)
  })
})
