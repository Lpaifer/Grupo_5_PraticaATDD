# Grupo 5 - Prática ATDD

## Educação Continuada Gamificada

Projeto desenvolvido para a disciplina de DevOps & QA utilizando os conceitos de Acceptance Test Driven Development (ATDD), combinando BDD e TDD.

O estudo de caso é uma plataforma de educação continuada gamificada. Alunos dos planos Básico ou Premium concluem cursos, recebem três cursos adicionais a cada conclusão aprovada (curso concluído e nota final de pelo menos 7,0) e podem consultar o histórico de tentativas e liberações acumuladas.

## Avaliação Final (AF) — implementação e entrega

O projeto **AF grupo 5 prática ATDD** estende o fluxo atual de cursos com avaliação de competências, recomendações baseadas em documentos e acompanhamento da orientação e do treinamento de modelos. A base da AC1/AC2 já tem cadastros, conclusões, recompensas, Ranking, Vue, PostgreSQL e esteira de testes.

**Arquitetura adotada:** Alternativa B com Aprendizagem, IA, Treinamento e ML. A divisão por integrante serve para a revisão e para o vídeo. O histórico de commits e PRs deve registrar a contribuição real de cada pessoa.

**Tech lead da AF: Lucas Paifer (RA 236576).** Responsável pela revisão técnica dos PRs e pela aprovação do merge na branch de entrega.

