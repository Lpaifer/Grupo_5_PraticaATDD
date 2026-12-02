# Rafael Amorim · Evoluções AF-11 e AF-12

RA 223380. Branch `rafael-af11-sessao-af12-metricas`, a partir de `master` no commit `834ae99`.

## AF-11 · Avisar antes da sessão expirar

**Dado** um login que retorna `expiraEmSegundos`, **quando** faltar até 60 segundos para o término, **então** exibir aviso com contagem regressiva e opção de sair para entrar novamente. Ao vencer o prazo, remover o token e voltar ao login com a mensagem de sessão expirada, sem depender de uma requisição receber 401.

`AfWorkspace.vue` calcula um prazo absoluto usando a duração retornada no login. O tempo é contado desde o início da requisição para não somar sua latência à duração da sessão. O relógio consulta a hora atual a cada segundo, de modo que uma aba suspensa reconhece o prazo vencido quando retoma a execução. Logout, expiração e desmontagem cancelam o relógio; uma nova sessão recebe seu próprio prazo. O tratamento de 401 existente continua ativo. Não há renovação automática do token.

Como demonstrar: entrar na AF e aguardar o último minuto do prazo de login, atualmente 30 minutos. O cenário Cypress usa um prazo simulado de 120 segundos e relógio controlado para verificar a transição de 61 para 60 segundos, a contagem até zero, login com prazo curto, saída seguida de novo login, suspensão da aba e resposta 401.

## AF-12 · Mostrar em quais níveis o modelo acerta e erra

**Dado** um novo treinamento concluído, **quando** o gestor abrir suas métricas, **então** mostrar os resultados de Básico, Intermediário e Avançado no conjunto de teste, incluindo o nível previsto nos erros.

O classificador continua sendo avaliado no conjunto separado por `train_test_split`, com estratificação. As métricas usam apenas os exemplos de teste:

| Campo | Significado |
| --- | --- |
| `nivel` | Classe real: BASICO, INTERMEDIARIO ou AVANCADO. |
| `suporte` | Quantidade de exemplos reais da classe. |
| `acertos` / `erros` | Previsões corretas e incorretas desses exemplos. |
| `precisao` | Acertos entre todas as previsões atribuídas à classe. |
| `recall` | Acertos entre os exemplos reais da classe. |
| `f1` | Média harmônica de precisão e recall. |
| `previsoes` | Quantidade prevista como cada nível; forma uma linha da matriz de confusão. |

Proporções são enviadas de 0 a 1, com quatro casas decimais, e exibidas como percentuais. Divisões sem denominador resultam em zero. A matriz fixa a ordem Básico, Intermediário e Avançado; as linhas são as classes reais e as colunas são as previsões.

O fluxo é `modelo.treinar → manifesto versionado → worker → training.completed.v1 → JobsRabbit → JobsJdbc → API → AfTreinos.vue`. O evento inclui `metricasPorClasse`; o serviço Java valida classes, proporções e contagens antes de persistir o resultado. A migração Flyway V3 acrescenta a coluna JSONB opcional `metricas_por_classe`. Os metadados também ficam em `<versao>.json` no volume de modelos, além do manifesto ativo. A reentrega conserva o resultado já calculado; eventos tardios não sobrescrevem um job concluído.

Treinamentos e eventos antigos sem métricas continuam aceitos. O painel indica a ausência de métricas, sem inventar resultados históricos. O mínimo de acurácia global para ativação continua em 80%; as métricas por classe explicam o desempenho e não introduzem um novo critério de ativação.

No treino `comunicacao-v2` executado na validação, a acurácia global foi 85,42%, mas os resultados por nível foram diferentes. O evento gerado pelo worker está em [resultado-por-classe.json](../services/treinamento/src/test/resources/resultado-por-classe.json) e foi utilizado no teste de persistência Java.

| Nível real | Suporte | Acertos | Erros | Precisão | Recall | F1 |
| --- | --- | --- | --- | --- | --- | --- |
| Básico | 104 | 93 | 11 | 87,74% | 89,42% | 88,57% |
| Intermediário | 155 | 132 | 23 | 87,42% | 85,16% | 86,27% |
| Avançado | 29 | 21 | 8 | 67,74% | 72,41% | 70,00% |

Os oito erros em exemplos Avançados foram previsões de Intermediário. As métricas evidenciam esse desempenho menor mesmo com acurácia global acima do mínimo de ativação. Estes resultados são do conjunto sintético de teste.

Como demonstrar: entrar como `gestor`, solicitar um treinamento, aguardar **Concluído** e abrir **Métricas por nível**. As duas tabelas mostram a qualidade por nível e para quais níveis os exemplos incorretos foram classificados.

## Validação em 02/12/2026

Resultados locais, sem execução do ambiente Docker completo ou do Jenkins. O teste de persistência usa PostgreSQL 16.4 real em uma instância temporária e schema isolado. Os testes Cypress desta alteração simulam respostas HTTP; verificam a interface, não a integração distribuída com RabbitMQ.

- Python: 5 testes aprovados, incluindo resultado calculado manualmente, classe sem previsões, manifesto persistido, falha preservando versão anterior e reentrega do worker sem retreinar.
- Treinamento Java: 9 testes aprovados, incluindo validação de eventos e integração PostgreSQL. A integração migra um job existente na V2 para V3, lê um evento JSON produzido pelo worker Python, persiste e recupera métricas, verifica isolamento entre gestores e preservação após eventos repetidos/tardios.
- Aprendizagem: 40 testes aprovados com `./mvnw verify`, incluindo o gate JaCoCo existente.
- Frontend: lint e build aprovados. Os 5 cenários novos passaram (4 de sessão e 1 de métricas); os 3 cenários existentes de autorização e progresso também passaram, totalizando 8 cenários verificados.

```sh
# ML, com as dependências de services/ml/requirements.txt instaladas
python -m unittest discover -s services/ml -v

# Treinamento, incluindo a integração em um PostgreSQL de teste
AF_TEST_DATABASE_URL=jdbc:postgresql://localhost:5432/postgres ./mvnw -f services/treinamento/pom.xml test
# Opcionais: AF_TEST_DATABASE_USER e AF_TEST_DATABASE_PASSWORD.
# Sem AF_TEST_DATABASE_URL, o teste de PostgreSQL é marcado como ignorado.

# Frontend, em um terminal
cd frontend
npm ci
VITE_AF=true npm run dev

# Frontend, em outro terminal na mesma pasta
npm run lint:check
VITE_AF=true npm run build
npx cypress run --config-file cypress.af.config.js --spec 'cypress/af/sessao.cy.js,cypress/af/metricas-treino.cy.js,cypress/af/autorizacao-plano.cy.js,cypress/af/progresso-plano.cy.js'
```

## Capturas de interface

Capturas dos cenários Cypress com respostas HTTP simuladas. A tabela numérica acima corresponde ao treino Python real; os dados simplificados das capturas servem para verificar a apresentação na interface.

![Aviso no último minuto da sessão](evidencias/Rafael_AF11_Sessao.png)

![Métricas por nível e matriz de confusão](evidencias/Rafael_AF12_Metricas.png)
