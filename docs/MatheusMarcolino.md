## Testes - Matheus Marcolino

### Cenário principal

Dado que o aluno concluiu um curso com média final de 6,5  
Quando o sistema processa a conclusão do curso  
Então o aluno não deve receber acesso a cursos adicionais.

O teste principal foi:

```java
@Test
public void naoDeveLiberarCursosQuandoMediaForMenorQue7() {

    var plataforma = new PlataformaGamificacao();

    var aluno = new Aluno("Matheus Marcolino", Plano.Basico);

    var curso = new Curso("Curso 1");

    var conclusao = new ConclusaoCurso(aluno, curso, 6.5, true);

    plataforma.processarConclusao(conclusao);

    assertEquals(0, aluno.getCursoAdicionaisLiberados());
}
```

### 🔴 RED

Na etapa RED, a expectativa foi colocada temporariamente como 3 cursos adicionais:

```java
assertEquals(3, aluno.getCursoAdicionaisLiberados());
```

O teste falhou com:

```text
expected: <3> but was: <0>
BUILD FAILURE
```

![RED-Matheus](evidencias/MatheusMarcolinoRED.jpeg)

### 🟢 GREEN

A expectativa foi corrigida para 0:

```java
assertEquals(0, aluno.getCursoAdicionaisLiberados());
```

O teste passou com:

```text
Tests run: 1, Failures: 0, Errors: 0
BUILD SUCCESS
```

![GREEN-Matheus](evidencias/MatheusMarcolinoGREEN.jpeg)

### 📊 JaCoCo após o GREEN

Foi executado somente o teste principal, e o relatório do JaCoCo mostrou cobertura parcial na condição:

```java
return concluido && this.media >= 7.0;
```

A linha ficou amarela, indicando que nem todos os caminhos da condição estavam cobertos.

![AntesBlue-Matheus](evidencias/MatheusMarcolino_AntesDoBlue.jpeg)

### 🔵 BLUE

Com base no JaCoCo, foi criado um teste complementar para cobrir o cenário em que o aluno possui média suficiente, porém o curso não foi concluído:

```java
@Test
public void naoDeveLiberarCursosQuandoCursoNaoFoiConcluido() {

    var plataforma = new PlataformaGamificacao();

    var aluno = new Aluno("Matheus Marcolino", Plano.Basico);

    var curso = new Curso("Curso 1");

    var conclusao = new ConclusaoCurso(aluno, curso, 7.0, false);

    plataforma.processarConclusao(conclusao);

    assertEquals(0, aluno.getCursoAdicionaisLiberados());
}
```

Os testes continuaram passando e o novo cenário cobriu o caminho que estava faltando na condição `concluido && this.media >= 7.0`.

![Blue-Matheus](evidencias/MatheusMarcolinoBLUE.jpeg)

### 📊 JaCoCo final

Após o BLUE, o método `foiAprovado()` passou a apresentar **100% de cobertura de instruções e 100% de cobertura de branches**, deixando a condição totalmente coberta.

![JacocoBlue-Matheus](evidencias/MatheusMarcolino_JacocoBLUE.jpeg)

### Commits

Commits feitos na branch `Matheus`:

```text
GREEN: 9c007f7
BLUE: b5e1814
```

O primeiro commit registra o estado GREEN e o segundo registra o BLUE com aumento de cobertura.

### Resultado

O fluxo realizado foi:

**RED → GREEN → JaCoCo → BLUE → JaCoCo final**

## Avaliação Final — AF-09 e AF-10

**Nome:** Matheus Henrique Silva Marcolino. **RA:** 161109.

**Branch:** `Matheus`.

Minha contribuição foi implementar o registro da autorização para leitura do histórico e o acompanhamento do progresso dos planos de orientação de aprendizagem, mantendo a segurança, a arquitetura e a identidade visual existentes.

### Ambiente da validação manual

A aplicação foi executada com `docker compose up --build`. O Docker realizou o build do frontend, e todos os serviços principais inicializaram corretamente. A validação funcional manual do AF-09 e do AF-10 foi realizada nesse ambiente, com **Java 26** e uma instância de **PostgreSQL**.

