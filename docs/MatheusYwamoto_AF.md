# Matheus Arizono · RA 235912 · Evoluções AF-07 e AF-08

## AF-07 · Abrir um guia indexado
- `GET /api/ia/fontes/{id}` devolve título, versão, curso e conteúdo; guia inexistente ou não indexado retorna 404.
- Em **Recomendações**, use **Abrir guia** em Fontes institucionais.
- Testes: `FonteTest` e `frontend/cypress/af/guias.cy.js`.

## AF-08 · Restringir a recomendação
- `POST /api/ia/recomendacoes` aceita o campo opcional `guias` (lista de IDs). Sem o campo, busca em todos.
- Lista vazia retorna 400; ID desconhecido retorna 404.
- O filtro é aplicado antes do limite de duas fontes.
- Testes: `GuiasSelecionadosTest` e `frontend/cypress/af/guias.cy.js`.

## Como validar
```sh
cd services && mvn -pl ia -am test
docker compose up --build
cd frontend && npx cypress run --config-file cypress.af.config.js --spec cypress/af/guias.cy.js
```
