# AF grupo 5 prática ATDD

**DevOps e QA · Avaliação Final · Grupo 5**

Plataforma de educação corporativa que avalia competências, recomenda cursos com base em documentos institucionais e permite que o colaborador aprove e acompanhe um plano de orientação. O gestor também pode solicitar e acompanhar o treinamento do modelo de classificação.

| Material de entrega | Referência |
| --- | --- |
| Estudo de caso | [AF_Facens_v3.pdf no Canvas](https://facens.instructure.com/courses/18468/files/6168422?wrap=1) |
| Código da AF | [Branch af/implementacao](https://github.com/Lpaifer/Grupo_5_PraticaATDD/tree/af/implementacao) · [commit de integração 32a2f3e](https://github.com/Lpaifer/Grupo_5_PraticaATDD/commit/32a2f3e00ce0a013376adcd1ed39148685e75e86) |
| Vídeo da equipe | Gravação prevista para **01/12/2026 às 20h30**, no horário de Brasília. O link será inserido após a publicação como **não listado** no YouTube. |

[Execução](#executar-a-af) · [Equipe e requisitos](#equipe-e-requisitos) · [Organização do código](#a-organização-arquitetural-no-código) · [C4](#b-arquitetura-c4) · [Comunicação](#c-comunicação-arquitetural) · [ASRs](#d-requisitos-arquiteturalmente-significativos) · [ADR](#e-adr-af-001) · [Evidências](#evidências-da-validação)

## Executar a AF

Na raiz do repositório, com o Docker Desktop aberto, execute:

```sh
docker compose up --build
```

Abra [localhost:5173](http://localhost:5173). A senha padrão das três contas de demonstração é `AfGrupo5Demo!`.

| Conta fictícia | Perfil | O que demonstrar |
| --- | --- | --- |
| `ana` | Colaboradora | Registrar avaliações, classificar, consultar recomendações e aprovar um plano. |
| `bruno` | Colaborador | Conferir o próprio histórico e o isolamento de dados entre contas. |
| `gestor` | Gestor | Administrar cadastros, consultar o Ranking e acompanhar treinamento de ML. |

O Compose cria os bancos, aplica as migrações, gera as chaves locais e prepara as contas e os modelos. O primeiro build precisa de internet. Os modelos `qwen3:1.7b` e `nomic-embed-text` ocupam cerca de 1,7 GB além das imagens e caches. Aguarde os três guias aparecerem em **Recomendações** antes da demonstração de IA. [Configuração Docker](compose.yaml)

## Equipe e requisitos

**Tech lead da AF — Lucas Paifer (RA 236576).** Coordena a revisão técnica e a aprovação da integração na branch de entrega.

O cadastro de colaboradores e cursos reaproveita a AC1. As conclusões, recompensas e o Ranking da AC2 permanecem no serviço de Aprendizagem. Os IDs `AF-01` a `AF-12` identificam as novas entregas do grupo. A coluna **Integrante** indica a divisão da apresentação e da revisão. A autoria técnica será comprovada pelos commits e PRs correspondentes.

| RF do PDF | Atendimento no projeto |
| --- | --- |
| RF01 · Cadastrar e consultar colaboradores e cursos | Cadastros reaproveitados da AC1, com controle de acesso na AF. |
| RF02 · Classificar competências com ML | Avaliação de Comunicação, classificação por FastAPI e histórico individual. |
| RF03 · Recomendar cursos com RAG | Documentos institucionais de demonstração indexados, recomendações ligadas ao catálogo e citação de fontes. |
| RF04 · Orientar e acompanhar com autorização | Agente consulta ferramentas autorizadas e propõe um rascunho que o titular pode aprovar, rejeitar e acompanhar. |
| RF05 · Acompanhar solicitações de treinamento | Gestor registra pedidos e acompanha o estado, a versão do modelo e o resultado do treinamento. |

| Integrante | Requisito | Vínculo com o PDF | Entrega demonstrável e código |
| --- | --- | --- | --- |
| Beatriz Canaveze Fontolan Soares · 235099 | **AF-01 · Registrar avaliação** | Entrada de RF02 | O colaborador salva as notas de teoria, prática e aplicação. Nota inválida é rejeitada. [Caso de uso](src/main/java/org/example/grupo_5_praticaatdd/af/Competencias.java) |
| Beatriz Canaveze Fontolan Soares · 235099 | **AF-02 · Acompanhar evolução** | RF02 | O histórico individual mostra notas, datas, níveis e versões calculadas. [Tela](frontend/src/components/af/AfAvaliacoes.vue) |
| Leonardo Godinho da Silva · 236764 | **AF-03 · Probabilidade estimada do nível previsto** | RF02 | O endpoint interno recebe as três notas e devolve nível, versão e probabilidade da classe prevista pelo modelo ativo. [API Python](services/ml/af_ml/api.py) |
| Leonardo Godinho da Silva · 236764 | **AF-04 · Histórico de reclassificações** | RF02, RNF01 | Aprendizagem grava a previsão atual e o histórico em uma transação. [Relatório e demonstração](docs/Leonardo_AF.md). Uma indisponibilidade mantém a avaliação para nova tentativa. [Adapter REST](src/main/java/org/example/grupo_5_praticaatdd/af/PrevisaoFastApi.java) |
| Lucas Paifer · 236576 | **AF-05 · Solicitar treinamento** | RF05, RNF02 | O gestor pode iniciar uma nova tentativa a partir de um treino com falha. A API registra o novo job e a outbox na mesma transação, preserva o original e vincula as duas solicitações. [Persistência](services/treinamento/src/main/java/br/af/treinamento/JobsJdbc.java) |
| Lucas Paifer · 236576 | **AF-06 · Acompanhar treinamento** | RF05 | O gestor filtra suas solicitações por estado. O painel mantém o filtro durante as atualizações e exibe a versão concluída ou o código de falha. [Painel](frontend/src/components/af/AfTreinos.vue) |
| Matheus Arizono · 235912 | **AF-07 · Disponibilizar fontes** | RF03 | A IA indexa três guias fictícios e lista título e versão. Reiniciar a IA preserva as fontes disponíveis. [Corpus](services/ia/src/main/resources/db/migration/V1__corpus_e_orientacao.sql) |
| Matheus Arizono · 235912 | **AF-08 · Recomendar com RAG** | RF03 | A resposta indica curso do catálogo com trecho da fonte. Uma pergunta fora do corpus recebe `SEM_EVIDENCIA`. [Busca vetorial](services/ia/src/main/java/br/af/ia/CorpusPgvector.java) |
| Matheus Marcolino · 161109 | **AF-09 · Gerar orientação autorizada** | RF04, RNF03 | Com consentimento, o agente consulta as ferramentas de leitura e gera rascunho. [Integração Spring AI](services/ia/src/main/java/br/af/ia/OllamaAssistente.java) |
| Matheus Marcolino · 161109 | **AF-10 · Decidir e acompanhar o plano** | RF04, RNF03 | O titular aprova ou rejeita a proposta e marca ações como concluídas em um plano ativo. [Tela](frontend/src/components/af/AfPlanos.vue) |
| Rafael Amorim · 223380 | **AF-11 · Autenticar e controlar acesso** | RF01–RF05, RNF03 | Login e permissões por perfil e titularidade, verificados em cada API Java. A interface avisa no último minuto usando `expiraEmSegundos` retornado no login e encerra a sessão ao vencer o prazo. [Identidade](src/main/java/org/example/grupo_5_praticaatdd/af/IdentidadeAf.java) · [Validação JWT](services/security/src/main/java/br/af/security/TokensAf.java) |
| Rafael Amorim · 223380 | **AF-12 · Executar treino assíncrono** | RF05, RNF02 | O worker treina, avalia e publica uma versão válida, incluindo métricas por classe e matriz de confusão no painel do gestor. Em caso de falha, a versão anterior permanece ativa. [Worker](services/ml/af_ml/worker.py) · [Modelo](services/ml/af_ml/modelo.py) |

### Evoluções de Lucas Paifer

- **AF-05 · Nova tentativa.** Entre como gestor, abra **Treinamentos de ML** e escolha **Tentar novamente** em um registro com falha. A nova linha mostra o ID da tentativa que lhe deu origem. O registro anterior continua disponível como **Falhou**. A API usa o mesmo dataset e devolve o mesmo job se o cliente repetir o pedido com a mesma chave de idempotência. [API e validação](services/treinamento/src/main/java/br/af/treinamento/TreinamentosHttp.java)
- **AF-06 · Filtro por estado.** Em **Minhas solicitações**, escolha **Pendente**, **Em execução**, **Concluído** ou **Falhou**. A lista acompanha o estado mais recente sem perder a seleção. Use **Todos os estados** para voltar à lista completa. [Cenário Cypress](frontend/cypress/af/fluxos.cy.js)

Na validação em Docker, quatro pedidos simultâneos com a mesma chave geraram um único job e um único evento na outbox. O worker concluiu a nova tentativa e o registro anterior permaneceu com falha. A migração preservou um job gravado antes da nova coluna. Passaram os cinco testes de Treinamento e os cinco cenários Cypress da AF. [Migração V2](services/treinamento/src/main/resources/db/migration/V2__origem_da_retentativa.sql) · [Cenários Cypress](frontend/cypress/af/fluxos.cy.js)

<details>
<summary>Preparar um treino com falha para a demonstração local</summary>

Depois que a aplicação subir, registre uma falha fictícia no banco de treinamento do ambiente de demonstração:

```sh
docker compose exec -T db psql -v ON_ERROR_STOP=1 -U postgres -d af_treinamento -c "INSERT INTO af_jobs (id, gestor, chave, dataset, status, codigo_erro) VALUES (gen_random_uuid(), 'gestor', 'demo-retentativa-af-05', 'comunicacao-v2', 'FALHOU', 'TREINO_FALHOU') ON CONFLICT (gestor, chave) DO NOTHING;"
```

Filtre por **Falhou**, solicite a nova tentativa e selecione **Todos os estados** para acompanhar os dois registros. O worker processa a nova tentativa pelo fluxo normal.

</details>

### Evoluções de Rafael Amorim

- **AF-11 · Aviso de expiração.** O prazo retornado no login controla o relógio da sessão. No último minuto aparece um aviso com contagem regressiva e acesso para sair e entrar novamente. Ao expirar, a interface encerra a sessão mesmo sem uma nova chamada à API.
- **AF-12 · Métricas por classe.** Cada novo treinamento aprovado registra precisão, recall, F1, suporte, acertos, erros e matriz de confusão dos níveis Básico, Intermediário e Avançado. O gestor pode consultar os resultados em **Treinamentos de ML → Métricas por nível**. Treinamentos antigos continuam disponíveis, com indicação quando não possuem métricas.

Implementação, critérios de aceite e validação: [Rafael — AF-11 e AF-12](docs/Rafael_AF.md).

## Respostas ao estudo de caso

### a) Organização arquitetural no código

**Escolha adotada · Alternativa B, microsserviços.** Aprendizagem, IA, Treinamento e ML têm limites de responsabilidade e implantação próprios. A prova de isolamento mostrou que é possível parar a IA e continuar cadastrando e consultando cursos.

| Critério do PDF | Alternativa A · Monólito modular híbrido | Alternativa B · Microsserviços adotados |
| --- | --- | --- |
| Modularidade | Módulos de negócio compartilham o deploy principal e integram serviços especializados quando necessário. | Cada capacidade tem código, contratos e configuração de execução próprios. |
| Acoplamento | Chamadas e transações locais simplificam fluxos que cruzam módulos. | APIs e eventos explicitam as dependências. Os serviços possuem seus dados e a fila desacopla o aceite do treino. |
| Escalabilidade | O núcleo é escalado como uma unidade e os serviços especializados podem ter escala própria. | Inferência, treino e geração têm processos distintos e podem receber recursos diferentes. A validação mediu a inferência neste ambiente. |
| Manutenção | Menos unidades para operar, com releases conjuntas no núcleo. | IA e Treinamento podem mudar sem reconstruir Aprendizagem. Os contratos e testes integrados preservam a compatibilidade. |
| Complexidade operacional | Menos serviços e falhas de rede para diagnosticar. | Mais processos, migrações e comunicação distribuída. O Compose e uma instância PostgreSQL com bancos lógicos reduzem o custo do laboratório. |

| Capacidade | Implementação e dados sob sua gestão |
| --- | --- |
| **Aprendizagem** · Spring Boot | Identidade da demo, colaboradores, cursos, avaliações, conclusões e Ranking. Persiste a classificação e seu histórico no banco `af_aprendizagem`. [Pacote AF](src/main/java/org/example/grupo_5_praticaatdd/af) |
| **IA** · Spring Boot e Spring AI | Indexa guias, recomenda cursos e coordena os planos. Guarda vetores e planos em `af_ia` com pgvector. Consulta dados de Aprendizagem por REST. [Serviço de IA](services/ia) |
| **Treinamento** · Spring Boot e Spring AMQP | Registra job, estado e outbox em `af_treinamento`. Publica solicitações e consome os resultados via RabbitMQ. [Serviço de Treinamento](services/treinamento) |
| **ML** · FastAPI, Python e scikit-learn | FastAPI entrega a inferência. O worker treina e escreve artefatos versionados. FastAPI lê o modelo ativo no volume de ML. [Código Python](services/ml) |

Nos serviços Java, **controllers HTTP e consumidores de eventos** são adaptadores de entrada. Os casos de uso dependem de portas. JDBC, REST, RabbitMQ e Spring AI implementam as integrações externas. Na classificação, `Competencias` consulta a porta `Avaliacoes`, invoca a porta `Modelo` e registra o resultado. `AvaliacoesJdbc` e `PrevisaoFastApi` concentram os detalhes de PostgreSQL e HTTP. [Regra e portas](src/main/java/org/example/grupo_5_praticaatdd/af/Competencias.java) · [Teste com Mockito](src/test/java/org/example/grupo_5_praticaatdd/af/CompetenciasTest.java)

### b) Arquitetura C4

#### Nível 1 · Contexto

Colaboradores e gestores acessam a AF pelo navegador. Cada perfil enxerga suas operações de negócio.

```mermaid
flowchart LR
    colaborador["Pessoa · Colaborador"]
    gestor["Pessoa · Gestor"]
    af["Sistema · AF grupo 5 prática ATDD"]
    colaborador -->|"Avalia competências, consulta cursos e aprova planos"| af
    gestor -->|"Administra cadastros e solicita treinamento de ML"| af
```

#### Nível 2 · Contêineres

O limite do diagrama representa o ambiente Docker da AF. O Nginx entrega o Vue e roteia as três APIs Java. FastAPI e worker rodam como processos separados. Cada serviço Java acessa seu banco lógico com usuário próprio. Os três bancos rodam na mesma instância PostgreSQL. Ollama executa embeddings e geração para o serviço de IA. [Gateway](infra/af/gateway.conf) · [Compose](compose.yaml)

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
        aprendizagem -->|"REST /predict: nível, versão, probabilidade"| ml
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

O PostgreSQL de Aprendizagem mantém a avaliação atual e a sequência de classificações. A consulta ao histórico usa apenas esse banco.

#### Nível 3 · Componentes

As setas contínuas indicam dependências ou chamadas. As tracejadas indicam os adaptadores que implementam as portas dos casos de uso.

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

O adaptador FastAPI seleciona a probabilidade pelo índice da classe prevista. O adaptador JDBC atualiza a avaliação e insere o histórico em uma transação.

#### Nível 4 · Código da classificação

O controller lê o titular do token. O caso de uso busca a avaliação desse titular antes de invocar ML e grava o nível e a versão no histórico.

```mermaid
classDiagram
    CompetenciasHttp --> Competencias : classificar ou consultar histórico
    Competencias --> Avaliacoes : buscar, classificar e listar registros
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

### c) Comunicação arquitetural

| Fluxo | Decisão e tratamento de falha |
| --- | --- |
| **Navegador → Nginx → APIs Java · REST** | Login, avaliação, recomendações, decisão sobre planos e consulta de jobs dão retorno à tela. O gateway encaminha `/api/ia` para IA, `/api/treinamentos` para Treinamento e as rotas de autenticação e aprendizagem para Aprendizagem. |
| **Aprendizagem → FastAPI · REST** | A tela precisa do nível ao pedir a classificação. O cliente tem limites para conexão e leitura. Se ML estiver indisponível, a classificação responde `503` e o registro anterior é preservado. |
| **IA → Aprendizagem e Ollama · HTTP síncrono** | A recomendação precisa do catálogo atual e do contexto recuperado. O agente consulta o histórico com a identidade do titular autorizado. A geração tem orçamento de tempo próprio e uma falha deixa as avaliações e planos já salvos disponíveis. |
| **Treinamento ↔ worker Python · RabbitMQ** | O processamento pode demorar ou esperar o worker voltar. A API confirma o registro local com `202`, e o worker executa fora do ciclo HTTP. O frontend consulta o estado atual do job pela API. |

O fluxo de treinamento começa em `POST /api/treinamentos`. Job e outbox são gravados juntos. A API responde `202` com o ID. Um publicador lê a outbox e envia `training.requested.v1` para uma fila durável quando o broker está disponível. O worker publica `training.started.v1` e um resultado `training.completed.v1` ou `training.failed.v1`. Confirmações de publicação, reentrega e atualização de estado idempotente permitem recuperar a operação pelo mesmo ID. O painel consulta `GET /api/treinamentos/{id}`. [Outbox](services/treinamento/src/main/java/br/af/treinamento/JobsJdbc.java) · [Mensageria](services/treinamento/src/main/java/br/af/treinamento/JobsRabbit.java)

<details>
<summary>Rotas para revisar e demonstrar</summary>

| Fluxo | Rotas e resultado |
| --- | --- |
| Autenticação e catálogo | `POST /api/auth/login` emite JWT. `GET /api/cursos` consulta o catálogo. |
| Avaliações | `POST /api/avaliacoes` salva notas inteiras de 0 a 10. `GET /api/avaliacoes` lista o histórico do titular. `POST /api/avaliacoes/{id}/classificacao` devolve nível, versão e probabilidade. `GET /api/avaliacoes/{id}/classificacoes` lista as classificações persistidas da avaliação. |
| Treinamento | `POST /api/treinamentos` aceita `versaoDataset` e `Idempotency-Key`. `POST /api/treinamentos/{id}/retentativas` usa o dataset do treino com falha e devolve `202` com um novo `jobId` e o `jobOrigemId`. Repetir a mesma solicitação com a mesma chave devolve o mesmo job. `GET /api/treinamentos` lista os pedidos do gestor. |
| RAG | `GET /api/ia/fontes` lista guias indexados. `POST /api/ia/recomendacoes` apresenta cursos, fontes e trechos ou devolve `SEM_EVIDENCIA`. |
| Orientação | `POST /api/ia/planos` exige consentimento para gerar rascunho. `POST /api/ia/planos/{id}/decisao` aprova ou rejeita. `PATCH /api/ia/planos/{id}/acoes/{acaoId}` registra progresso. |

</details>

### d) Requisitos arquiteturalmente significativos

| ASR selecionado | Decisão influenciada | Evidência observada |
| --- | --- | --- |
| **RNF01 · 95% das classificações em até 2 s com 300 usuários simultâneos** | O FastAPI mantém o classificador carregado e roda separado do worker. A chamada REST de classificação tem limites de tempo. | 300 usuários virtuais, 9.131 consultas, zero falhas, **p95 de 1.152,13 ms** e **100%** de sucesso em até 2 s. [Relatório de carga](docs/evidencias/af-carga-2026-12-01.json) |
| **RNF02 · Aceitar treinamento com ML indisponível** | Treinamento grava o pedido antes do processamento e publica por outbox. A fila e o ID do job permitem retomar a operação. | A resposta foi `202` com ML e RabbitMQ parados. O mesmo job concluiu após a retomada e permaneceu concluído após repetição dos eventos. |
| **RNF03 · Proteger dados e limitar ferramentas da IA** | Os serviços verificam JWT, perfil e titularidade. O agente tem duas ferramentas de leitura e só acessa o histórico com consentimento. A ativação é uma ação explícita do titular. | Duas contas demonstraram o isolamento. O teste verificou recusa sem consentimento, rejeição de acesso cruzado e aprovação, rejeição e progresso do plano pelo titular. |

Os demais RNFs também orientaram o projeto. O teste do **RNF04** manteve cadastro e consulta de cursos ativos com IA parada. Para o **RNF05**, a demo usa uma instância PostgreSQL, um worker e um único projeto Compose, com bancos e permissões separados por serviço.

### e) ADR-AF-001

| Campo | Registro |
| --- | --- |
| Título e estado | Adotar microsserviços na AF · Aceito e implementado. |
| Contexto | A aplicação da AC1/AC2 ganhou classificação, recomendações, orientação autorizada e treinamento. As cargas e os ciclos de mudança dessas funções são diferentes. |
| Alternativas | Monólito modular híbrido ou microsserviços. A comparação está no item [a](#a-organização-arquitetural-no-código). |
| Decisão | Separar Aprendizagem, IA, Treinamento e ML. Usar um gateway, APIs REST para interações de resposta imediata e RabbitMQ para o treinamento. |
| Justificativa | Permite evoluir IA com implantação própria, isolar inferência do treino e registrar pedidos durante a indisponibilidade do processamento. Preserva o domínio existente de Aprendizagem. |
| Consequência | A equipe precisa operar mais serviços, lidar com falhas de rede e acompanhar estados que convergem por eventos. Uma instância PostgreSQL compartilhada simplifica o laboratório e concentra um ponto comum de falha. |

## Evidências da validação

Validação em **01/12/2026** via Docker Compose 2.29.1, com 16 CPUs virtuais e 7,76 GiB alocados ao Docker. Os resultados correspondem ao código da AF incluído no commit de integração `32a2f3e`.

| Verificação | Resultado |
| --- | --- |
| Subida da AF | `docker compose up --build` passou em um projeto Docker com volumes novos. Bancos, chaves e três guias foram preparados. O download dos modelos terminou cerca de 74 s após a criação dos contêineres. |
| Regressão e migração | 40 testes de Aprendizagem e um teste de integração em PostgreSQL passaram. O gate JaCoCo passou nas 31 classes legadas. Uma conclusão aprovada e os três cursos adicionais foram preservados na migração de uma amostra da AC2. |
| Testes dos outros serviços | Três testes de IA, dois de Treinamento e dois de ML passaram. Lint e build do Vue também passaram. |
| Aceite HTTP e Cypress | Os 12 requisitos passaram pelo gateway com os serviços reais. **4/4 cenários Cypress** aprovados em Chrome headless, incluindo avaliação, RAG, orientação e treinamento. |
| Treino e troca de versão | Job `f4597812-cadb-4399-b952-7133af621755` concluído após a retomada. O novo modelo alcançou 85,42% de acurácia no conjunto sintético de teste e o FastAPI passou a usar essa versão na reclassificação. |
| Isolamento e privacidade | A IA respondeu `503` durante a parada, e cadastros e consultas continuaram. O aceite também confirmou `401` sem token, `403` por perfil ou ausência de consentimento e `404` no acesso a recursos privados de outro titular. |

Em um ambiente de laboratório com a AF em execução, os testes podem ser repetidos em outro terminal:

```sh
python scripts/af-aceite.py
python scripts/af-carga.py --usuarios 300 --segundos 45 --aquecimento 10
```

O teste de carga usou uma conta de demonstração e avaliações sintéticas distintas para simular os 300 usuários virtuais. Para demonstrar as falhas em um projeto Docker descartável, o script de aceite também aceita `--falhas-no-projeto` com o nome desse projeto. O Jenkinsfile oferece o parâmetro `VALIDAR_AF`. A validação registrada foi executada diretamente pelo Docker. A rodada no servidor Jenkins permanece pendente. [Aceite](scripts/af-aceite.py) · [Carga](scripts/af-carga.py) · [Cypress](frontend/cypress/af/fluxos.cy.js) · [Jenkinsfile](Jenkinsfile)

## Limitações e considerações finais

- A avaliação cobre Comunicação com dados sintéticos. A acurácia se refere ao conjunto de teste simulado.
- O RAG consulta três guias fictícios. O agente consulta catálogo e histórico autorizado e gera até três ações para revisão do titular.
- A geração local em CPU pode levar dezenas de segundos. O cenário de orientação levou cerca de 60 s no Cypress. As medições de carga valem para o hardware e a janela informados.
- O ambiente de entrega tem um worker e uma instância PostgreSQL. A separação foi demonstrada na implantação dos serviços, na troca de versão do modelo e na recuperação do treinamento.

A AF atende à proposta de avaliação, recomendação e orientação e liga essas funções à prova de retomada do treino. Os diagramas, as rotas e as evidências mostram onde os serviços colaboram e onde podem falhar de forma independente.

## Publicação da entrega

A branch `af/implementacao` contém a integração publicada da AF. A revisão da equipe deve vincular as contribuições individuais a commits e PRs, preparar a `main` como destino indicado na entrega e identificar a revisão usada na gravação. Após publicar o vídeo como não listado, inserir o link no quadro inicial e conferir o acesso ao GitHub e ao YouTube como espectador.

---

## Educação Continuada Gamificada

Projeto desenvolvido para a disciplina de DevOps & QA utilizando os conceitos de Acceptance Test Driven Development (ATDD), combinando BDD e TDD.

O estudo de caso é uma plataforma de educação continuada gamificada. Alunos dos planos Básico ou Premium concluem cursos, recebem três cursos adicionais a cada conclusão aprovada (curso concluído e nota final de pelo menos 7,0) e podem consultar o histórico de tentativas e liberações acumuladas.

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