O estudo de caso da AF define cinco RFs e cinco RNFs, pede comparação arquitetural, C4 de contêineres, justificativa de REST/RabbitMQ, três ASRs e um ADR. O enunciado da entrega também exige código em Spring Boot, Spring AI e FastAPI, dois requisitos novos por integrante, frontend, gateway, execução por um único comando e vídeo em equipe. [Estudo de caso AF_Facens_v3.pdf no Canvas](https://facens.instructure.com/courses/18468/files/6168422?wrap=1).

### Executar a AF

Na raiz do projeto, com o Docker Desktop aberto:

```sh
docker compose up --build
```

Acesse [o frontend em localhost:5173](http://localhost:5173). Entre como `ana` ou `bruno` para avaliar competências, consultar recomendações e aprovar planos. Entre como `gestor` para solicitar treinamento e usar os cadastros e o Ranking da AC2. A senha padrão das três contas fictícias é `AfGrupo5Demo!`.

O Compose prepara os bancos, migrações, contas, chaves locais e modelos. No primeiro acesso, a área de Recomendações pode aguardar as três fontes serem indexadas. O serviço `modelos` termina com código 0 após instalar `qwen3:1.7b` e `nomic-embed-text` no volume do Ollama. O primeiro build requer internet e cerca de 1,7 GB para esses dois modelos, além das imagens e caches. A execução usa CPU e o único acesso HTTP publicado é o gateway. [Compose da AF](compose.yaml)

### 1. Divisão de trabalho — 12 requisitos novos, dois por integrante

Os IDs `AF-01` a `AF-12` identificam incrementos internos do grupo. `RF01` a `RF05` nesta seção seguem o PDF da AF. Cadastro e consulta básicos de colaboradores e cursos (`RF01`) reaproveitam Aluno e Curso da AC1. A avaliação por competência, o acesso individual e a evolução são incrementos sobre essa base. O Ranking e a recompensa seguem como regressão da AC2.

| Integrante | Requisito novo 1 e aceite | Requisito novo 2 e aceite |
| --- | --- | --- |
| Beatriz Canaveze Fontolan Soares · 235099 | **AF-01 · Registrar avaliação** (`RF01`, entrada de `RF02`). Colaborador autenticado seleciona uma competência, preenche o formulário e salva as notas validadas. Entrada inválida é rejeitada sem gravar avaliação. | **AF-02 · Acompanhar evolução individual** (cenário, `RF02`). Exibir histórico de avaliações com datas, notas, níveis e versões já calculados. Duas avaliações da mesma competência aparecem em ordem, com estado para histórico vazio. |
| Leonardo Godinho da Silva · 236764 | **AF-03 · Inferir nível no FastAPI** (`RF02`). Servir classificador treinado com dados sintéticos versionados. `POST /predict` valida as features e retorna nível e versão do modelo ativo. Fixtures verificam previsões conhecidas. | **AF-04 · Consultar classificação pela aplicação** (`RF02`, `RNF01`). Painel Vue chama Aprendizagem, que verifica titularidade da avaliação, consulta FastAPI por REST e grava o resultado no histórico. Indisponibilidade exibe mensagem e preserva a avaliação para nova tentativa. |
| Lucas Paifer · 236576 | **AF-05 · Solicitar treinamento** (`RF05`, `RNF02`). Gestor seleciona uma versão de dataset de demonstração. O serviço de Treinamento registra a solicitação e responde `202` com ID, inclusive com o ML parado. O envio ao RabbitMQ parte da outbox. | **AF-06 · Acompanhar o treinamento** (`RF05`). Tela lista as solicitações do gestor e acompanha `PENDENTE`, `EM_EXECUCAO`, `CONCLUIDO` e `FALHOU`. Eventos repetidos ou atrasados não revertem estados. A conclusão mostra a versão treinada e a falha mostra um motivo resumido. |
| Matheus Arizono · 235912 | **AF-07 · Disponibilizar fontes institucionais** (`RF03`). Indexar automaticamente documentos de demonstração versionados e exibir as fontes disponíveis com título e versão. Reiniciar a indexação com o mesmo corpus mantém a quantidade de trechos. | **AF-08 · Recomendar cursos com RAG** (`RF03`). Spring AI recupera trechos pertinentes e explica a indicação de cursos existentes, com fontes visíveis na tela. Sem evidência suficiente, a tela informa essa condição. |
| Matheus Marcolino · 161109 | **AF-09 · Propor um plano de orientação** (`RF04`, `RNF03`). Com autorização explícita para consultar seus dados, o agente usa ferramentas de leitura permitidas e propõe ações. A tela mostra o rascunho para revisão. | **AF-10 · Aprovar e acompanhar um plano** (`RF04`, `RNF03`). O titular confirma ou rejeita a proposta na tela. Só a confirmação ativa o plano, e ações concluídas atualizam o progresso. Confirmações repetidas não duplicam o plano. |
| Rafael Amorim · 223380 | **AF-11 · Autenticar e controlar acesso** (`RNF03`, suporte a `RF01`–`RF05`). Tela de login, perfis de colaborador e gestor e vínculo de usuário a colaborador em Aprendizagem. Cada API Java valida a identidade e aplica as permissões da sua capacidade. Testar acesso de dois usuários distintos e rejeição de treinamento por colaborador. | **AF-12 · Executar treinamento assíncrono** (`RF05`, `RNF02`). Worker Python consome o job, treina e avalia com dataset conhecido, publica eventos e disponibiliza uma versão válida para o FastAPI. Uma falha de treino preserva o modelo anterior. |

| Requisitos | O que mostrar na gravação | Código para abrir |
| --- | --- | --- |
| AF-01 e AF-02 | Salvar duas avaliações com notas diferentes e mostrar a evolução no histórico da própria conta. | [Tela de avaliação](frontend/src/components/af/AfAvaliacoes.vue), [casos de uso](src/main/java/org/example/grupo_5_praticaatdd/af/Competencias.java) e [adapter JDBC](src/main/java/org/example/grupo_5_praticaatdd/af/AvaliacoesJdbc.java) |
| AF-03 e AF-04 | Classificar a avaliação pela tela e identificar a versão do modelo. Mostrar que a regra de aprovação de cursos da AC2 é separada dessa classificação. | [FastAPI](services/ml/af_ml/api.py), [classificador](services/ml/af_ml/modelo.py) e [adapter REST Java](src/main/java/org/example/grupo_5_praticaatdd/af/PrevisaoFastApi.java) |
| AF-05 e AF-06 | Como gestor, solicitar e acompanhar o mesmo ID de job até a conclusão. Mostrar a gravação do pedido e da outbox na mesma transação. | [Painel](frontend/src/components/af/AfTreinos.vue), [persistência de jobs](services/treinamento/src/main/java/br/af/treinamento/JobsJdbc.java) e [RabbitMQ](services/treinamento/src/main/java/br/af/treinamento/JobsRabbit.java) |
| AF-07 e AF-08 | Mostrar as fontes e consultar “Quero escrever mensagens claras no trabalho”. Conferir o curso Comunicação Clara e o trecho do Guia de comunicação. | [Corpus institucional](services/ia/src/main/resources/db/migration/V1__corpus_e_orientacao.sql), [recuperação vetorial](services/ia/src/main/java/br/af/ia/CorpusPgvector.java) e [Recomendações](frontend/src/components/af/AfRecomendacoes.vue) |
| AF-09 e AF-10 | Autorizar a leitura, gerar rascunho, aprovar e marcar uma ação concluída. Mostrar que um rascunho rejeitado não fica ativo. | [Ferramentas e geração Spring AI](services/ia/src/main/java/br/af/ia/OllamaAssistente.java), [regra de orientação](services/ia/src/main/java/br/af/ia/Orientacao.java) e [tela de planos](frontend/src/components/af/AfPlanos.vue) |
| AF-11 e AF-12 | Comparar as áreas do gestor e do colaborador. Mostrar o worker treinando em segundo plano e o FastAPI adotando a versão validada. | [Login](src/main/java/org/example/grupo_5_praticaatdd/af/IdentidadeAf.java), [validação dos tokens](services/security/src/main/java/br/af/security/TokensAf.java) e [worker](services/ml/af_ml/worker.py) |

### 2. Decisão arquitetural

**ADR-AF-001 — Alternativa B, arquitetura de microsserviços.** A alternativa A concentraria as funções Java em um deploy, simplificando transações e operação. Para a AF, adotar a alternativa B para que Aprendizagem, IA e Treinamento possam evoluir e ser implantados separadamente. ML também tem ciclo próprio, com processos distintos para previsão e treino. Uma mudança na recomendação pode ser entregue só no serviço de IA. Um treino pode seguir em segundo plano enquanto o usuário consulta suas avaliações. Cada API tem imagem, configuração, health check e testes próprios no mesmo repositório.

| Capacidade | Responsabilidade e dados sob sua gestão |
| --- | --- |
| **Aprendizagem · Spring Boot** | Evoluir a aplicação atual. Gerencia identidade da demo, colaboradores, cursos, conclusões, Ranking, avaliações e histórico. Persiste o resultado da inferência associado à avaliação. |
| **IA · Spring Boot + Spring AI** | Gerencia documentos, vetores, recomendações, propostas e planos de orientação. Consulta o catálogo e o histórico autorizado por REST em Aprendizagem. |
| **Treinamento · Spring Boot + Spring AMQP** | Gerencia solicitações, estado dos jobs e outbox. Publica pedidos e consome os resultados do treinamento via RabbitMQ. |
| **ML · FastAPI + worker Python** | FastAPI atende previsões. O worker roda treino e avaliação e publica artefatos versionados. Os dois processos compartilham somente o armazenamento de artefatos gerenciado pela capacidade de ML, com leitura no FastAPI e escrita no worker. |

No Docker de laboratório, uma instância PostgreSQL hospeda três bancos lógicos, cada um com usuário, permissões e migrações do serviço proprietário. O pgvector fica no banco da IA. Consultas entre serviços passam por APIs e eventos. O custo da separação inclui mais processos, falhas de rede, contratos e consistência eventual. Compartilhar a instância PostgreSQL reduz o custo da demo e mantém um ponto comum de falha na infraestrutura.

Aplicar arquitetura hexagonal por serviço. Controllers e consumidores entram pelos casos de uso. Portas conectam os casos de uso a JPA, REST, RabbitMQ e Spring AI. Em IA, ferramentas de leitura passam por casos de uso que verificam autorização e titularidade. Usar o recorte de Ranking da B1 como exemplo de direção das dependências.

**C4 nível 1 · Contexto.** O colaborador registra e acompanha avaliações, consulta sugestões e aprova orientação. O gestor administra cadastros e acompanha os trabalhos de treinamento. Ambos usam o navegador e os componentes de IA ficam no ambiente Docker do projeto.

```mermaid
flowchart LR
    colaborador["Pessoa · Colaborador"]
    gestor["Pessoa · Gestor"]
    af["Sistema · AF grupo 5 prática ATDD"]
    colaborador -->|"Avalia competências, consulta cursos e aprova planos"| af
    gestor -->|"Administra cadastros e solicita treinamento de ML"| af
```

**C4 nível 2 · Contêineres.** Aprendizagem, IA, Treinamento, FastAPI e worker são processos com deploy separado. FastAPI e worker são compilados pelo mesmo Dockerfile, com comandos e permissões diferentes no volume de modelos.

```mermaid
flowchart LR
    pessoa["Colaborador ou gestor"]
    subgraph af["AF grupo 5 prática ATDD · ambiente Docker da AF"]
        web["Frontend Vue + gateway Nginx<br/>Entrada HTTP e rotas públicas"]
        aprendizagem["Aprendizagem · Spring Boot<br/>Identidade, avaliações, cursos e Ranking"]
        ia["IA · Spring Boot + Spring AI<br/>RAG e orientação"]
        jobs["Treinamento · Spring Boot<br/>Solicitações, status e eventos"]
        subgraph pg["PostgreSQL · instância de laboratório"]
            db_aprendizagem[("Banco Aprendizagem")]
            db_ia[("Banco IA + pgvector")]
            db_jobs[("Banco Treinamento")]
        end
        ml["API FastAPI<br/>Inferência de competência"]
        mq["RabbitMQ<br/>Fila de jobs e fila de resultados"]
        worker["Worker Python<br/>Treinamento e avaliação"]
        model[("Volume de modelos<br/>Artefatos versionados")]
        ollama["Ollama local<br/>Embeddings e geração"]
        web -->|"REST /api · rotas do legado, login e avaliações"| aprendizagem
        web -->|"REST /api/ia"| ia
        web -->|"REST /api/treinamentos"| jobs
        aprendizagem -->|"JDBC"| db_aprendizagem
        ia -->|"JDBC"| db_ia
        jobs -->|"JDBC"| db_jobs
        aprendizagem -->|"REST /predict"| ml
        ia -->|"REST · catálogo e histórico autorizado"| aprendizagem
        ia -->|"HTTP via Spring AI"| ollama
        jobs -->|"AMQP · jobs"| mq
        mq -->|"AMQP · jobs"| worker
        worker -->|"AMQP · eventos de estado"| mq
        mq -->|"AMQP · eventos de estado"| jobs
        worker -->|"publica versão válida"| model
        model -->|"leitura"| ml
    end
    pessoa -->|"HTTP pelo navegador"| web
```

**C4 nível 3 · Componentes e direção das dependências.** As setas contínuas representam dependência ou chamada. As tracejadas indicam um adapter que implementa uma porta.

```mermaid
flowchart LR
    subgraph ap["Aprendizagem"]
        http1["CompetenciasHttp · REST"] --> uso1["Competencias"]
        uso1 --> porta1["Portas Avaliacoes e Modelo"]
        jdbc1["AvaliacoesJdbc · PostgreSQL"] -.-> porta1
        ml1["PrevisaoFastApi · REST"] -.-> porta1
    end
    subgraph ia3["IA"]
        http2["OrientacaoHttp · REST"] --> uso2["Orientacao"]
        uso2 --> porta2["Portas Índice, Aprendizagem, Assistente e Planos"]
        adapt2["pgvector, REST, Spring AI e JDBC"] -.-> porta2
    end
    subgraph treino3["Treinamento"]
        http3["TreinamentosHttp · REST"] --> uso3["Treinamentos"]
        broker3["JobsRabbit · entrada de eventos e saída da outbox"] --> uso3
        uso3 --> porta3["Porta Jobs"]
        jdbc3["JobsJdbc · PostgreSQL"] -.-> porta3
    end
    subgraph ml3["ML"]
        predict["FastAPI · /predict"] --> ativo["modelo.ativo · versão em uso"]
        receber["worker.receber · AMQP"] --> treinar["modelo.treinar · scikit-learn"]
        treinar --> artefato["Manifesto e artefato"]
        ativo --> artefato
    end
```

**C4 nível 4 · Código do caso de uso de classificação.** O controller passa o titular do token e o ID da avaliação. O caso de uso consulta a avaliação pelo titular, envia as notas ao modelo e grava o nível e a versão no histórico. Um `404` por titularidade acontece antes da chamada de ML. [Competencias](src/main/java/org/example/grupo_5_praticaatdd/af/Competencias.java)

```mermaid
classDiagram
    CompetenciasHttp --> Competencias : classificar(titular, id)
    Competencias --> Avaliacoes : buscar e classificar
    Competencias --> Modelo : prever(notas)
    AvaliacoesJdbc ..|> Avaliacoes
    PrevisaoFastApi ..|> Modelo
    class Avaliacoes {
        <<interface>>
    }
    class Modelo {
        <<interface>>
    }
```

| Comunicação | Decisão e comportamento em falha |
| --- | --- |
| Navegador → gateway → APIs Java por REST | Nginx serve o Vue e roteia `/api/ia` para IA e `/api/treinamentos` para Treinamento. Aprendizagem recebe login, avaliações e rotas da AC2. O gateway propaga o ID da requisição e concentra a entrada HTTP no host. |
| Aprendizagem → FastAPI por REST | Classificação requer resultado para mostrar ao usuário. Usar timeout com margem para o orçamento de 2 s. Se o modelo estiver indisponível, responder `503` e oferecer nova tentativa na tela. O cadastro e as consultas continuam. |
| IA → Aprendizagem por REST | Receber somente os dados necessários para a orientação ou recomendação, com a autorização do usuário e prazo de resposta definido. Aprendizagem valida a titularidade do histórico solicitado. |
| IA → Ollama por HTTP via Spring AI | RAG e agente consultam embeddings e geração com orçamento próprio de tempo. Retornar sinal claro de indisponibilidade ou falta de fonte e preservar avaliações e planos já salvos. |
| Treinamento ↔ worker por RabbitMQ | Treinamento tem duração variável e pode esperar. A API grava job e outbox na mesma transação, retorna `202` e publica `training.requested.v1`. O worker emite `training.started.v1`, `training.completed.v1` ou `training.failed.v1`. A tela lê o estado da API de Treinamento por REST. |

Para a demo, Aprendizagem emite tokens de curta duração assinados. As APIs Java verificam assinatura com a chave pública, emissor, público e validade do token. Cada operação aplica perfil e titularidade. Quando uma ferramenta do agente consulta Aprendizagem, usa a identidade da requisição autorizada pelo usuário. Gerar as chaves de laboratório automaticamente no Compose e restringir a chave privada a Aprendizagem.

**Três ASRs e provas planejadas.** Deploy isolado e regressão com IA desligada cobrem `RNF04`. Reusar o código de Aprendizagem, o gateway existente e uma instância PostgreSQL reduz o custo operacional de `RNF05`.

| ASR escolhido | Consequência arquitetural | Evidência para a AF |
| --- | --- | --- |
| **RNF01 · 95% das consultas de classificação em até 2 s com 300 usuários simultâneos** | Modelo carregado no FastAPI, inferência separada do treino e limite de tempo no REST de Aprendizagem. | Ensaio pelo gateway com 300 usuários virtuais autenticados em fase sustentada. Registrar hardware, configuração, duração, p95, falhas e percentual do total de consultas que retornaram sucesso dentro de 2 s. O alvo é ≥ 95% nesse percentual. |
| **RNF02 · Aceitar treinamento com ML indisponível** | Desacoplar aceite e processamento por outbox e fila durável, com correlação pelo ID do job. | Parar FastAPI e worker, solicitar treino, observar `202` e `PENDENTE`, religar e conferir avanço e conclusão com o mesmo ID. Verificar recuperação após reentrega. |
| **RNF03 · Proteger dados e limitar ferramentas do agente** | Identidade e titularidade no servidor, dados mínimos em mensagens/prompts e confirmação explícita antes da ativação de plano. | Testar duas contas, acesso cruzado bloqueado, proposta rejeitada sem alteração e aprovação válida com registro de autoria. Conferir que as ferramentas do modelo só permitem as consultas autorizadas. |

### 3. Contratos para começar

As rotas abaixo são o contrato inicial da AF. O primeiro PR registra exemplos de requisição e resposta para que Vue, Java e Python avancem em paralelo. Os endereços públicos usam o gateway e as rotas atuais de alunos, cursos, conclusões e Ranking mantêm seus formatos. Na AF, operações administrativas exigem perfil de gestor e dados pessoais são consultados pelo titular. A titularidade é derivada da identidade validada no servidor.

| Responsáveis pela integração | Contrato inicial | Resultado esperado |
| --- | --- | --- |
| Rafael e autores das APIs Java | `POST /api/auth/login` em Aprendizagem retorna token curto. As APIs recebem `Authorization: Bearer` e usam `sub` como identificador do usuário, com perfil `COLABORADOR` ou `GESTOR`. | Requisição autenticada chega ao serviço correto. Token ausente ou inválido retorna `401`. Perfil sem permissão retorna `403`. Uma busca de recurso privado de outro titular retorna `404`. |
| Beatriz e Leonardo | `POST /api/avaliacoes` cria a avaliação com `competencia` e três notas inteiras de 0 a 10 (`teoria`, `pratica` e `aplicacao`). `GET /api/avaliacoes` lista as avaliações do titular da mais recente para a mais antiga. `POST /api/avaliacoes/{id}/classificacao` consulta ML e registra a classificação atual. | Salvar retorna `201` com ID. Classificar retorna `200` com nível, versão e data da classificação. Falha no ML retorna `503` e a avaliação segue disponível para retomada. |
| Leonardo e Rafael | `POST /predict` no FastAPI recebe as mesmas três notas e retorna `nivel` (`BASICO`, `INTERMEDIARIO` ou `AVANCADO`) e `versaoModelo`. Worker e API versionam juntos a ordem das features, os rótulos e o artefato. | A resposta usa o modelo carregado. A ativação de uma versão treinada torna essa versão visível na próxima classificação bem-sucedida. |
| Lucas e Rafael | `POST /api/treinamentos` recebe `versaoDataset` e o cabeçalho `Idempotency-Key`, com escopo por gestor. Retorna `202`, `jobId`, `PENDENTE` e `Location` para `GET /api/treinamentos/{jobId}`. `GET /api/treinamentos` lista os jobs do gestor. Eventos RabbitMQ usam `eventId`, `jobId`, tipo versionado e horário UTC. | Reenvio da mesma solicitação retorna o mesmo job. Reutilizar a chave com dados diferentes retorna `409`. O consumidor registra `EM_EXECUCAO`, `CONCLUIDO` com versão ou `FALHOU` com código de erro. Estados terminais permanecem estáveis sob reentrega. |
| Matheus Arizono e Beatriz | `GET /api/ia/fontes` lista documentos indexados. `POST /api/ia/recomendacoes` recebe o objetivo da consulta e usa o catálogo de Aprendizagem via `GET /api/cursos`. | Resposta indica cursos reais com trecho, título e versão da fonte. Consulta sem evidência retorna o estado `SEM_EVIDENCIA`. |
| Matheus Marcolino, Beatriz e Rafael | `POST /api/ia/planos` recebe o objetivo e a autorização explícita de leitura. O agente pode chamar `GET /api/avaliacoes` e `GET /api/cursos` sob a identidade do titular. `GET /api/ia/planos/{id}` consulta o plano. `POST /api/ia/planos/{id}/decisao` aprova ou rejeita. `PATCH /api/ia/planos/{id}/acoes/{acaoId}` registra conclusão. | A geração cria `RASCUNHO`. A confirmação do titular muda para `ATIVO` e habilita o progresso. A rejeição muda para `REJEITADO`. A mesma decisão pode ser repetida e uma decisão conflitante retorna `409`. |

**Dados de demonstração.** Preparar duas contas de colaborador e uma de gestor, uma competência inicial de comunicação, um catálogo pequeno e um guia institucional fictício com vínculo claro a pelo menos um curso. Versionar dois conjuntos sintéticos de treino para mostrar o modelo inicial e uma nova versão. Usar registros sintéticos próprios para o teste de carga, com avaliações distintas para evitar medir a disputa por um único registro.

### 4. Implementação e ordem de revisão dos PRs

- [x] **Marco 0 · Fechar contratos e responsáveis.** A equipe definiu a divisão dos requisitos e Lucas Paifer como tech lead. As rotas do gateway, a propriedade dos dados, os contratos das APIs e os eventos RabbitMQ estão registrados neste README.
- [x] **Marco 1 · Subir a base Docker.** Aprendizagem reaproveita o Spring Boot atual. IA, Treinamento e ML têm builds próprios em `services/`. O Compose inicia gateway, microsserviços e infraestrutura e automatiza bancos isolados, migrações, dados de demonstração, chaves e download dos modelos. Java 26, Spring Boot 4.1.1 e Spring AI 2.0.3 compilaram e rodaram juntos. [Compatibilidade oficial do Spring AI](https://spring.io/blog/2026/06/12/spring-ai-2-0-0-GA-available-now/)
- [x] **Marco 2 · Login, avaliação e classificação.** Integrados o login por perfil, o formulário e o histórico, a classificação real por HTTP e o modelo inicial treinado com dados sintéticos. A migração preservou a amostra da AC2. Com o ML fora do ar, as avaliações continuaram salvas e o catálogo disponível.
- [x] **Marco 3 · Ciclo de treinamento.** Integrados API, painel, outbox, filas duráveis, confirmação de publicação e worker. O FastAPI adota a versão validada publicada pelo worker. A prova de falha cobre retomada do mesmo job e eventos repetidos. [Confirmações e ACKs no RabbitMQ](https://www.rabbitmq.com/docs/confirms)
- [x] **Marco 4 · RAG e orientação.** Integrados corpus e busca vetorial, consulta REST ao catálogo, recomendação com fonte, geração de rascunho autorizado, aprovação e progresso. O agente consulta as duas ferramentas de leitura previstas. A API valida IDs e pertinência das fontes. [RAG](https://docs.spring.io/spring-ai/reference/api/retrieval-augmented-generation.html), [pgvector](https://docs.spring.io/spring-ai/reference/api/vectordbs/pgvector.html) e [ferramentas do Spring AI](https://docs.spring.io/spring-ai/reference/api/tools.html)
- [x] **Marco 5 · Validar a integração local.** Regressão, suíte Python, lint/build, aceite por HTTP, Cypress e provas dos ASRs concluídos. A etapa opcional de CI foi incorporada ao Jenkinsfile. O build no servidor Jenkins e a revisão em clone da branch de entrega fazem parte do aceite do grupo.

| Ordem de integração | PRs e responsáveis | Ponto de aceite para seguir |
| --- | --- | --- |
| **1 · Base compartilhada** | `af/00-base` reúne contratos, infraestrutura e rotas do gateway. O tech lead coordena o PR e integra contribuições de quem mantém cada serviço. | Compose inicial roteia as APIs, cada serviço inicia com suas dependências e a regressão da AC2 passa. |
| **2 · Login e avaliação** | Rafael `AF-11`, Beatriz `AF-01` e Leonardo `AF-03`. Beatriz e Leonardo podem desenvolver em paralelo com fixtures. | Login funciona pelo gateway, avaliação é salva pelo titular e FastAPI responde com modelo de demonstração. |
| **3 · Fluxos por capacidade** | Beatriz `AF-02` e Leonardo `AF-04` fecham histórico e classificação. Lucas `AF-05` e `AF-06` e Rafael `AF-12` integram a trilha de treino. Matheus Arizono `AF-07` e `AF-08` e Matheus Marcolino `AF-09` e `AF-10` integram a trilha de IA. | As três trilhas têm PRs independentes. Treinamento e IA podem começar após a base com os contratos e fixtures, enquanto classificação e histórico são integrados. |
| **4 · Integração da entrega** | Tech lead confere a rastreabilidade dos 12 PRs integrados e os autores registram evidências dos seus requisitos. | Validar a revisão candidata em clone limpo, ensaiar o vídeo e gravar com a revisão já identificada no README. |

**Revisão pela equipe.** A implementação integrada está na branch local `af/implementacao`. Lucas Paifer coordena a revisão e a organização dos PRs de contribuição real antes da gravação. A branch padrão do repositório de partida é `master`. A entrega pede `main` como destino. Registrar a revisão aprovada para o vídeo.

**Cenário de integração para o ensaio.** Uma colaboradora fictícia registra uma avaliação de comunicação, consulta seu nível e compara com a avaliação anterior. A plataforma sugere um curso do catálogo com um trecho do guia institucional. Ela autoriza a leitura do seu histórico para receber um plano, revisa a proposta, confirma e registra uma ação concluída. Em outra sessão, o gestor solicita treino com o ML parado, acompanha o mesmo job até a conclusão e verifica a nova versão na classificação.

### 5. Git, README e aceite da entrega

- [ ] **Por requisito:** abrir branch `af/NN-nome-do-requisito` e PR com referência ao `AF-NN`, código desenvolvido pelo responsável, teste de aceite e atualização da arquitetura/evidência no README. Vincular cada ID aos seus commits, PR e roteiro de demonstração. Lucas Paifer revisa, verifica as provas e aprova o merge. Preparar a branch `main` como destino da entrega antes dos PRs e revisar o apontamento do Jenkins durante a transição da branch padrão.
- [ ] **README para correção:** trocar a arquitetura proposta pela implementada e incluir C4 de Contexto, Contêineres, Componentes dos módulos de IA/treinamento e visão de Código de um caso de uso que mostre portas e adapters. Registrar ADR, alternativas, três ASRs com resultados, fluxos REST/AMQP, perfil e credenciais fictícias da demo, URL do frontend e limitações observadas. Atualizar a tabela dos 12 requisitos com autor, PR e evidência. Inserir URL do vídeo e data real da apresentação.
- [ ] **Comando da entrega:** provar que o primeiro start em clone limpo funciona com `docker compose up --build`, exatamente como exigido. Automatizar criação de contas e dados de demonstração, migrações, preparação do Ollama e indexação do corpus. Usar valores padrão de laboratório, sem instalação manual de dependências ou chave externa. Documentar conexão para o primeiro download, recursos observados e o tempo até a UI indicar disponibilidade da IA. Demonstrar pelo navegador no endereço registrado no README.
- [ ] **Aceite de equipe:** conferir 12 incrementos demonstráveis, dois por pessoa, com código e contribuição à documentação. Preencher resultados reais dos ASRs, incluindo metas eventualmente abaixo do alvo. Conferir o repositório público ou acessível à professora e testar a URL do vídeo como espectador.

| Evidência de fechamento | Responsável pela coleta | O que anexar ao README |
| --- | --- | --- |
| Execução em clone limpo e deploy isolado de IA (`RNF04`) | Tech lead e Matheus Arizono | Revisão Git, log do Compose, estado dos serviços e requisições de cadastro e consulta durante o reinício de IA. |
| Classificação sob carga (`RNF01`) | Leonardo e Beatriz | Comando de carga, duração, 300 usuários simultâneos, p95, erros e percentual de consultas bem-sucedidas em até 2 s. |
| Treino com ML indisponível (`RNF02`) | Lucas e Rafael | Mesmo identificador do job desde o `202` com ML parado até o resultado após religar, incluindo versão do modelo e prova de reentrega. |
| Privacidade e autorização do agente (`RNF03`) | Rafael e Matheus Marcolino | Testes com duas contas, leitura autorizada, recusa de acesso cruzado, confirmação do titular e rejeição sem ativação do plano. |
| RAG e regressão da AC2 | Matheus Arizono e autores dos fluxos | Exemplo com citação real, caso sem evidência, resultado Cypress e relatórios de regressão. |

**Como repetir o aceite.** Inicie a AF pelo comando da seção inicial. Em outro terminal, com Python disponível, execute o script pelo gateway. A opção de falhas para e religa os serviços do projeto Compose indicado e é destinada a uma cópia de laboratório.

```sh
python scripts/af-aceite.py
python scripts/af-carga.py --usuarios 300 --segundos 45 --aquecimento 10
```

Para incluir a prova de indisponibilidade e retomada, passe `--falhas-no-projeto` com o nome real do projeto Docker descartável que atende à URL do teste. O script confirma a resposta `202`, acompanha o mesmo ID até a conclusão e para a IA separadamente para verificar o cadastro e a consulta.

O [aceite](scripts/af-aceite.py) percorre os 12 itens pelas APIs reais, incluindo consulta sem evidência, titularidade, autorização, rejeição e aprovação de plano. O [ensaio de carga](scripts/af-carga.py) usa uma conta autenticada e avaliações sintéticas distintas para os usuários virtuais. A variável opcional `AF_DEMO_PASSWORD` deve ter o mesmo valor no Compose e nos testes.

**Resultados verificados em 01/12/2026.** A execução usou Docker Desktop 27.1.1, Compose 2.29.1, 16 CPUs virtuais e 7,76 GiB no Docker.

| Verificação | Resultado |
| --- | --- |
| Comando exigido | `docker compose up --build` em projeto Docker com volumes novos. Bancos e chaves preparados, modelos baixados automaticamente, três guias indexados e frontend ativo na porta 5173. Após o build, passaram cerca de 74 s entre criar os contêineres e concluir o download dos modelos. |
| Regressão Java e PostgreSQL | 40 testes em Aprendizagem, incluindo dois novos da AF, mais um teste de integração no PostgreSQL. Os checks do JaCoCo passaram nas 31 classes legadas. |
| Testes por serviço | Três testes da IA, dois de Treinamento e dois de ML passaram. Lint e build do frontend passaram. |
| Migração de Aprendizagem | Banco de teste com aluno, curso e conclusão já gravados recebeu a migração da AF. O Flyway marcou baseline e versão 1. A consulta manteve o aluno, a conclusão aprovada e seus três cursos adicionais. |
| RNF01 · Carga de classificação | 300 usuários virtuais, 10 s de aquecimento e 45 s medidos. **9.131 consultas reais**, zero falhas, p95 de **1.152,13 ms** e **100%** de sucesso em até 2 s. [Dados do ensaio](docs/evidencias/af-carga-2026-12-01.json) |
| RNF02 · Indisponibilidade e retomada | O job `f4597812-cadb-4399-b952-7133af621755` recebeu `202` e ficou pendente com FastAPI, worker e RabbitMQ parados. Após retomada, concluiu com acurácia de 85,42% no teste sintético e o FastAPI passou a usar a versão produzida. A repetição dos eventos pelo RabbitMQ manteve o estado terminal. |
| RNF03 · Privacidade e consentimento | Sem token, a API respondeu `401`. Um colaborador recebeu `403` ao solicitar treinamento. Uma segunda conta recebeu `404` ao tentar consultar avaliação, classificar ou confirmar plano alheio. A IA exigiu consentimento, e o titular aprovou, concluiu uma ação e rejeitou outro rascunho. |
| RNF04 · Isolamento da IA | Com o serviço de IA parado, sua rota retornou `503` e Aprendizagem continuou cadastrando e listando cursos. Após o reinício independente, as mesmas três fontes ficaram disponíveis. |
| Aceite integrado por HTTP | Os 12 itens passaram com PostgreSQL, RabbitMQ, FastAPI, Spring AI e Ollama reais. O RAG retornou o curso com o trecho do guia e respondeu sem evidência à pergunta fora do corpus. |
| Cypress no Chrome headless | **4/4 aprovados** pelo gateway. Avaliação e classificação, recomendação com fonte, consentimento e conclusão de ação de orientação, solicitação e conclusão de treino. |

O job Jenkins existente oferece o parâmetro `VALIDAR_AF`. A etapa usa um projeto Docker descartável sem publicar portas de host, executa o aceite e Cypress, e arquiva os logs, XML e vídeos. Os resultados acima foram coletados executando o Docker diretamente. A execução do novo estágio no servidor Jenkins fica para a revisão da equipe. A cobertura JaCoCo de 100% é o gate das classes legadas analisadas. Os testes unitários da AF de Aprendizagem geram um relatório separado em `target/site/jacoco-af/index.html`. [Jenkinsfile](Jenkinsfile) e [cenários Cypress da AF](frontend/cypress/af/fluxos.cy.js)

Os logs, XML e vídeo da validação local estão em `artifacts/af-validacao-2026-12-01/` no ambiente de desenvolvimento. O arquivo de carga está versionável no repositório. A execução usou o estado local da branch `af/implementacao` sobre a base `582b8e2`.

**Limites para o vídeo.** O classificador usa dados sintéticos e cobre a competência de comunicação. A acurácia medida se aplica ao conjunto de teste sintético. O RAG usa três guias fictícios com temas de elegibilidade e recuperação vetorial. O agente tem duas ferramentas de leitura e gera até três ações que o titular pode confirmar na tela. O cenário de orientação levou cerca de 60 s no Cypress com geração local em CPU. Deixe o modelo aquecido e tenha um rascunho aberto para o ensaio. A demo usa um worker e uma instância PostgreSQL compartilhada pelos três bancos lógicos. Os números do ensaio representam o ambiente e a janela medidos.

### 6. Roteiro obrigatório do vídeo — 20 minutos

| Tempo | Ordem e conteúdo |
| --- | --- |
| 00:00–01:30 | **a)** Seis integrantes dizem nome completo e RA. Apresentar o projeto **AF grupo 5 prática ATDD** e informar a data. |
| 01:30–03:00 | **b)** Explicar problema, RFs da AF e os 12 incrementos sobre AC1/AC2. |
| 03:00–05:30 | **c)** Abrir o README do GitHub e mostrar os diagramas C4 de como o sistema foi entregue. |
| 05:30–14:30 | **d)** Cerca de 90 s por integrante para mostrar seus dois requisitos, seu trecho de documentação e código/PR. Usar a demo compartilhada para percorrer avaliação, classificação, RAG, orientação e treinamento. |
| 14:30–16:00 | **e)** Explicar responsabilidades dos serviços, separação de deploy e gateway Nginx. |
| 16:00–17:00 | **f)** Mostrar a arquitetura hexagonal com um caso de uso, sua porta, o adapter real e o teste. |
| 17:00–18:30 | **g)** Justificar REST e RabbitMQ, mostrando a evidência de aceite e retomada do treinamento com ML parado. |
| 18:30–19:30 | **h)** Apresentar limitações reais, como tamanho dos dados sintéticos, recursos do modelo local e resultados do ensaio de carga. |
| 19:30–20:00 | **i)** Considerações finais e indicação da revisão do GitHub usada na demo. |

