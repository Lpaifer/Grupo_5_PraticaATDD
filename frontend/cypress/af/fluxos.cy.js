function entrar(usuario, visitar = true) {
  if (visitar) cy.visit('/')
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
    cy.wait('@avaliacao').then(({ response }) => {
      expect(response.statusCode).to.eq(201)
      cy.wrap(response.body.id).as('idCriado')
    })
    cy.get('.af-lista > li').first().within(() => {
      cy.contains('button', 'Consultar classificação').click()
      cy.contains('Avançado').should('be.visible')
      cy.contains('Modelo').should('be.visible')
      cy.contains(/Probabilidade estimada.*%/).should('be.visible')
      cy.contains('button', 'Reclassificar').click()
      cy.contains('button', 'Ver classificações').click()
      cy.get('ol li').should('have.length', 2)
    })
    cy.reload()
    entrar('ana', false)
    cy.get('.af-lista > li').first().within(() => {
      cy.contains('button', 'Ver classificações').click()
      cy.get('ol li').should('have.length', 2)
    })
    cy.get('@idCriado').then(id => {
      cy.env(['senhaAf']).then(({ senhaAf }) => {
        cy.request({ method: 'POST', url: '/api/auth/login', body: { login: 'bruno', senha: senhaAf }, log: false })
          .then(({ body }) => cy.request({ url: '/api/avaliacoes/' + id + '/classificacoes',
            headers: { Authorization: 'Bearer ' + body.token }, failOnStatusCode: false, log: false }))
          .its('status').should('eq', 404)
      })
    })
  })

  it('indica dados legados e preserva a classificação visível após falha', () => {
    const legado = { id: 12, competencia: 'COMUNICACAO', notas: { teoria: 5, pratica: 6, aplicacao: 7 },
      nivel: 'INTERMEDIARIO', versaoModelo: 'legado', probabilidade: null }
    cy.intercept('GET', '/api/avaliacoes', [legado])
    cy.intercept('GET', '/api/avaliacoes/12/classificacoes', [{ ...legado, id: 1 }])
    cy.intercept('POST', '/api/avaliacoes/12/classificacao', { statusCode: 503, body: { detail: 'Modelo indisponível' } })
    entrar('ana')
    cy.contains(/Probabilidade estimada indisponível/).should('be.visible')
    cy.contains('button', 'Ver classificações').click()
    cy.contains('ol li', 'legado').should('be.visible')
    cy.contains('button', 'Reclassificar').click()
    cy.get('[role=alert]').should('be.visible')
    cy.contains('ol li', 'legado').should('be.visible')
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

  it('permite ao gestor solicitar, acompanhar e filtrar trabalhos de treinamento', () => {
    entrar('gestor')
    cy.contains('h1', 'Treinamentos de ML')
    cy.intercept('POST', '/api/treinamentos').as('solicitar')
    cy.contains('button', 'Solicitar treino').click()
    cy.wait('@solicitar').then(({ response }) => {
      expect(response.statusCode).to.eq(202)
      cy.contains('.af-lista > li', response.body.jobId, { timeout: 20000 })
        .should('contain.text', 'Concluído')
        .and('contain.text', 'ml-')

      cy.get('select[name=estado-treino]').select('FALHOU')
      cy.contains('.af-lista > li', response.body.jobId).should('not.exist')
      cy.intercept('GET', '/api/treinamentos').as('atualizar')
      cy.contains('button', 'Atualizar').click()
      cy.wait('@atualizar').its('response.statusCode').should('eq', 200)
      cy.get('select[name=estado-treino]').should('have.value', 'FALHOU')
      cy.contains('.af-lista > li', response.body.jobId).should('not.exist')

      cy.get('select[name=estado-treino]').select('CONCLUIDO')
      cy.contains('.af-lista > li', response.body.jobId).should('be.visible')
    })
  })

  it('mostra a origem da nova tentativa e mantém a falha original no filtro', () => {
    const falha = {
      jobId: '44bbeddc-b818-46cc-8775-e2c08b872c83',
      versaoDataset: 'comunicacao-v2',
      status: 'FALHOU',
      codigoErro: 'TREINO_FALHOU',
      criadoEm: '2026-12-01T19:00:00Z',
    }
    const tentativa = {
      jobId: 'a28e5939-ccf5-4cfc-99f7-3b6d40eaebf1',
      jobOrigemId: falha.jobId,
      versaoDataset: falha.versaoDataset,
      status: 'PENDENTE',
      criadoEm: '2026-12-01T19:01:00Z',
    }
    const jobs = [falha]
    cy.intercept('GET', '/api/treinamentos', pedido => pedido.reply({ body: jobs }))
    cy.intercept('POST', `/api/treinamentos/${falha.jobId}/retentativas`, pedido => {
      expect(pedido.headers['idempotency-key']).to.match(/^[a-f0-9]{32}$/)
      jobs.unshift(tentativa)
      pedido.reply({ statusCode: 202, body: tentativa })
    }).as('retentativa')

    entrar('gestor')
    cy.get('select[name=estado-treino]').select('FALHOU')
    cy.contains('.af-lista > li', falha.jobId).within(() => {
      cy.contains('button', 'Tentar novamente').click()
    })
    cy.wait('@retentativa').its('response.statusCode').should('eq', 202)
    cy.contains('[role=status]', `Nova tentativa registrada: ${tentativa.jobId}`).should('be.visible')
    cy.contains('.af-lista > li', falha.jobId).should('contain.text', 'Falhou')
    cy.contains('.af-lista > li', tentativa.jobId).should('not.exist')

    cy.get('select[name=estado-treino]').select('PENDENTE')
    cy.contains('.af-lista > li', tentativa.jobId)
      .should('contain.text', `Tentativa do treino ${falha.jobId}`)
      .and('contain.text', 'Pendente')
  })
})