### AF-09 — Registro da autorização

O objetivo é registrar e exibir quando o titular autorizou a leitura do histórico para gerar um plano.

Após validar o consentimento, `Orientacao` captura o horário do servidor com `Instant.now()`, antes das consultas aos dados. Se a geração produzir um plano válido, esse instante é persistido em `af_planos.autorizado_em`, do tipo `timestamptz`, na mesma linha que identifica o plano e seu titular. O titular é obtido do JWT autenticado.

A API retorna `autorizadoEm`, e a interface apresenta “Leitura do histórico autorizada em” com data e hora no formato brasileiro. Planos antigos continuam com valor nulo e exibem “Autorização não registrada”, sem receber uma data inventada.

**Fluxo:** marcar o consentimento e solicitar o plano → validar a autorização → capturar o horário do servidor → gerar e validar a proposta → salvar plano e autorização → retornar e exibir a data.

**Critérios de aceitação contemplados:**

- Registrar a data e hora no servidor após validar o consentimento.
- Persistir a autorização vinculada ao plano e ao titular, retornando-a pela API e exibindo-a na interface.
- Preservar as validações de segurança e titularidade e a compatibilidade com planos antigos.
- Criar uma nova migração Flyway, sem modificar as anteriores, e testes automatizados.

**Commit:** `5774fb7` — `feat(AF-09): registra e exibe autorizacao de leitura do historico`.

Na validação manual, o plano exibiu corretamente a data e a hora da autorização para leitura do histórico. O registro permaneceu disponível após recarregar a página e fazer novo login.

![AF-09 — Plano exibindo a data e a hora da autorização para leitura do histórico](evidencias/MatheusMarcolino_AF09.png)

### AF-10 — Progresso e conclusão do plano

O objetivo é mostrar quanto do plano já foi realizado e marcar sua conclusão automaticamente quando todas as ações forem finalizadas.

O resumo retornado pela API contém `totalAcoes`, `acoesConcluidas` e `percentual`. O percentual é calculado a partir das ações persistidas, arredondado para um inteiro; planos sem ações apresentam 0%. A interface mostra a contagem e uma barra de progresso nas cores existentes.

Ao concluir uma ação, `PlanosJdbc` verifica o titular e bloqueia a linha do plano com `SELECT ... FOR UPDATE` dentro de uma transação. Isso serializa pedidos simultâneos sobre o mesmo plano. A ação e a mudança para `CONCLUIDO` são gravadas juntas; uma falha desfaz as alterações. Repetir a conclusão não aumenta a contagem nem causa inconsistências, inclusive quando o plano já está concluído.

A migração atualiza a restrição de estados e converte planos antigos ativos que tenham pelo menos uma ação e estejam com todas concluídas. Rascunhos, rejeitados e planos sem ações não são convertidos. Os dados de autorização do AF-09 são preservados.

**Fluxo:** aprovar o rascunho → marcar uma ação como concluída → validar titular e estado → salvar a ação e verificar as restantes → concluir o plano se não houver pendências → retornar o plano atualizado e atualizar a tela. Ao recarregar, a interface consulta novamente os dados salvos.

**Critérios de aceitação contemplados:**

- Exibir total de ações, quantidade concluída, percentual e barra de progresso.
- Persistir automaticamente o estado `CONCLUIDO` após a última ação.
- Atualizar a interface após cada resposta e recuperar progresso e estado ao recarregar.
- Impedir alterações por outro titular e conclusão de ações em planos não aprovados ou rejeitados.
- Manter consistência transacional, idempotência e compatibilidade com planos existentes.

**Commit:** `01f8c2e` — `feat(AF-10): adiciona progresso e conclusao automatica do plano`.

Na validação manual, o plano exibiu **0%** inicialmente, com 0 de 3 ações concluídas. Após concluir a primeira ação, a interface mostrou **33%** e manteve esse progresso após recarregar a página e fazer novo login.

![AF-10 — Plano ativo com 1 de 3 ações concluídas e 33% de progresso](evidencias/MatheusMarcolino_AF10_Progresso.png)

Ao finalizar a última ação, o plano atingiu **100%**, com 3 de 3 ações concluídas, e mudou automaticamente para o estado **Concluído**.

