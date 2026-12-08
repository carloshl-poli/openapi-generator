# Entrega 2: Hygor Knust (`ExampleGenerator`)

Classe sob teste: [`org.openapitools.codegen.examples.ExampleGenerator`](../../modules/openapi-generator/src/main/java/org/openapitools/codegen/examples/ExampleGenerator.java) (suíte oficial upstream TestNG usada como controle de regressão: [`ExampleGeneratorTest.java`](../../modules/openapi-generator/src/test/java/org/openapitools/codegen/ExampleGeneratorTest.java), 14/14 PASS).  
Artefatos da Entrega 1: [entrega1/README.md](../../entrega1/README.md#hygor).  
Documentos do grupo (Google Docs):
- [Plano de Testes Unitários](https://docs.google.com/document/d/12TpBhrRxffvnhHIDYkpwTcjdIscIndAjV_TxnBPwa4o/edit) (caso `U4`, seção 7.4)
- [Plano de Testes de Integração](https://docs.google.com/document/d/1ieHIPaIk56Njqnr8YGgVIY2dhYIjm-jcy5ipvg6XQQw/edit) (seção `7.4`, `ExampleGeneratorIntegrationTest`)
- [Plano de Teste de Sistema E2E: Kanboard](https://docs.google.com/document/d/1dm5FWELXDYxUcI4IvE1yIyP1SadpY3IMxrw8R-zx-7A/edit) (caso `K5` / objetivo `O5`, seção 5.5)
- [Especificação de Atributos de Qualidade — ISO/IEC 25010:2023](https://docs.google.com/document/d/1EoKlJUm03CPlC9-stO9VU4FBSBGlmeWKqEbAw8VMkPw/edit) (seção `4.4 Capacidade de interação`, `Alta` — 8 subcaracterísticas)

## Antes / depois

| Métrica | Entrega 1 (antes) | Entrega 2 (depois) |
|---|---|---|
| Casos de teste (suítes do grupo) | 54 casos JUnit (80 invocações): 48 PASS / 6 FAIL casos (73 PASS / 7 FAIL invocações — bugs conhecidos `#25234`–`#25237`) | **90 casos / 116 invocações** (61 JUnit [87 inv.] + 18 Mockito + 11 Integração): 81 PASS / 9 FAIL casos (**106 PASS / 10 FAIL** invocações em 9 casos `@Tag("bug-conhecido")` `#25234`–`#25237`); **120/120 PASS** excl. `bug-conhecido` (106) + TestNG upstream (14) |
| Desvios (JaCoCo, classe) | 89,4% (177/198) | **92,7% (165/178)** (meta ≥ 80%, todas-arestas; HTML exibe 92%) |
| Instruções / linhas / métodos (JaCoCo, classe) | 97,2% instruções / 96,6% linhas | **99,1% (1140/1150)** instruções / **98,5% (259/263)** linhas / **100% (30/30)** métodos |
| Mutação (PIT `DEFAULTS`, classe, excl. `bug-conhecido`) | 89% (138/155), *Test Strength* 93% (medido com a suíte da Entrega 1) | **96% (160/166)**, *Test Strength* **99%** (160/162), zero mutantes excluídos do denominador |
| Issues SonarQube (*Sonar way comprehensive*) | 23 (3 High, 11 Medium, 6 Low, 5 Info; 2 Reliability) | **0 abertas** (22 corrigidas + 1 `Accepted` / *Won't Fix* em L64 `java:S1168`; 0 Reliability; Rating A/A/A; Quality Gate Passed) |
| Complexidade cognitiva (Sonar) | 159 (3 métodos > 15: 24, 30 e 47) | **105 (-34%)**, nenhum método acima de 15 (máximo = 12) |
| Dívida técnica (`sqale_index`, Sonar) | 189 min (3h 9min; razão 1,7%) | **0 min** em issues abertas (razão 0,0%; 30 min na issue aceita `S1168`) |
| Técnica funcional (caixa-preta) | oráculos e matriz sem partições/limites formalizados | **30 classes de equivalência (PCE)**, **12 valores-limite (AVL)**, **6 regras de Tabela de Decisão**, **90 casos** na matriz |

## 1. Mockito (item 1)

- [ExampleGeneratorMockitoTest.java](../../modules/openapi-generator/src/test/java/org/openapitools/codegen/examples/ExampleGeneratorMockitoTest.java): **18 casos (`M01` a `M18`)**, **18/18 PASS** ([relatório Surefire XML](relatorios/surefire/TEST-org.openapitools.codegen.examples.ExampleGeneratorMockitoTest.xml) · [TXT](relatorios/surefire/org.openapitools.codegen.examples.ExampleGeneratorMockitoTest.txt)).
- Implementada com `@ExtendWith(MockitoExtension.class)` (Mockito 4.10.0, `mockito-core`), cobrindo explicitamente os tipos de dublês de Meszaros (*Dummy*, *Stub*, *Mock* e *Spy*) além de verificação de ordem com `InOrder`, equilibrando asserções de estado e verificação de interações (`verify`, `times(n)`, `never()`).
- Cada teste documenta o colaborador isolado e a justificativa do dublê; o Javadoc da classe registra as limitações de testabilidade decorrentes de chamadas estáticas (`ModelUtils`, `Json`) e da instanciação direta `new XmlExampleGenerator(...)`.

## 2. Integração (item 2)

- [ExampleGeneratorIntegrationTest.java](../../modules/openapi-generator/src/test/java/org/openapitools/codegen/examples/ExampleGeneratorIntegrationTest.java): **11 cenários (`I01` a `I11`)** **sem mocks**, seguindo estratégia **Bottom-up** declarada na classe, integrando `OpenAPIParser` / `OpenAPIV3Parser` reais sobre as especificações YAML da Entrega 1 ([entradas](../../entrega1/hygor/testes-manuais/entradas/): [spec-exemplos.yaml](../../entrega1/hygor/testes-manuais/entradas/spec-exemplos.yaml) e [spec-objeto-livre.yaml](../../entrega1/hygor/testes-manuais/entradas/spec-objeto-livre.yaml)), `example_generator_test.yaml` e especificações multi-componente com geração JSON e XML.
- Resultado: **8 PASS e 3 FAIL** (`I04`, `I05` e `I06`, marcados com `@Tag("bug-conhecido")`, reproduzindo em fluxo integrado os defeitos upstream `#25234`, `#25235` e `#25237` observados nos passos 4, 5 e 6 do caso manual `CTM-EG-01` / `oag-3`).
- Evidências: [relatório Surefire XML](relatorios/surefire/TEST-org.openapitools.codegen.examples.ExampleGeneratorIntegrationTest.xml) · [TXT](relatorios/surefire/org.openapitools.codegen.examples.ExampleGeneratorIntegrationTest.txt) · [Plano de Testes de Integração (Google Docs)](https://docs.google.com/document/d/1ieHIPaIk56Njqnr8YGgVIY2dhYIjm-jcy5ipvg6XQQw/edit).

## 3. Técnica funcional (item 5)

- [Planilha de oráculos, classes de equivalência, valores-limite e matriz](planilha-oraculos-matriz-ExampleGenerator.xlsx) (6 abas):
  - aba **"Resumo"**: consolidação das métricas de execução, JaCoCo, PIT e SonarQube;
  - aba **"Oráculos"**: regras de negócio e oráculos de `ExampleGenerator`;
  - aba **"Classes e limites"**: **30 classes de equivalência (PCE)**, **12 valores-limite (AVL)** e **6 regras de Tabela de Decisão**, com rastreabilidade direta aos casos que as exercitam;
  - aba **"Matriz de casos"**: **90 casos** (`CT-EG-01`–`CT-EG-61`, `M01`–`M18`, `I01`–`I11`), com colunas `Suíte`, `Dublê` e `Tag`;
  - aba **"Defeitos"**: rastreabilidade dos 4 defeitos upstream `#25234`–`#25237`;
  - aba **"Fora da suíte normativa"**: registros complementares fora da suíte normativa.
- [ExampleGeneratorJUnitTest.java](../../modules/openapi-generator/src/test/java/org/openapitools/codegen/examples/ExampleGeneratorJUnitTest.java): suíte da Entrega 1 ampliada com `@Tag("bug-conhecido")` nos 6 casos de defeitos conhecidos (`CT-EG-24`, `CT-EG-25`, `CT-EG-29`, `CT-EG-45`, `CT-EG-48` e `CT-EG-52`) e 7 novos casos (`CT-EG-55` a `CT-EG-61`) voltados a matar mutantes sobreviventes: **61 casos / 87 invocações** (55 PASS / 6 FAIL casos; 80 PASS / 7 FAIL invocações; [relatórios Surefire](relatorios/surefire/) · [XML raiz](relatorios/surefire/TEST-org.openapitools.codegen.examples.ExampleGeneratorJUnitTest.xml)).
- Controle de regressão na suíte upstream: [ExampleGeneratorTest.java](../../modules/openapi-generator/src/test/java/org/openapitools/codegen/ExampleGeneratorTest.java) (**14/14 PASS**). Somando as 3 suítes do grupo sem `bug-conhecido` (106 invocações) e a suíte upstream (14), obtêm-se **120/120 PASS**.

## 4. Técnica estrutural: JaCoCo (item 5)

- [Relatório JaCoCo da classe](relatorios/jacoco/org.openapitools.codegen.examples/ExampleGenerator.html) · [Código-fonte anotado](relatorios/jacoco/org.openapitools.codegen.examples/ExampleGenerator.java.html) · [Índice do pacote](relatorios/jacoco/org.openapitools.codegen.examples/index.html) · [Print](prints/jacoco-hygor.png)
- **Branches (critério todas-arestas, meta ≥ 80%): 92,7% (165/178)** (linha de base E1: 89,4% [177/198]; o HTML do JaCoCo trunca a exibição para `92%`).
- **Instruções:** 99,1% (1140/1150) · **Linhas:** 98,5% (259/263) · **Métodos:** 100% (30/30) · **Complexidade ciclomática:** 107/119 cobertas.

## 5. Técnica baseada em defeitos: PIT (item 5)

- [Relatório PIT (depois)](relatorios/pit/index.html) · [Print (depois)](prints/pit-depois-hygor.png) · [**mutantes.md**](mutantes.md) (enquadramento GQM, análise por mutador, mutantes mortos, análise dos 6 vivos e tabela completa dos 166 mutantes)
- Linha de base com a suíte da Entrega 1 sobre a classe original, **89% (138/155)**: [relatório (antes)](relatorios/pit-antes-entrega1/index.html) · [print (antes)](prints/pit-antes-hygor.png)
- Escore final (`DEFAULTS`, excluindo `@Tag("bug-conhecido")` via `pom.xml`, **zero mutantes excluídos do denominador**): **96% (160/166)** (*Test Strength* **99%**, cobertura de linhas PIT **97%** [256/263]), superando com folga a meta de ≥ 80%.
- Os 6 mutantes remanescentes permanecem no denominador e estão classificados individualmente em [mutantes.md](mutantes.md): 2 em ramos de bugs conhecidos (`#25236` e `#25237`), 3 equivalentes/cláusula redundante e 1 guarda defensiva inalcançável via OAS válido.

## 6. SonarQube (item 6)

- Classe refatorada: [ExampleGenerator.java](../../modules/openapi-generator/src/main/java/org/openapitools/codegen/examples/ExampleGenerator.java)
- Antes: [print da linha de base](../sonarqube-linha-de-base/sonar-antes-hygor.png) · [lista de issues](../sonarqube-linha-de-base/sonar-antes-hygor.md) · [reprodução no ambiente local](prints/sonar-antes-hygor-reproducao.png)
- Depois: [print das issues (0 abertas)](prints/sonar-depois-hygor.png) · [print do resumo (Quality Gate Passed)](prints/sonar-depois-hygor-resumo.png)
- [**sonarqube.md**](sonarqube.md): enquadramento GQM, detalhamento das **22 issues corrigidas + 1 justificada (`Accepted` / *Won't Fix*)**, redução da complexidade cognitiva de **159 → 105 (-34%, máximo 12 ≤ 15)**, dívida técnica de **189 min → 0 min** em issues abertas, Reliability **2 → 0**, notas **A / A / A** e prova de regressão sem alteração de comportamento (preservando o contrato público `return null` na linha 64 para `java:S1168` e os defeitos upstream `#25234`–`#25237`).

## 7. ISO/IEC 25010:2023 (item 3)

- [Documento consolidado do grupo (Google Docs)](https://docs.google.com/document/d/1EoKlJUm03CPlC9-stO9VU4FBSBGlmeWKqEbAw8VMkPw/edit): especificação consolidada de atributos de qualidade do OpenAPI Generator (Seção `3` — tabela de responsabilidades e Seção `4.4 Capacidade de interação` preenchidas por Hygor Knust).
- [**iso25010.md**](iso25010.md): especificação completa de **4.4 Capacidade de interação (`Alta`)** — todas as **8 subcaracterísticas** da ISO/IEC 25010:2023 para o OpenAPI Generator v7.25.0 (`java`/`okhttp-gson`, CLI e plugin Maven em Linux):
  - **Operabilidade (`Alta`, `UOp-5-S`)** e **Proteção contra erro do usuário (`Alta`, `UEp-1-G`)**;
  - **Reconhecimento de adequação (`Média`, `UAp-1-G`)**, **Apreensibilidade (`Média`, `ULe-1-G`)**, **Inclusividade (`Média`, `UAc-2-S`)**, **Assistência ao usuário (`Média`, adaptada de `UAc-1-G`)** e **Autodescrição (`Média`, adaptada de `ULe-4-S`)**;
  - **Engajamento do usuário (`Baixa`, medida própria)**.
- Inclui fundamentação de importância e *trade-offs*, distribuição consolidada na Seção 3, alvos verificáveis (*"alvo não é retrato"*) e protocolo objetivo de verificação (ISO/IEC 25040:2024) para todas as 8 subcaracterísticas.

## 8. Selenium / E2E: Kanboard, caso K5 / O5 (item 4)

- [Plano de Teste de Sistema E2E (Google Docs)](https://docs.google.com/document/d/1dm5FWELXDYxUcI4IvE1yIyP1SadpY3IMxrw8R-zx-7A/edit): caso **K5** / objetivo **O5** (seção 5.5) — Ações Automáticas (`\Kanboard\Action\TaskCloseColumn` no evento `task.move.column`, fechar automaticamente uma tarefa ao movê-la para `Done`) no Kanboard `v1.2.58`.
- Módulo e automação: [e2e-kanboard/README.md](e2e-kanboard/README.md) · [pom.xml](e2e-kanboard/pom.xml) · [fixtures-k4.py](e2e-kanboard/fixtures-k4.py) *(os arquivos `fixtures-k4.py`, `execucao-e2e-k4.log` e os métodos `k4*` mantêm o identificador original do código e correspondem ao slot `K5 / O5` no plano E2E)*
- Suíte Selenium 4.37.0 + JUnit 5 com Page Objects (sem asserções nos Page Objects e usando exclusivamente `WebDriverWait` + `ExpectedConditions`, sem `Thread.sleep`):
  - [KanboardTest.java](e2e-kanboard/src/test/java/br/ufrj/cos482/kanboard/KanboardTest.java): 3 casos independentes (`k4ConfigureAutomaticActionViaUi`, `k4MovingTaskToDoneAutomaticallyClosesAndPersists`, `k4MovingControlTaskToWorkInProgressKeepsTaskOpen`)
  - Page Objects: [LoginPage.java](e2e-kanboard/src/test/java/br/ufrj/cos482/kanboard/pages/LoginPage.java) · [AutomaticActionsPage.java](e2e-kanboard/src/test/java/br/ufrj/cos482/kanboard/pages/AutomaticActionsPage.java) · [BoardPage.java](e2e-kanboard/src/test/java/br/ufrj/cos482/kanboard/pages/BoardPage.java) · [TaskDetailPage.java](e2e-kanboard/src/test/java/br/ufrj/cos482/kanboard/pages/TaskDetailPage.java) · [SearchPage.java](e2e-kanboard/src/test/java/br/ufrj/cos482/kanboard/pages/SearchPage.java)
- Resultado: **Aprovado — 3/3 PASS (0 falhas, 0 erros, 15,34 s)**:
  - Relatórios e log: [Surefire XML](e2e-kanboard/evidencias/TEST-br.ufrj.cos482.kanboard.KanboardTest.xml) · [Surefire TXT](e2e-kanboard/evidencias/br.ufrj.cos482.kanboard.KanboardTest.txt) · [log da execução](e2e-kanboard/evidencias/execucao-e2e-k4.log)
  - Capturas de tela: [01 — ação automática configurada](e2e-kanboard/evidencias/01-acao-automatica-configurada.png) · [02 — quadro antes de mover](e2e-kanboard/evidencias/02-board-antes-mover.png) · [03 — tarefa fechada após Done](e2e-kanboard/evidencias/03-tarefa-fechada-apos-done.png) · [04 — tarefa de controle aberta](e2e-kanboard/evidencias/04-tarefa-controle-aberta.png)

## 9. Planos de Teste (Google Docs)

- [Plano de Testes Unitários](https://docs.google.com/document/d/12TpBhrRxffvnhHIDYkpwTcjdIscIndAjV_TxnBPwa4o/edit): caso `U4`, seção 7.4 (`ExampleGenerator` — testes unitários, Mockito, JaCoCo, PIT e SonarQube).
- [Plano de Testes de Integração](https://docs.google.com/document/d/1ieHIPaIk56Njqnr8YGgVIY2dhYIjm-jcy5ipvg6XQQw/edit): seção `7.4` (`ExampleGeneratorIntegrationTest` — estratégia Bottom-up, sem mocks, 11 cenários).
- [Plano de Teste de Sistema E2E: Kanboard](https://docs.google.com/document/d/1dm5FWELXDYxUcI4IvE1yIyP1SadpY3IMxrw8R-zx-7A/edit): caso `K5` / objetivo `O5` nas seções 2.1 e 3 e especificação completa na seção 5.5.
- [Especificação de Atributos de Qualidade — ISO/IEC 25010:2023](https://docs.google.com/document/d/1EoKlJUm03CPlC9-stO9VU4FBSBGlmeWKqEbAw8VMkPw/edit): documento consolidado do grupo (Seção `3` e Seção `4.4 Capacidade de interação`, `Alta`, 8 subcaracterísticas).

## Relatórios e como reproduzir

Os relatórios em [`relatorios/`](relatorios/) e as evidências em [`e2e-kanboard/evidencias/`](e2e-kanboard/evidencias/) são cópias estáticas da execução de 07/12/2026 mantidas no repositório como artefatos da entrega. Cada nova execução grava as saídas em `target/`, ignorado pelo `.gitignore`. Nos arquivos XML do Surefire em [`relatorios/surefire/`](relatorios/surefire/), a contagem do cabeçalho (`tests=`) considera apenas as reexecuções dos testes que falharam (`<rerunFailingTestsCount>2</rerunFailingTestsCount>` no `pom.xml` da raiz, linha 180); o corpo de elementos `<testcase>` nos XMLs lista todas as **116 invocações** executadas (87 JUnit + 18 Mockito + 11 Integração: 106 PASS e 10 FAIL).

```bash
# na raiz do fork (com JDK 17)
./mvnw -pl modules/openapi-generator -am install -DskipTests          # uma vez

# 1. Suítes completas (90 casos / 116 invocações: 106 PASS, 10 FAIL em 9 casos @Tag("bug-conhecido")) + JaCoCo
./mvnw -pl modules/openapi-generator test \
  -Dtest=ExampleGeneratorJUnitTest,ExampleGeneratorMockitoTest,ExampleGeneratorIntegrationTest \
  -Dsurefire.failIfNoSpecifiedTests=false -Dmaven.test.failure.ignore=true
# resultados: modules/openapi-generator/target/surefire-reports/
# JaCoCo:     modules/openapi-generator/target/site/jacoco/org.openapitools.codegen.examples/ExampleGenerator.html

# 2. Suítes excluindo @Tag("bug-conhecido") (106/106 PASS) + suíte oficial TestNG (14/14 PASS) = 120/120 PASS
./mvnw -pl modules/openapi-generator test \
  -Dtest=ExampleGeneratorJUnitTest,ExampleGeneratorMockitoTest,ExampleGeneratorIntegrationTest \
  -Dgroups='!bug-conhecido' -Dsurefire.rerunFailingTestsCount=0 -Dsurefire.failIfNoSpecifiedTests=false
./mvnw -pl modules/openapi-generator test \
  -Dtest=ExampleGeneratorTest -Dsurefire.failIfNoSpecifiedTests=false
```

```bash
# 3. PIT (sem os testes @Tag("bug-conhecido"), excluídos no pom.xml do módulo)
./mvnw -pl modules/openapi-generator test-compile org.pitest:pitest-maven:mutationCoverage \
  -DtargetClasses=org.openapitools.codegen.examples.ExampleGenerator \
  -DtargetTests=org.openapitools.codegen.examples.ExampleGeneratorJUnitTest,org.openapitools.codegen.examples.ExampleGeneratorMockitoTest,org.openapitools.codegen.examples.ExampleGeneratorIntegrationTest
# relatório: modules/openapi-generator/target/pit-reports/index.html

# 4. SonarQube (servidor local Community Build 26.12.0.136340 em http://localhost:9000, perfil Sonar way comprehensive)
./mvnw -f modules/openapi-generator/pom.xml test org.sonarsource.scanner.maven:sonar-maven-plugin:5.1.0.4751:sonar \
  -Dtest=ExampleGeneratorJUnitTest,ExampleGeneratorMockitoTest,ExampleGeneratorIntegrationTest \
  -Dsurefire.failIfNoSpecifiedTests=false -Dmaven.test.failure.ignore=true \
  -Dsonar.host.url=http://localhost:9000 -Dsonar.token=<TOKEN> -Dsonar.projectKey=cos482-hygor \
  "-Dsonar.inclusions=**/examples/ExampleGenerator.java" "-Dsonar.test.exclusions=**/*" \
  -Dsonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml
```

```bash
# 5. E2E K5 / O5 no Kanboard v1.2.58 (a partir de entrega2/hygor/e2e-kanboard; requer Docker, Python 3, JDK 17 e Chrome/Firefox)
python3 fixtures-k4.py
../../../mvnw -f pom.xml -Dbrowser=chrome -Dscreenshots.dir=evidencias test
docker stop cos482-kanboard
```

## Transparência e uso de ferramentas de apoio

Conforme as orientações da Aula 1 da disciplina sobre integridade acadêmica e transparência, ferramentas de apoio baseadas em IA foram utilizadas de forma auxiliar na organização de documentação, revisão redacional, verificação de aderência normativa (ISO/IEC 25010:2023 e 25023:2016) e elaboração inicial de estruturas de teste. Todas as decisões técnicas, oráculos, refatorações em `ExampleGenerator.java`, classificações de mutantes, alvos numéricos de qualidade, execuções de Maven/JaCoCo/PIT/SonarQube/Selenium e validações dos relatórios e evidências foram revisados, executados e assumidos integralmente pelo autor.