- [ ] Antes de gravar, iniciar a AF, entrar com as duas funções e confirmar que os três guias estão disponíveis. Preparar uma avaliação de Comunicação e uma segunda aba autenticada como gestor. Usar janelas separadas para facilitar a troca de perfis.
- [ ] Preparar os dados da demo. A avaliação com notas 8, 9 e 8 retornou nível avançado no modelo inicial. Usar a pergunta sobre mensagens claras para mostrar a citação e a pergunta “Como adubar um cacto cultivado em vaso?” para mostrar a resposta sem evidência. Deixar o relatório do teste de falha pronto para exibir no item **g**.
- [ ] No bloco **d**, usar as janelas de 90 segundos nesta ordem: 05:30 Beatriz, 07:00 Leonardo, 08:30 Lucas, 10:00 Matheus Arizono, 11:30 Matheus Marcolino e 13:00 Rafael. Cada pessoa mostra a tela, a responsabilidade no C4 e o código de seus dois itens.
- [ ] Gravar com **todos com a câmera aberta durante toda a apresentação**, conforme o enunciado. Publicar o vídeo como **não listado no YouTube** e entregar o link do vídeo e o link do GitHub com fontes, commits e PRs.

## Evolução arquitetural B1

**Entrega B1: Desafios 1 e 2 concluídos no recorte descrito abaixo.** Este README reúne os requisitos, as decisões, os diagramas e os resultados para avaliação. Os Desafios 3–6 ficam fora desta entrega. A esteira Jenkins e a observabilidade existentes são reutilizadas, preservando as configurações anteriores ao fechamento.