![AF-10 — Plano Concluído com 3 de 3 ações finalizadas e 100% de progresso](evidencias/MatheusMarcolino_AF10_Concluido.png)

### Principais arquivos e responsabilidades

| Arquivo ou localização | Responsabilidade na contribuição |
| --- | --- |
| `services/ia/src/main/java/br/af/ia/Orientacao.java` | Captura da autorização, estado `CONCLUIDO` e cálculo do resumo de progresso. |
| `services/ia/src/main/java/br/af/ia/PlanosJdbc.java` | Persistência da autorização, consultas por titular e conclusão transacional das ações e do plano. |
| `services/ia/src/main/resources/db/migration/V20261201233009__af09_autorizacao_do_historico.sql` | Acrescenta a coluna de autorização, sem preenchimento retroativo. |
| `services/ia/src/main/resources/db/migration/V20261202233010__af10_conclusao_do_plano.sql` | Permite o novo estado e ajusta os planos antigos ativos já finalizados. |
| `frontend/src/components/af/AfPlanos.vue` e `af.css`, na mesma pasta | Exibição da autorização, resumo, barra e estado atualizado, preservando o visual. |
| `services/ia/src/test/java/br/af/ia/` | Testes de regras, API, persistência, concorrência e regressão. |
| `services/ia/pom.xml` | Dependência H2 restrita aos testes, adicionada no AF-09. |
| `frontend/cypress/af/autorizacao-plano.cy.js` e `progresso-plano.cy.js` | Cenários de interface com API simulada. |

`OrientacaoHttp.java` foi analisado e mantido sem alterações: seus endpoints já retornam o plano, obtêm o titular pelo JWT e encaminham as operações para `Orientacao`.

### Relação com C4 e arquitetura hexagonal

Na visão de contexto do C4, o colaborador autoriza a consulta e acompanha seu plano. Na visão de contêineres, o fluxo passa pelo frontend Vue e gateway Nginx, chega ao serviço de IA e utiliza o banco lógico `af_ia` no PostgreSQL. A geração mantém as integrações existentes com Aprendizagem e Ollama; estes requisitos não criam novos serviços.

Na visão de componentes e na organização hexagonal, `OrientacaoHttp` é o adaptador de entrada, `Orientacao` reúne os casos de uso e as portas, e `PlanosJdbc` implementa a porta `Orientacao.Planos` como adaptador de persistência. O cálculo do progresso permanece no modelo do plano; SQL, bloqueios e transações ficam no adaptador JDBC. Essa separação permite testar as regras com substitutos das integrações e testar a persistência separadamente.

### Testes realizados e limites da validação

Os testes do serviço de IA foram executados pelo Maven Wrapper com **Java 24**, sem alterar a versão oficial Java 26 do projeto. Os testes de persistência utilizaram **H2 em modo PostgreSQL**, com adaptações de sintaxe no preparo do banco de teste.

```powershell
.\mvnw.cmd -o -f services/ia/pom.xml '-Djava.version=24' test
```

| Etapa | Resultado |
| --- | --- |
| AF-09 inicial | **12 testes aprovados.** |
| Após o AF-10 | **30 testes aprovados, zero falhas, erros ou ignorados**, incluindo regressão do AF-09. |

`OrientacaoTest`, `OrientacaoHttpTest` e `PlanosJdbcTest` verificam consentimento, horário do servidor, resposta da API, titularidade, persistência e planos antigos. `ProgressoPlanoTest` cobre plano vazio e percentuais de 0%, 33%, 67% e 100%. `ConclusaoPlanoTest` cobre conclusão automática, recuperação dos dados, bloqueios por titular e estado, repetição de pedidos, migração de planos antigos e rollback. Os testes concorrentes usam conexões independentes e transações Spring reais sobre H2. A suíte também mantém `OllamaAssistenteTest`, sem representar uma execução integrada com Ollama real.

A captura dos resultados da execução do Maven permanece pendente.

A execução automatizada do Cypress ainda não foi validada. Os cenários preparados verificam autorização, progresso parcial, conclusão, recarga da página e restrições da interface com respostas de API simuladas.
