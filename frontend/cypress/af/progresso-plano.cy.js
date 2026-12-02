function entrar() {
  cy.get('input[name=login]').type('ana')
  cy.get('input[name=senha]').type('teste')
  cy.contains('button', /^Entrar$/).click()
  cy.contains('button', 'Orientação').click()
}

describe('AF-10 — progresso do plano', () => {
  it('atualiza o resumo e a barra, conclui o plano e recupera o resultado ao recarregar', () => {
    // API simulada: o teste valida a interface. Persistência e concorrência são testadas no serviço.
    const plano = {
      id: 'plano-af10', titulo: 'Plano de comunicação', objetivo: 'Praticar comunicação',
      estado: 'ATIVO', criadoEm: '2026-12-01T18:31:00Z', autorizadoEm: '2026-12-01T18:30:00Z',
      progresso: { totalAcoes: 2, acoesConcluidas: 0, percentual: 0 },
      acoes: [1, 2].map(id => ({ id, descricao: `Prática ${id}`, curso: 'Curso', concluida: false })),
    }
    cy.intercept('POST', '/api/auth/login', { token: 'teste', nome: 'Ana', perfil: 'COLABORADOR' })
    cy.intercept('GET', '/api/avaliacoes', [])
    cy.intercept('GET', '/api/ia/planos', pedido => pedido.reply({ body: [plano] })).as('listar')
    cy.intercept('PATCH', '/api/ia/planos/plano-af10/acoes/*', pedido => {
      expect(pedido.body).to.deep.equal({ concluida: true })
      const id = Number(pedido.url.split('/').at(-1))
      plano.acoes.find(acao => acao.id === id).concluida = true
      const concluidas = plano.acoes.filter(acao => acao.concluida).length
      plano.progresso = { totalAcoes: 2, acoesConcluidas: concluidas, percentual: concluidas * 50 }
      plano.estado = concluidas === 2 ? 'CONCLUIDO' : 'ATIVO'
      pedido.reply({ body: plano })
    }).as('concluir')

    cy.visit('/')
    entrar()
    cy.wait('@listar')
    cy.get('.af-progresso').should('contain.text', '0 de 2 ações concluídas').and('contain.text', '0%')
    cy.get('progress').should('have.attr', 'max', '100').and('have.value', 0)
    cy.contains('Leitura do histórico autorizada em').should('be.visible')
    cy.contains('button', 'Marcar concluída').click()
    cy.wait('@concluir')
    cy.get('.af-progresso').should('contain.text', '1 de 2 ações concluídas').and('contain.text', '50%')
    cy.get('progress').should('have.value', 50)
    cy.get('.af-status').should('have.text', 'Ativo')

    cy.reload()
    entrar()
    cy.wait('@listar')
    cy.get('progress').should('have.value', 50)
    cy.contains('button', 'Marcar concluída').click()
    cy.wait('@concluir')
    cy.get('.af-progresso').should('contain.text', '2 de 2 ações concluídas').and('contain.text', '100%')
    cy.get('progress').should('have.value', 100)
    cy.get('.af-status').should('have.text', 'Concluído')
    cy.contains('button', 'Marcar concluída').should('not.exist')

    cy.reload()
    entrar()
    cy.wait('@listar')
    cy.get('progress').should('have.value', 100)
    cy.get('.af-status').should('have.text', 'Concluído')
    cy.contains('button', 'Marcar concluída').should('not.exist')
    cy.contains('Leitura do histórico autorizada em').should('be.visible')
  })

  it('não oferece conclusão para rascunhos ou planos rejeitados e aceita plano vazio antigo', () => {
    cy.intercept('POST', '/api/auth/login', { token: 'teste', nome: 'Ana', perfil: 'COLABORADOR' })
    cy.intercept('GET', '/api/avaliacoes', [])
    cy.intercept('GET', '/api/ia/planos', ['RASCUNHO', 'REJEITADO'].map(estado => ({
      id: estado, titulo: estado, objetivo: 'Objetivo', estado,
      criadoEm: '2026-11-01T12:00:00Z', autorizadoEm: null, acoes: [],
    })))
    cy.visit('/')
    entrar()
    cy.get('progress').should('have.length', 2).each(barra => cy.wrap(barra).should('have.value', 0))
    cy.contains('button', 'Marcar concluída').should('not.exist')
    cy.contains('Autorização não registrada').should('be.visible')
  })
})