A cadeia adotada é **RF → RNF → ASR + RPC → alternativas/trade-offs → ADR → C4 → evidência**. RF descreve comportamento; RNF descreve qualidade; ASR é o RNF que influencia a arquitetura; RPC registra restrições e premissas. Cada desafio seleciona no máximo três ASRs. O [registro arquitetural cumulativo](docs/arquitetura/README.md) preserva o histórico e o detalhamento complementar.

### Desafio 1 — de camadas para monólito modular

O legado da AC1 organizava o Core em camadas técnicas (`api`, `service`, `domain`, `entity` e `repository`). A evolução criou um primeiro módulo de negócio, `gamificacao`, encapsulando aprovação e recompensa. `ConclusaoService` consome o contrato público `AvaliarConclusao`, que recebe `DadosConclusao` e retorna `ResultadoConclusao`; a implementação fica em `internal/dominio/PoliticaConclusao`.

| Elemento | Aplicação no Desafio 1 |
| --- | --- |
| RFs | RF02 Gamificação: preservar aprovação com conclusão e nota ≥ 7, recompensa de três cursos e histórico. RF01 Ranking orienta uma fronteira futura, concretizada no Desafio 2. Cadastros e contratos da AC1 permanecem válidos. |
| RNFs analisados | Manutenibilidade, escalabilidade, complexidade operacional, desempenho e testabilidade. |
| ASR-01 — Manutenibilidade | Contratos por capacidade limitam alterações e impedem acesso externo aos detalhes internos. |
| ASR-02 — Escalabilidade | Preparar fronteiras para eventual extração do Ranking; extração depende de medições de carga. |
| ASR-03 — Complexidade operacional | Manter um único deploy do Core, compatível com a equipe de seis desenvolvedores. |
| RPCs | Reutilizar AC1, Java/Spring Boot, banco relacional e regras existentes; evolução incremental com a equipe atual. |

