# Leonardo Godinho da Silva · RA 236764
## AF-03 e AF-04 | Guia para a apresentação individual

Branch Leonardo-AF-03-04, base 834ae99. A revisão foi desenvolvida em uma cópia da branch. O patch entregue pode ser verificado na raiz do checkout com **git apply --check** seguido do caminho do patch.

### AF-03 | De onde vem o percentual?

Antes, o colaborador recebia o nome da classe e a versão. Agora o FastAPI carrega uma vez o par modelo–manifesto para a requisição. O mesmo classificador recebe a mesma linha de três notas em predict e predict_proba. As colunas da segunda resposta seguem classes_. Procurar a posição do rótulo retornado por predict permite selecionar o valor certo, inclusive quando a ordem dos nomes muda.

Em uma árvore de decisão, a estimativa reflete a distribuição das classes observadas na folha que recebeu as notas. Uma folha pura pode produzir 100%. A acurácia é calculada sobre um conjunto de teste inteiro. O conjunto é sintético e o projeto não mediu calibração. No vídeo, apresente o valor como **probabilidade estimada do nível previsto**. O treinamento, o conjunto de dados e os hiperparâmetros continuam os da base.

### AF-04 | O que acontece na segunda classificação?

Antes, um UPDATE substituía o nível, a versão e o instante. Agora o POST atualiza a projeção corrente e acrescenta uma linha em af_classificacoes. A chave estrangeira aponta para a avaliação. As duas operações usam a transação do adaptador de persistência. Se a inserção falhar, o UPDATE também deve ser desfeito. A chamada de rede acontece antes da transação. Uma falha de inferência termina o caso de uso antes da gravação.

O UPDATE adquire o bloqueio da linha no PostgreSQL. Duas chamadas para a mesma avaliação podem inferir em paralelo, mas a segunda escrita aguarda a primeira. Cada transação recebe seu ID de histórico depois de obter o bloqueio. O GET ordena por ID decrescente, inclusive quando os instantes coincidem. A classificação atual corresponde à última gravação. Duas chamadas bem-sucedidas geram dois registros mesmo que os níveis sejam iguais.

A V2 copia uma vez a última classificação conhecida de cada avaliação que já tinha nível. Um campo legado ausente permanece nulo. A versão anterior da aplicação já havia descartado reclassificações sobrescritas, o que impede reconstruí-las. A avaliação pendente continua sem registros. Para históricos extensos, uma evolução possível é paginar o GET.

### Arquitetura hexagonal | Como apresentar o código

1. **Entrada.** O Vue chama o gateway Nginx. A rota /api/avaliacoes segue para Aprendizagem. CompetenciasHttp recebe o JWT, extrai o subject e entrega o titular ao caso de uso. O cliente não escolhe o titular no corpo.
2. **Aplicação.** Competencias.buscar valida a associação entre titular e avaliação antes da inferência ou da consulta. Um ID inexistente e um ID alheio produzem o mesmo 404. Competencias depende das interfaces Modelo e Avaliacoes.
3. **Inferência.** PrevisaoFastApi implementa Modelo, chama POST /predict e valida nível, versão e intervalo da probabilidade. Respostas inválidas ou falhas do serviço seguem para o tratamento de modelo indisponível (503).
4. **Persistência.** AvaliacoesJdbc implementa Avaliacoes. Na escrita, a cláusula WHERE verifica titular e ID. Na leitura, o JOIN volta à avaliação e filtra pelo titular. O histórico permanece consultável mesmo que o serviço ML esteja fora do ar.
5. **Interface.** O Vue usa Intl.NumberFormat em pt-BR, trata probabilidade nula como indisponível e consulta o histórico pelo GET. Após recarregar a página, é preciso entrar novamente porque o token da aplicação fica em memória.
6. **Comunicação.** O usuário precisa do resultado no retorno da classificação, por isso a inferência usa REST síncrono. O treinamento mantém o fluxo assíncrono com RabbitMQ. A alteração alcança os contêineres e componentes já presentes nos diagramas C4 do README.

### Demonstração pelo gateway

Na raiz, execute **docker compose up --build**. Em http://localhost:5173 entre como ana e abra Avaliações. Crie uma avaliação de Comunicação com notas 8, 9 e 8. Nas ferramentas de rede, anote o ID devolvido pelo POST de criação. Classifique, anote nível, versão e percentual, clique em Reclassificar e depois em Ver classificações. Mostre os dois registros. Recarregue, entre novamente como ana e consulte o mesmo ID. Com o token de bruno, o GET do mesmo histórico deve retornar 404. Em um ambiente de demonstração isolado, pare apenas o serviço ml com **docker compose stop ml**, tente reclassificar e compare o GET antes e depois. Reinicie com **docker compose start ml**. O guia descreve o roteiro para validação. O bloqueio do Docker impediu coletar respostas reais pelo gateway nesta sessão.

