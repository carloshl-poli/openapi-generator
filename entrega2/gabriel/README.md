# Entrega 2: Gabriel Pires (`OpenApiEvaluator`)

Classe sob teste: [`org.openapitools.codegen.validations.oas.OpenApiEvaluator`](../../modules/openapi-generator/src/main/java/org/openapitools/codegen/validations/oas/OpenApiEvaluator.java), método `validate(OpenAPI)`.
Artefatos da Entrega 1: [entrega1/README.md](../../entrega1/README.md#gabriel).
Relatório (Google Docs): [Plano de Teste - Entrega 2](https://docs.google.com/document/d/13QwjhDqpTOLQtDfkIGn0VtTjagNs5IWzORhmHfIQaF8/edit), seção 3.1.

## Antes / depois

| Métrica | Entrega 1 (antes) | Entrega 2 (depois) |
|---|---|---|
| Casos de teste | 28 (JUnit): 26 PASS, 2 FAIL | 53: 31 JUnit + 15 Mockito + 7 Integração; 50 PASS, 3 FAIL (bugs conhecidos #25232 e #25233) |
| Desvios (JaCoCo, classe) | 97,6% (41/42) | **100% (44/44)** |
| Instruções / linhas (JaCoCo, classe) | 98,2% (319/325) / 98,6% (69/70) | 100% (377/377) / 100% (90/90) |
| Mutação (PIT, classe) | 86% (32/37), medido agora com a suíte da Entrega 1 | **100% (45/45)** |
| Issues SonarQube (Sonar way comprehensive) | 3 | **0** |
| Complexidade cognitiva (Sonar) | 36 (`validate`) | 26 na classe, nenhum método acima de 15 |
| Classes de equivalência / valores-limite | não documentados | 26 classes / 14 valores-limite |

## 1. Mockito (item 1)

- [OpenApiEvaluatorMockitoTest.java](../../modules/openapi-generator/src/test/java/org/openapitools/codegen/validations/oas/OpenApiEvaluatorMockitoTest.java): 15 casos (M01 a M15), **15/15 PASS** ([relatório Surefire](relatorios/surefire/TEST-org.openapitools.codegen.validations.oas.OpenApiEvaluatorMockitoTest.xml)).
- Mocks de `RuleConfiguration`, `OpenAPI`, `Components`, `PathItem`, `Operation` e `Tag`, com `when(...)` e `verify(...)` (inclusive `never()`, `times(n)` e `InOrder`). Cada teste tem um comentário dizendo **o que foi isolado e por quê**, e o Javadoc da classe explica a limitação (`ModelUtils` estático e validadores criados com `new`).

## 2. Integração (item 2)

- [OpenApiEvaluatorIntegrationTest.java](../../modules/openapi-generator/src/test/java/org/openapitools/codegen/validations/oas/OpenApiEvaluatorIntegrationTest.java): 7 cenários **sem mocks**: swagger-parser real, lendo os YAML do caso manual da Entrega 1 ([entradas](../../entrega1/gabriel/testes-manuais/entradas/)), mais `RuleConfiguration` real e `OpenApiEvaluator`, no mesmo fluxo do comando `validate` da CLI.
- Resultado: **6 PASS e 1 FAIL** (I04, tag `bug-conhecido`, #25232). O FAIL reproduz o passo 4 do CTM-OE-01 ([relatório Surefire](relatorios/surefire/TEST-org.openapitools.codegen.validations.oas.OpenApiEvaluatorIntegrationTest.xml)).

## 3. Técnica funcional (item 5)

- [Planilha de oráculos, classes de equivalência, valores-limite e matriz](planilha-oraculos-matriz-OpenApiEvaluator.xlsx):
  - aba **"Classes e limites"**: 26 classes de equivalência e 14 valores-limite, com os casos que cobrem cada uma;
  - aba **"Oráculos"**: regras R01 a R14 (R13 e R14 são novas);
  - aba **"Matriz de casos"**: 53 casos, com colunas novas de suíte e tag;
  - aba **"Resumo"**: métricas de execução, JaCoCo, PIT e Sonar.
- [OpenApiEvaluatorJUnitTest.java](../../modules/openapi-generator/src/test/java/org/openapitools/codegen/validations/oas/OpenApiEvaluatorJUnitTest.java): suíte da Entrega 1 com `@Tag("bug-conhecido")` em ct07 e ct14, mais os casos CT-OE-29 a CT-OE-31 ([relatório Surefire](relatorios/surefire/TEST-org.openapitools.codegen.validations.oas.OpenApiEvaluatorJUnitTest.xml)).

## 4. Técnica estrutural: JaCoCo (item 5)

- [Relatório JaCoCo da classe](relatorios/jacoco/org.openapitools.codegen.validations.oas/OpenApiEvaluator.html) · [Print](prints/jacoco-gabriel.png)
- Branches: **100% (44/44)**, acima do critério de ≥ 80% (todas-arestas).
- O único desvio que faltava na Entrega 1 (`op == null`, que o `PathItem` real nunca produz) foi coberto pelo M11, com um `PathItem` mockado.

## 5. Técnica baseada em defeitos: PIT (item 5)

- [Relatório PIT](relatorios/pit/index.html) · [Print](prints/pit-gabriel.png) · [**mutantes.md**](mutantes.md) (sobreviventes e tabela completa)
- Linha de base com a suíte da Entrega 1, 86% (32/37): [relatório](relatorios/pit-antes-entrega1/index.html) · [print](prints/pit-antes-entrega1.png)
- Escore: **100% (45/45)**, acima do critério de ≥ 80%. Os 5 mutantes vivos da linha de base (2 sobreviventes e 3 sem cobertura) foram mortos por testes novos (M05, M14, CT-OE-29 a 31). Nenhum precisou ser justificado como equivalente.

## 6. SonarQube (item 6)

- Antes: [print da linha de base](../sonarqube-linha-de-base/sonar-antes-gabriel.png) · [lista de issues](../sonarqube-linha-de-base/sonar-antes-gabriel.md) · [reprodução no meu ambiente](prints/sonar-antes-gabriel-reproducao.png)
- Depois: [print das issues (0)](prints/sonar-depois-gabriel.png) · [print do resumo (Quality Gate Passed, cobertura 100%)](prints/sonar-depois-gabriel-resumo.png)
- [**sonarqube.md**](sonarqube.md): o que foi corrigido (3 de 3), como, e a prova de que o comportamento não mudou.

## 7. ISO/IEC 25010 (item 3)

- [Plano de Teste - Entrega 2 (Google Docs)](https://docs.google.com/document/d/13QwjhDqpTOLQtDfkIGn0VtTjagNs5IWzORhmHfIQaF8/edit), seção 6: **Segurança** (confidencialidade, integridade, não repúdio, responsabilização, autenticidade, resistência) e **Compatibilidade** (coexistência, interoperabilidade), com nível de 1 a 5, justificativa e critério verificável. Contribuição para o documento ISO consolidado do grupo (link a adicionar).

## 8. Selenium / E2E: Kanboard, caso K2 (item 4)

- [Plano de Teste de Sistema E2E (Google Docs)](https://docs.google.com/document/d/1dm5FWELXDYxUcI4IvE1yIyP1SadpY3IMxrw8R-zx-7A/edit): seção 5.2 (objetivo O2, critério, requisitos R1 a R7, ambiente, pré-condições, procedimento e critérios)
- [KanboardTest.java](e2e-kanboard/src/test/java/br/ufrj/cos482/kanboard/KanboardTest.java) (método `k2AdvancedSearchFiltersByStatusAndAssignee`) · [pom.xml](e2e-kanboard/pom.xml) · [fixtures-k2.py](e2e-kanboard/fixtures-k2.py)
- Resultado: **Aprovado** · [log da execução](e2e-kanboard/evidencias/execucao-k2.log) · [relatório Surefire](e2e-kanboard/evidencias/TEST-br.ufrj.cos482.kanboard.KanboardTest.xml) · [print do passo 6](e2e-kanboard/evidencias/k2-passo6-busca.png)

## 9. Plano de Teste

- [Plano de Teste - Entrega 2 (Google Docs)](https://docs.google.com/document/d/13QwjhDqpTOLQtDfkIGn0VtTjagNs5IWzORhmHfIQaF8/edit): minha seção do Plano de Teste atualizado (Mockito, integração, JaCoCo, PIT, SonarQube e Selenium), com os prints, seções 1 a 6 e anexo A.

## Relatórios e como reproduzir

Os relatórios em [`relatorios/`](relatorios/) e as evidências em [`e2e-kanboard/evidencias/`](e2e-kanboard/evidencias/) são cópias da execução de 07/12/2026, guardadas aqui porque são artefatos da entrega. Cada nova execução gera os relatórios em `target/`, que o `.gitignore` ignora ([print](prints/gitignore-relatorios.png)). Nos XML do Surefire, a contagem do cabeçalho (`tests=`) considera só as reexecuções dos testes que falharam (`rerunFailingTestsCount=2` no pom da raiz); a lista de `<testcase>` traz todos os casos (31, 15 e 7).

```bash
# na raiz do fork
./mvnw -pl modules/openapi-generator -am install -DskipTests          # uma vez
./mvnw -pl modules/openapi-generator test \
  -Dtest=OpenApiEvaluatorJUnitTest,OpenApiEvaluatorMockitoTest,OpenApiEvaluatorIntegrationTest \
  -Dsurefire.failIfNoSpecifiedTests=false -Dmaven.test.failure.ignore=true   # suítes + JaCoCo
# resultados: modules/openapi-generator/target/surefire-reports/
# JaCoCo:     modules/openapi-generator/target/site/jacoco/index.html
```

```bash
# PIT (sem os testes @Tag("bug-conhecido"), que o pom exclui)
./mvnw -pl modules/openapi-generator test-compile org.pitest:pitest-maven:mutationCoverage \
  -DtargetClasses=org.openapitools.codegen.validations.oas.OpenApiEvaluator \
  -DtargetTests=org.openapitools.codegen.validations.oas.OpenApiEvaluatorJUnitTest,org.openapitools.codegen.validations.oas.OpenApiEvaluatorMockitoTest,org.openapitools.codegen.validations.oas.OpenApiEvaluatorIntegrationTest
# relatório: modules/openapi-generator/target/pit-reports/index.html

# SonarQube (servidor local em http://localhost:9000)
./mvnw -f modules/openapi-generator/pom.xml test org.sonarsource.scanner.maven:sonar-maven-plugin:5.1.0.4751:sonar \
  -Dtest=OpenApiEvaluatorJUnitTest,OpenApiEvaluatorMockitoTest,OpenApiEvaluatorIntegrationTest \
  -Dsurefire.failIfNoSpecifiedTests=false -Dmaven.test.failure.ignore=true \
  -Dsonar.host.url=http://localhost:9000 -Dsonar.token=<TOKEN> -Dsonar.projectKey=cos482-gabriel \
  "-Dsonar.inclusions=**/validations/oas/OpenApiEvaluator.java" "-Dsonar.test.exclusions=**/*" \
  -Dsonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml
```

```bash
# E2E K2 (em entrega2/gabriel/e2e-kanboard; precisa de Docker, Python 3 e Firefox)
python3 fixtures-k2.py                 # sobe o Kanboard limpo na porta 8090 e cria os dados
mvn -f pom.xml "-Dtest=KanboardTest#k2AdvancedSearchFiltersByStatusAndAssignee" test
docker stop cos482-kanboard
# Firefox via snap: acrescentar -Dfirefox.binary=/snap/firefox/current/usr/lib/firefox/firefox -Dwebdriver.gecko.driver=/snap/bin/geckodriver
```

Detalhes do procedimento: seção 5.2.4 do [Plano de Teste de Sistema E2E](https://docs.google.com/document/d/1dm5FWELXDYxUcI4IvE1yIyP1SadpY3IMxrw8R-zx-7A/edit).

## Transparência e uso de ferramentas de apoio

Ferramentas de apoio baseadas em IA foram usadas de forma auxiliar na organização da documentação, na revisão do texto, na conferência com as normas ISO/IEC 25010:2023 e 25023:2016 e na primeira versão da estrutura dos testes. O autor revisou, executou e assume integralmente:

- as decisões técnicas e os oráculos;
- as refatorações em `OpenApiEvaluator.java`;
- a classificação dos mutantes e as metas numéricas de qualidade;
- as execuções de Maven, JaCoCo, PIT, SonarQube e Selenium;
- a conferência dos relatórios e das evidências.