| Alternativa macro | Benefício | Custo ou limitação |
| --- | --- | --- |
| Monólito em camadas | Operação simples e continuidade imediata | Fronteiras de negócio pouco explícitas e acesso livre entre camadas. |
| **Monólito modular — escolhido** | Contratos internos e evolução por capacidade com transações locais | Requer proteger fronteiras; recursos, banco e deploy continuam compartilhados. |
| Serviços seletivos | Escala e deploy independentes | Rede, falhas parciais e maior custo operacional, sem necessidade demonstrada nesta etapa. |

**ADR-001 — Evoluir o Core para monólito modular.** Diante do legado funcional, dos três ASRs e das RPCs, a decisão foi introduzir contratos de negócio no mesmo processo. O primeiro recorte preserva a transação existente de tentativa e saldo, sem mover toda a persistência. A consequência é maior controle de dependências com operação conjunta; a modularização integral de Alunos e Cursos é evolução posterior ao mini-lab.

**Evidência antes/depois:** antes, `ConclusaoService` conhecia os objetos usados no cálculo; depois, chama `gamificacao.api.AvaliarConclusao → PoliticaConclusao`. Três regras ArchUnit impedem acesso externo a `internal`, dependências técnicas no módulo e exposição de tipos internos pelos records públicos. Os oito cenários de domínio foram preservados pela API do módulo. A [comparação de dependências](docs/arquitetura/evidencias/desafio-1/dependencias.md) registra também a rejeição experimental de violações; a [validação de 28/10](docs/arquitetura/evidencias/desafio-1/validacao.md) aprovou 25 testes normais, um IT PostgreSQL e dez cenários Cypress.