### O que os testes verificam

- CompetenciasTest usa Mockito para isolar as duas portas. Um erro de titularidade evita consultar o modelo; uma falha de ML evita chamar a gravação. O teste novo verifica que o histórico alheio não é lido.
- PrevisaoFastApiTest exercita o adaptador Spring com transporte simulado. A resposta de teste de nível INTERMEDIARIO, versão v1 e probabilidade 0.75 foi aceita. Campo ausente, nulo, negativo e maior que um foram rejeitados.
- test_modelo.py mantém os testes de treino/carga e acrescenta uma distribuição controlada de 0,70 com três classes em ordem explícita. Também inicia Uvicorn na interface local com modelo treinado para verificar o POST e o 422 de nota inválida. A execução depende das bibliotecas Python do serviço.
- HistoricoPostgresIT usa um esquema isolado no PostgreSQL de CI. Aplica V1, insere um legado, aplica V2, solicita duas escritas concorrentes e força uma restrição a falhar no histórico. Compara o estado anterior e posterior ao rollback. A conexão foi bloqueada antes da migração.
- fluxos.cy.js cobre criação, percentual, duas classificações, nova sessão e isolamento de bruno. Um cenário com respostas simuladas verifica a apresentação de um legado e de um 503.

### Evidências e limites

A suíte Maven padrão aprovou 42 testes no Java 26. O frontend compilou. O teste PostgreSQL é executado separadamente da suíte padrão. Permanecem pendentes o serviço Python com as dependências reais, o PostgreSQL, Cypress e a execução integrada pelo gateway. [Registro das execuções](evidencias/Leonardo_AF_03_04.md).

### Localização dos trechos para mostrar

Os caminhos abaixo são relativos à raiz do repositório  `C:\Users\lnrdg\OneDrive\Documentos\FACENS\DevOps\Grupo_5_PraticaATDD`.

| Arquivo e linha | Trecho |
|---|---|
| [services/ml/af_ml/api.py:49](../services/ml/af_ml/api.py#L49) | `indice =` |
| [src/main/java/org/example/grupo_5_praticaatdd/af/CompetenciasHttp.java:55](../src/main/java/org/example/grupo_5_praticaatdd/af/CompetenciasHttp.java#L55) | `@GetMapping("/{id}/classificacoes")` |
| [src/main/java/org/example/grupo_5_praticaatdd/af/Competencias.java:25](../src/main/java/org/example/grupo_5_praticaatdd/af/Competencias.java#L25) | `interface Avaliacoes` |
| [src/main/java/org/example/grupo_5_praticaatdd/af/Competencias.java:60](../src/main/java/org/example/grupo_5_praticaatdd/af/Competencias.java#L60) | `List<Classificacao> classificacoes(String titular, long id) {` |
| [src/main/java/org/example/grupo_5_praticaatdd/af/PrevisaoFastApi.java:29](../src/main/java/org/example/grupo_5_praticaatdd/af/PrevisaoFastApi.java#L29) | `public Competencias.Previsao prever` |
| [src/main/java/org/example/grupo_5_praticaatdd/af/AvaliacoesJdbc.java:43](../src/main/java/org/example/grupo_5_praticaatdd/af/AvaliacoesJdbc.java#L43) | `@org.springframework.transaction` |
| [src/main/java/org/example/grupo_5_praticaatdd/af/AvaliacoesJdbc.java:61](../src/main/java/org/example/grupo_5_praticaatdd/af/AvaliacoesJdbc.java#L61) | `select c.*` |
| [src/main/resources/db/af-aprendizagem/V2__historico_classificacoes.sql:14](../src/main/resources/db/af-aprendizagem/V2__historico_classificacoes.sql#L14) | `INSERT INTO` |
| [frontend/src/components/af/AfAvaliacoes.vue:19](../frontend/src/components/af/AfAvaliacoes.vue#L19) | `async function consultarHistorico` |
| [src/test/java/org/example/grupo_5_praticaatdd/af/CompetenciasTest.java:15](../src/test/java/org/example/grupo_5_praticaatdd/af/CompetenciasTest.java#L15) | `void historicoExigeTitular` |
| [src/test/java/org/example/grupo_5_praticaatdd/af/PrevisaoFastApiTest.java:13](../src/test/java/org/example/grupo_5_praticaatdd/af/PrevisaoFastApiTest.java#L13) | `void recebeProbabilidade` |
| [src/test/java/org/example/grupo_5_praticaatdd/af/HistoricoPostgresIT.java:19](../src/test/java/org/example/grupo_5_praticaatdd/af/HistoricoPostgresIT.java#L19) | `void migraLegado` |
| [services/ml/test_modelo.py:27](../services/ml/test_modelo.py#L27) | `def test_http` |
| [frontend/cypress/af/fluxos.cy.js:32](../frontend/cypress/af/fluxos.cy.js#L32) | `cy.reload()` |