**C4 — visão de containers da aplicação:**

```mermaid
flowchart LR
    aluno["Pessoa usuária"]
    subgraph sistema["Plataforma de Educação Continuada Gamificada"]
        web["Frontend Vue / Nginx<br/>Interface de alunos, cursos e Ranking"]
        core["Core Java / Spring Boot<br/>API REST; Gamificação e Ranking no mesmo processo"]
        db[("PostgreSQL<br/>Alunos, cursos e conclusões")]
        web -->|"HTTP / JSON"| core
        core -->|"JPA / JDBC"| db
    end
    aluno -->|"Navegador"| web
```

O diagrama mostra a aplicação em Docker/HOMOL; o perfil local utiliza H2. Jenkins, Prometheus e Grafana apoiam entrega e operação, conforme a seção de pipeline deste README.

### Desafio 2 — proteger a regra e inverter a dependência de leitura

**Problema:** a primeira versão funcional do Ranking fazia `ConsultarRanking` acessar diretamente `ConclusaoRepository`. Mesmo com classificação Java pura, a obtenção dos dados permanecia vinculada ao contrato de persistência. A hipótese do mini-lab é substituir essa fonte por mock/fake sem alterar a regra, o caso de uso ou o endpoint.

#### RFs e comportamento entregue

| RF | Implementação e critério de aceitação |
| --- | --- |
| RF01 — Ranking | `GET /api/ranking` retorna `posicao`, `alunoId`, `nome` e `aprovacoes`. Ordena por aprovações decrescentes; desempata por `alunoId` crescente; posições sequenciais. Retorna HTTP 200 com `[]` quando não há elegíveis. |
| RF02 — Gamificação | Preserva conclusão obrigatória, nota mínima 7, recompensa de três cursos e histórico. Ranking lê o campo `aprovado` já persistido; não recalcula aprovação nem usa o saldo de cursos como pontuação. |

**Pontuação = quantidade de conclusões aprovadas.** Reprovações e cursos incompletos não pontuam; alunos sem aprovação não aparecem; aprovações repetidas contam, inclusive no mesmo curso. A consulta reutiliza o schema atual, sem tabela adicional. O [contrato HTTP](docs/API_CONTRACT.md#ranking--get-apiranking) detalha a resposta.

O painel Vue permite consultar e atualizar o Ranking, trata carregamento, erro e lista vazia e atualiza a classificação após uma conclusão. Os dois cenários Cypress verificam recuperação de erro e atualização usando o fluxo real de aprovação.

#### RNFs, três ASRs e RPCs

| RNF selecionado como ASR | Efeito na arquitetura | Evidência verificável |
| --- | --- | --- |
| ASR-04 — Manutenibilidade | Concentrar persistência no adapter e proteger a fronteira por contrato | Caso de uso sem imports JPA/repository/entity, verificado por ArchUnit. |
| ASR-05 — Testabilidade | Instanciar o caso de uso sem banco e sem iniciar Spring | Testes com Mockito e Fake executam `new ConsultarRanking(porta)`. |
| ASR-06 — Modificabilidade | Trocar a fonte mantendo classificação e contrato HTTP | Mesma porta atendida por JPA em produção e por mock/fake nos testes. |

Facilidade de evolução também foi analisada e é atendida pelos três direcionadores; não constitui um quarto ASR.

| RPC | Consequência |
| --- | --- |
| Core continua Java/Spring Boot | Manter aplicação e integração existentes. |
| Reaproveitar as regras atuais | Preservar classificação, aprovação, recompensa e contratos HTTP. |
| Não reescrever o produto inteiro apenas para aplicar um padrão | Inverter somente a dependência de leitura do Ranking. |
| Continuidade JPA/relacional, adotada pelo projeto | Reutilizar repository, consulta e schema; PostgreSQL no ambiente completo e H2 nos testes aplicáveis. |

#### Alternativas e decisão do Tech Lead

| Alternativa | Benefícios | Custos e riscos |
| --- | --- | --- |
| A — Caso de uso acessa repository JPA | Menos tipos e fluxo direto | Aplicação conhece persistência; trocar a fonte exige alterar o caso de uso. |
| **B — Ports & Adapters seletivo — escolhida** | Contrato de leitura explícito e testes isolados; regra preservada | Uma interface, um adapter e disciplina de fronteiras adicionais. |
| C — Reestruturar todo o Core em Hexagonal/Clean/Onion | Isolamento mais abrangente | Refatoração e risco de regressão desproporcionais ao problema atual. |

A dependência a inverter é **a leitura persistida usada por `ConsultarRanking`**. DDD pode orientar linguagem e fronteiras de negócio; Hexagonal, Clean e Onion podem organizar dependências e proteger o domínio. Esses princípios podem ser combinados. Neste recorte, a porta resolve o problema identificado; novos agregados ou uma reorganização ampla não trazem benefício demonstrado.

**ADR-002 — Inverter a leitura do Ranking com Ports & Adapters.**

| Campo | Registro da decisão |
| --- | --- |
| Contexto | Consulta de Ranking vinculada diretamente ao repository; regra de classificação já isolada. |
| Direcionadores | RF01/RF02, ASR-04 a ASR-06 e as quatro RPCs acima. |
| Alternativas | Acesso direto, inversão seletiva e reestruturação ampla. |
| Decisão | `ConsultarRanking` recebe `LeituraRankingPort`; `JpaRankingAdapter` implementa o contrato e concentra a leitura transacional. |
| Consequências | Substituição da fonte demonstrável e testes sem banco, com custo de interface/adapter. Regra e DTOs permanecem sem JPA. |
| Limites | `@Service` permanece no caso de uso; `@Transactional(readOnly = true)` fica no adapter. Core e banco continuam compartilhados. A adoção é seletiva, sem conversão integral do sistema para Hexagonal. |
| Estado e revisão | Adotada em 02/11 e revalidada em 03/11/2026. Reavaliar quando surgirem novas fontes ou dependências técnicas que justifiquem ampliar as fronteiras. |

#### C4 — componentes do Core no recorte Ranking

```mermaid
flowchart LR
    web["Frontend Vue<br/>Consumidor HTTP"]
    subgraph core["Core Java / Spring Boot — container único"]
        controller["RankingController<br/>Adapter HTTP: GET /api/ranking"]
        caso["ConsultarRanking<br/>Caso de uso"]
        regra["Classificacao<br/>Regra Java pura"]
        porta["LeituraRankingPort<br/>buscarAprovacoes()"]
        adapter["JpaRankingAdapter<br/>Leitura transacional"]
        repo["ConclusaoRepository<br/>Agregação de aprovações"]
        controller -->|"consulta"| caso
        caso -->|"classifica valores"| regra
        caso -->|"depende / chama"| porta
        adapter -.->|"implementa"| porta
        adapter -->|"consulta JPA"| repo
    end
    db[("Banco relacional<br/>PostgreSQL / H2")]
    web -->|"HTTP / JSON"| controller
    repo -->|"JDBC"| db
```

Setas contínuas indicam uso; a tracejada indica implementação. Spring injeta o adapter real. **A porta não depende do adapter.** `ResumoAprovacoes` e `PosicaoRanking` transportam valores imutáveis, sem entidades JPA. Gamificação continua outro módulo no mesmo Core.

#### Mini-lab: antes/depois, Mock Objects e adapter real

```text
Antes:  ConsultarRanking → ConclusaoRepository → JPA
Depois: ConsultarRanking → LeituraRankingPort ← JpaRankingAdapter → repository
                        ↘ Classificacao (regra preservada)
```

O estado anterior foi um diff local funcional sobre `317b143`, preservado na [comparação de dependências](docs/arquitetura/evidencias/desafio-2/dependencias.md); não foi um commit independente. A implementação do Desafio 2 foi publicada em `688823f` e incorporada à `master` pelo merge `c269fa8`.

| Experimento/teste | O que comprova |
| --- | --- |
| [ConsultarRankingTest](src/test/java/org/example/grupo_5_praticaatdd/ranking/ConsultarRankingTest.java) — 2 testes | Mockito cria `@Mock LeituraRankingPort`; `when` controla os dados; `verify` e `verifyNoMoreInteractions` conferem a leitura. Mesmo caso de uso, sem Spring/banco. |
| [ConsultarRankingFakeTest](src/test/java/org/example/grupo_5_praticaatdd/ranking/ConsultarRankingFakeTest.java) — 1 teste | Implementação em memória da mesma porta, substituindo o adapter real. |
| [ClassificacaoTest](src/test/java/org/example/grupo_5_praticaatdd/ranking/ClassificacaoTest.java) — 2 testes | Regra pura preservada: vazio/zero, ordenação, desempate e imutabilidade. |
| [RankingApiTest](src/test/java/org/example/grupo_5_praticaatdd/api/RankingApiTest.java) — 5 testes | HTTP → caso de uso → adapter JPA real → H2, com conclusões criadas pelo fluxo da aplicação. |
| [PostgresPersistenceIT](src/test/java/org/example/grupo_5_praticaatdd/api/PostgresPersistenceIT.java) — 1 teste | Confirma PostgreSQL por metadados JDBC; verifica histórico, saldo e Ranking após reprovação e aprovação. O fechamento acrescentou a consulta real de Ranking a esse teste. |
| [RankingArchitectureTest](src/test/java/org/example/grupo_5_praticaatdd/arquitetura/RankingArchitectureTest.java) — 3 testes | Protege classificação/porta, caso de uso sem persistência/HTTP e núcleo sem dependência do adapter. As três regras de Gamificação também continuam aprovadas. |

Mockito é o Mock Object que controla respostas e verifica interações. O Fake implementa o contrato em memória. MockMvc exercita HTTP e não substitui essa prova de Mockito. Mock/fake não validam JPQL ou banco; testes com adapter JPA real complementam a demonstração.

### Fechamento e evidências — 03/11/2026

Nova execução em projetos Docker descartáveis, com PostgreSQL e volumes próprios, a partir de `master` em `c269fa8` mais a ampliação do teste PostgreSQL descrita acima. A aplicação e as configurações da esteira/observabilidade foram preservadas. A cadeia de rastreabilidade dos dois desafios está completa neste README.

| Verificação | Resultado observado |
| --- | --- |
| Maven/Java 26 em Docker | **38 testes normais + 1 IT PostgreSQL**, zero falhas, erros ou testes ignorados; `BUILD SUCCESS`. |
| JaCoCo | **100%** das 798 instruções, 13 branches e 169 linhas nas 31 classes analisadas. A exclusão existente de `Grupo5PraticaAtddApplication` (inicialização) permanece declarada no POM. |
| Frontend | Oxlint/ESLint sem erros; build Vite aprovado. |
| HOMOL isolada | API, frontend, PostgreSQL, Prometheus e Grafana saudáveis. |
| Smoke | **5/5**: saúde API/banco, frontend/proxy, métricas, coleta Prometheus e provisionamento Grafana. |
| Cypress em HOMOL/PostgreSQL | **12/12**: dez cenários de Gamificação e dois de Ranking; sem falhas ou repetição observada nesta execução. |
| Evidência preservada | [Resumo verificável em JSON](docs/arquitetura/evidencias/desafio-2/fechamento-2026-11-03.json), com totais por suíte e hashes dos relatórios; XML, logs e vídeos completos em `artifacts/fechamento-desafio-2-20261103/` local, ignorado pelo Git. |

**Resultado:** o mini-lab do Desafio 2 está concluído: regra isolada, fonte substituída por Mockito/Fake, integração JPA/H2/PostgreSQL e fronteiras verificadas, com regressão aprovada. Não há ensaio de carga que comprove capacidade para 100.000 usuários; isso não integra o recorte validado.

Nesta revalidação, os comandos Compose foram executados diretamente; **não houve nova execução do job Jenkins**. O [relatório histórico de 02/11](docs/arquitetura/evidencias/desafio-2/validacao.md) registra Jenkins Build #2 `SUCCESS` em snapshot temporário `2f1b0cd`, incluindo a repetição Cypress daquele momento. A implementação foi publicada depois; o snapshot não deve ser tratado como build da revisão atual da `master`.

Para reproduzir a verificação backend sem depender do Java instalado no host:

```sh
docker compose -p grupo5-b1-ci -f docker-compose.ci.yml build backend frontend
docker compose -p grupo5-b1-ci -f docker-compose.ci.yml run --rm backend
docker compose -p grupo5-b1-ci -f docker-compose.ci.yml run --rm --no-deps frontend
docker compose -p grupo5-b1-ci -f docker-compose.ci.yml down --volumes
```

O backend executa `./mvnw -B -ntp -Ppostgres-it clean verify`. A reprodução E2E utiliza os comandos de HOMOL e Cypress na seção de pipeline abaixo. O ambiente descartável desta revalidação foi encerrado após a coleta dos relatórios.

## Executar e explorar a API

Com Java 26 configurado em `JAVA_HOME`, execute `./mvnw spring-boot:run` (Windows: `.\mvnw.cmd spring-boot:run`). A aplicação inicia na porta 8080 com banco H2 em memória.

- Swagger UI: <http://localhost:8080/swagger-ui.html>
- Especificação OpenAPI em JSON: <http://localhost:8080/v3/api-docs>

[Capturas da API e dos schemas no Swagger](docs/Swagger.md).

No Swagger, cadastre um curso e um aluno, depois envie uma conclusão com os IDs retornados. A consulta do aluno mostra o total de cursos adicionais e o histórico. Para executar os testes, use `./mvnw verify` (Windows: `.\mvnw.cmd verify`).

Para abrir o console H2 e usar um nome de banco fixo, após o build execute na raiz do projeto:

```powershell
java -jar target/Grupo_5_PraticaATDD-0.0.1-SNAPSHOT.jar --spring.profiles.active=h2 --server.port=8082
```

Acesse <http://localhost:8082/h2-console/>, informe URL JDBC `jdbc:h2:mem:gamificacao`, usuário `sa` e deixe a senha vazia. O valor de `--server.port` deve conter apenas o número `8082`, sem `]` ao final. Os dados desse perfil são mantidos apenas enquanto a aplicação estiver em execução. [Evidência da execução com H2](docs/H2.md).

## Ambiente da AC2 no Docker

Com o Docker Desktop aberto, na raiz do projeto:

```sh
docker compose -f docker-compose.ac2.yml up --build -d
docker compose -f docker-compose.ac2.yml ps
```

O frontend fica em <http://localhost:5173/> e encaminha `/api` para o backend pela rede Docker. O Swagger da API fica em <http://localhost:8080/swagger-ui.html>. O PostgreSQL fica disponível em `127.0.0.1:55434`, banco e usuário `gamificacao`, senha de desenvolvimento `gamificacao_dev`. O pgAdmin fica em <http://localhost:5050/> (login de desenvolvimento `admin@grupo5.dev` / `admin_dev`). No pgAdmin, registre um servidor com host `db`, porta `5432`, banco e usuário `gamificacao`, senha `gamificacao_dev`. O Compose ativa o perfil `postgres` na API e guarda os dados do banco e do pgAdmin em volumes Docker. O frontend já é compilado durante o build da imagem, sem precisar executar o Vite no Windows. Para consultar as tabelas diretamente:

```sh
docker compose -f docker-compose.ac2.yml exec db psql -U gamificacao -d gamificacao
```

Use `docker compose -f docker-compose.ac2.yml down` para parar os serviços e guardar os volumes. As portas deste ambiente podem ser alteradas com `FRONTEND_PORT`, `API_PORT`, `POSTGRES_PORT` e `PGADMIN_PORT`. Defina as credenciais antes de criar os volumes. O perfil da AC2 usa `ddl-auto=update`. A AF tem migrações próprias em bancos separados. Rode um ambiente por vez na porta padrão 5173.

Para desenvolver o frontend fora do Docker, execute `npm ci` e `npm run dev` dentro de `frontend/`. O Vite encaminha as chamadas `/api` para o backend na porta 8080.

[Evidência da execução com PostgreSQL e capturas do pgAdmin](docs/Docker-PostgreSQL.md).

## Pipeline Jenkins, HOMOL e observabilidade

O [Jenkinsfile](Jenkinsfile) versiona o fluxo de checkout, verificação do Docker, testes JUnit com PostgreSQL real, cobertura JaCoCo, lint/build Vue, build das imagens, deploy em homologação, smoke checks e testes Cypress. Falhas interrompem a aprovação do pipeline. Relatórios JUnit, cobertura, vídeos, screenshots e logs são publicados no build.

O ambiente de homologação tem banco e volumes próprios, Prometheus e Grafana com datasource e dashboard provisionados. O ambiente de desenvolvimento continua em `compose.yaml`.

```sh
# Jenkins com Docker interno e plugins necessários
docker compose -f docker-compose.jenkins.yml up --build -d

# Alternativa: executar HOMOL diretamente, sem Jenkins
docker compose -f docker-compose.homol.yml up --build -d --wait db api frontend pgadmin prometheus grafana
docker compose -f docker-compose.homol.yml --profile checks run --build --rm smoke
docker compose -f docker-compose.homol.yml --profile e2e run --build --rm cypress
```

Jenkins: <http://localhost:8080/>. HOMOL: frontend <http://localhost:5174/>, API <http://localhost:8082/>, pgAdmin <http://localhost:5051/>, Prometheus <http://localhost:9091/> e Grafana <http://localhost:3001/>. Se você já usa um Jenkins instalado, configure nele o job conforme a documentação. Use o Jenkins em Docker ou a HOMOL manual por vez, pois compartilham as portas externas de HOMOL.

Consulte [DevOps e pipeline Jenkins](docs/DevOps-Jenkins.md) para desbloquear o Jenkins, criar o job a partir do Git, configurar credenciais e portas, executar CI localmente e coletar os relatórios. A implementação foi inspirada no [projeto Jogo Enigma V5.1](https://github.com/Lpaifer/jogo-enigma-api-v1-A2-portavel-v5.1), adaptada para Spring Boot/Java 26 e Vue deste repositório.

## Evidência histórica de testes

Os resultados históricos da esteira estão em [Validação DevOps — 12/10/2026](docs/DevOps-validacao.md) e no [gate do Desafio 2 — 02/11/2026](docs/arquitetura/evidencias/desafio-2/validacao.md). O resultado atual desta entrega está na seção **Fechamento e evidências — 03/11/2026** deste README. Os números abaixo preservam a evidência anterior.

Em 14/09/2026, `./mvnw clean verify` passou com **20 testes**. O JaCoCo registrou **100% das instruções (729/729)**, **100% dos branches (11/11)** e **100% das linhas (168/168)** nas 25 classes analisadas. A classe `Grupo5PraticaAtddApplication` é excluída do relatório porque contém apenas o método `main` de inicialização, sem regra de negócio; a inicialização da aplicação é verificada nos testes de contexto e na execução Docker. A fase `verify` falha se surgir qualquer instrução, branch ou linha sem cobertura nas classes analisadas. O relatório detalhado é gerado localmente em `target/site/jacoco/index.html`. As porcentagens nos documentos individuais retratam etapas anteriores do ciclo RED/GREEN/BLUE. [Capturas do JUnit e Maven](docs/Testes.md) e [evidência da cobertura atual](docs/Cobertura-atual.md).

## Integrantes

- Beatriz Canaveze Fontolan Soares - 235099
- Leonardo Godinho da Silva - 236764
- Lucas Paifer - 236576
- Matheus Arizono - 235912
- Matheus Marcolino - 161109
- Rafael Amorim - 223380

## Documentação individual

- [Beatriz Canaveze Fontolan Soares](docs/Beatriz.md)
- [Leonardo Godinho da Silva](docs/Leonardo.md)
- [Lucas Paifer](docs/Lucas%20Paifer.md)
- [Matheus Arizono](docs/MatheusYwamoto.md)
- [Matheus Marcolino](docs/MatheusMarcolino.md)
- [Rafael Amorim](docs/Rafael.md)

## Cenários BDD identificados

**US escolhida pelo grupo — Aluno Básico:** Como aluno assinante do plano básico, quero ter acesso liberado a mais 3 cursos ao concluir um curso com média igual ou superior a 7,0, para continuar avançando nos estudos e aproveitar melhor minha assinatura.

As [propostas de histórias de usuário e a rastreabilidade US → BDD → teste](docs/US-e-rastreabilidade.md) estão reunidas em uma página própria. As propostas foram derivadas dos BDD já existentes e precisam da validação de autoria pelos integrantes. A autoria da US escolhida ainda precisa ser informada.

| Integrante | Cenário documentado |
| --- | --- |
| Beatriz Canaveze Fontolan Soares | [Não liberar cursos antes da conclusão](docs/Beatriz.md) |
| Leonardo Godinho da Silva | [Acumular cursos após segunda aprovação](docs/Leonardo.md) |
| Lucas Paifer | [Liberar três cursos com média exatamente 7,0](docs/Lucas%20Paifer.md) |
| Matheus Arizono | [Liberar cursos após refazer um curso reprovado](docs/MatheusYwamoto.md) |
| Matheus Marcolino | [Não liberar cursos com média abaixo de 7,0](docs/MatheusMarcolino.md) |
| Rafael Amorim | [Liberar três cursos com média 9,0](docs/Rafael.md) |
