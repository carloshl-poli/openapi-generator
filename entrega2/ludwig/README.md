# Entrega 2: Carlos Bruno Barbosa Correia (`OpenAPINormalizer`)

Classe sob teste: [`org.openapitools.codegen.OpenAPINormalizer`](../../modules/openapi-generator/src/main/java/org/openapitools/codegen/OpenAPINormalizer.java): `normalize()` e as regras de normalização (classe inteira, com os filtros `BaseFilter`, `Filter` e `SecuritySchemesFilter`).
Artefatos da Entrega 1: [entrega1/README.md](../../entrega1/README.md#carlos-bruno).
Plano de testes unitários (Google Docs): [Plano de Testes Unitarios OpenAPI generator](https://docs.google.com/document/d/12TpBhrRxffvnhHIDYkpwTcjdIscIndAjV_TxnBPwa4o/edit), seção 7.6 (U6).

## Antes / depois

| Métrica | Entrega 1 (antes) | Entrega 2 (depois) |
|---|---|---|
| Casos de teste | 46 casos (47 invocações JUnit): 47 PASS | 275 invocações: 246 JUnit + 22 Mockito + 7 integração; 273 PASS, 2 FAIL (bugs conhecidos DEF-01 e DEF-02, `@Tag("bug-conhecido")`) |
| Desvios (JaCoCo, classe) | 34,6% (283/817) | **95,5% (780/817)** |
| Instruções / linhas (JaCoCo, classe) | 45,4% (2012/4432) / 45,2% (495/1095) | 99,1% (4392/4432) / 99,0% (1084/1095) |
| Mutação (PIT, classe e classes internas) | 25,5% (193/756), medido agora com a suíte da Entrega 1 | **99,9% (755/756)** |
| Issues SonarQube (Sonar way comprehensive) | 122 (16 alta, 40 média, 65 baixa, 1 info) | **3** (S1172, justificadas), confirmado no servidor; dívida técnica 680 → 15 min |
| Classes de equivalência / valores-limite | não documentados | 32 classes / 12 valores-limite |
| Defeitos encontrados | nenhum | 3: DEF-01 (ENABLE_ALL ignorado), DEF-02 (ClassCastException no allOf), DEF-03 (S5413, corrigido) |

Os números de JaCoCo da Entrega 1 são da suíte da E1 rodada sobre a classe atual. O README da E1 registrou 45% das instruções e 35% dos desvios, ou seja, os mesmos valores.

## 1. Mockito (item 1)

- [OpenAPINormalizerMockitoTest.java](../../modules/openapi-generator/src/test/java/org/openapitools/codegen/OpenAPINormalizerMockitoTest.java): 22 casos (CT-NM-01 a CT-NM-22), **22/22 PASS** ([relatório Surefire](relatorios/surefire/TEST-org.openapitools.codegen.OpenAPINormalizerMockitoTest.xml)).
- Mocks de `OpenAPI`, `Components`, `PathItem`, `Operation`, `Schema` e `SecurityScheme`, com `when(...)` e `verify(...)` (inclusive `never()`, `times(n)`, `InOrder`, `ArgumentCaptor` e `verifyNoInteractions`). Há também um `spy` do próprio normalizador, usado para conferir a ordem das etapas de `normalize()` e das regras de operação.
- Cada teste tem um comentário dizendo **o que foi isolado e por quê**. O Javadoc da classe explica a limitação: `ModelUtils` e `StringUtils` são estáticos, e o Mockito 4.10 do projeto usa o mock maker por subclasse, que não substitui métodos estáticos.

## 2. Integração (item 2)

- [OpenAPINormalizerIntegrationTest.java](../../modules/openapi-generator/src/test/java/org/openapitools/codegen/OpenAPINormalizerIntegrationTest.java): 7 cenários **sem mocks**. O fluxo é o mesmo da CLI: swagger-parser real lendo a spec do caso manual da Entrega 1 ([spec-normalizer.yaml](../../entrega1/ludwig/testes-manuais/entradas/spec-normalizer.yaml)), `OpenAPINormalizer` com regras reais e geração de código Java com `DefaultGenerator` em diretório temporário.
- Cenários: I01 regras padrão (`Boolean active` em vez de enum), I02 `DISABLE_ALL`, I03 `KEEP_ONLY_FIRST_TAG_IN_OPERATION`, I04 `REMOVE_X_INTERNAL`, I05 `SET_TAGS_FOR_ALL_OPERATIONS`, I06 `FILTER` inválido (falha segura: a geração continua e registra o erro) e I07 só parser + normalizador.
- Resultado: **7/7 PASS** ([relatório Surefire](relatorios/surefire/TEST-org.openapitools.codegen.OpenAPINormalizerIntegrationTest.xml)).

## 3. Técnica funcional: classes de equivalência e valores-limite (item 5)

- [Planilha de oráculos, classes, limites e matriz](planilha-oraculos-matriz-OpenAPINormalizer.xlsx), gerada por [gerar-planilha.py](gerar-planilha.py) a partir da planilha da E1 e do XML do PIT:
  - **Resumo**: métricas de execução, JaCoCo, PIT e Sonar;
  - **CE**: 32 classes de equivalência, cada uma com os casos que a cobrem;
  - **VL**: 12 valores-limite (quantidade de tags 0 a 3, tamanho de oneOf/anyOf 1, 2 e 6, máximos 2^32−1 e 2^64−1, exclusiveMinimum/Maximum menor, igual e maior), cada um com os casos que o cobrem;
  - **Matriz**: as linhas da E1 mais CT-NO-47 a CT-NO-161, CT-NM-01 a 22 e I01 a I07, com os FAIL (bugs conhecidos) destacados;
  - **Regras** (oráculos R00 a R20), **Defeitos** (DEF-01 a DEF-03) e **Mutantes** (vivos da rodada 1 e resultado final).
- [OpenAPINormalizerJUnitTest.java](../../modules/openapi-generator/src/test/java/org/openapitools/codegen/OpenAPINormalizerJUnitTest.java): suíte da Entrega 1 ampliada para CT-NO-01 a CT-NO-161 ([relatório Surefire](relatorios/surefire/)). Os casos CT-NO-52 e CT-NO-93 têm `@Tag("bug-conhecido")` e ficam como FAIL na planilha.

## 4. Técnica estrutural: JaCoCo (item 5)

- [Relatório JaCoCo da classe](relatorios/jacoco/org.openapitools.codegen/OpenAPINormalizer.html) · [Print](prints/jacoco-ludwig.png)
- Desvios: **95,5% (780/817)**, acima do critério de ≥ 80% (todas-arestas). Os casos novos foram derivados dos desvios não cobertos, método a método. O que falta são ramos defensivos que a API pública não alcança (por exemplo, `requirements == null` em `cleanupSecurityRequirements`, já descartado pelos chamadores).

## 5. Técnica baseada em defeitos: PIT (item 5)

- [Relatório PIT](relatorios/pit/index.html) · [Print](prints/pit-ludwig.png) · [**mutantes.md**](mutantes.md) (sobreviventes e como cada um foi tratado)
- Linha de base com a suíte da Entrega 1, 25,5% (193/756): [relatório](relatorios/pit-antes-entrega1/index.html) · [print](prints/pit-antes-entrega1.png)
- Escore final: **99,9% (755/756)**, acima do critério de ≥ 80%. A rodada 1 (suítes JUnit, Mockito e integração, antes dos casos CT-NO-133 a CT-NO-161) deu 86,9% (657/756). Os 99 mutantes vivos dela foram analisados: 98 foram mortos por casos novos e 1 foi justificado como equivalente.

## 6. SonarQube (item 6)

- Antes: [print da linha de base](../sonarqube-linha-de-base/sonar-antes-ludwig.png) · [lista das 122 issues](../sonarqube-linha-de-base/sonar-antes-ludwig.md)
- [**sonarqube.md**](sonarqube.md): o que foi corrigido (119 de 122, todas as de severidade alta), como, as 3 justificadas (S1172, API `protected` para subclasses) e a prova de que o comportamento não mudou (suítes antes/depois e execução diferencial contra o código original).
- Reprodução do antes no meu servidor (122 issues, idênticas à linha de base): [print](prints/sonar-antes-ludwig-reproducao.png)
- Depois: **3 issues** (as S1172 justificadas), Quality Gate Passed: [print das issues](prints/sonar-depois-ludwig.png) · [print do resumo](prints/sonar-depois-ludwig-resumo.png)

## 7. ISO/IEC 25010 (item 3)

- [iso25010.md](iso25010.md): **Confiabilidade** (ausência de falhas, disponibilidade, tolerância a falhas, recuperabilidade) e **Manutenibilidade** (modularidade, reusabilidade, analisabilidade, modificabilidade, testabilidade), com importância Baixa/Média/Alta/Crítica, medida ISO/IEC 25023, nível desejado, justificativa e critério verificável com as evidências desta entrega. É a contribuição para as seções 4.5 e 4.7 do documento ISO consolidado do grupo.

## 8. Selenium / E2E: Kanboard, caso K3 (item 4)

- [Plano de Teste de Sistema E2E (Google Docs)](https://docs.google.com/document/d/1dm5FWELXDYxUcI4IvE1yIyP1SadpY3IMxrw8R-zx-7A/edit): seção 5.3 (caso K3) escrita.
- Automação: [e2e-kanboard/](e2e-kanboard/) ([fixtures-k3.py](e2e-kanboard/fixtures-k3.py), [KanboardTest.java](e2e-kanboard/src/test/java/br/ufrj/cos482/kanboard/KanboardTest.java), método `k3ColumnTaskLimitHighlight`).
- Resultado: **Reprovado** em 1 de 16 verificações ([log](e2e-kanboard/evidencias/execucao-k3.log), [Surefire](e2e-kanboard/evidencias/TEST-br.ufrj.cos482.kanboard.KanboardTest.xml), prints dos 4 passos em [evidencias/](e2e-kanboard/evidencias/)). No valor-limite V2 (3 tarefas, limite 3, contador "(3/3)") a coluna **não** fica vermelha; ela só fica vermelha com 4/3. A documentação diz "When the task limit is reached [...] the background becomes red", mas o template `board/table_tasks.php` usa `column_nb_open_tasks > task_limit` (estritamente maior) desde o commit 219c9338 (2019). As demais verificações passam: V1, V3, V4, criação sem bloqueio acima do limite e persistência após recarregar.
- Execução: `python3 fixtures-k3.py` e `mvn -f pom.xml "-Dtest=KanboardTest#k3ColumnTaskLimitHighlight" test` (com geckodriver local) ou, sem geckodriver, com o Firefox em container: `docker run -d --rm --name cos482-selenium --network host --shm-size 2g selenium/standalone-firefox:4.37.0` e `-Dselenium.remote.url=http://localhost:4444`. Limpeza: `docker stop cos482-kanboard cos482-selenium`.

## 9. Plano de Teste

- [Plano de Testes Unitarios OpenAPI generator (Google Docs)](https://docs.google.com/document/d/12TpBhrRxffvnhHIDYkpwTcjdIscIndAjV_TxnBPwa4o/edit): linha U6 das seções 3 e 5 e seção 7.6 (escopo, base de teste, objetivos O1 a O7, critérios C1 a C4, isolamento com Mockito, metas e artefatos).

## Relatórios e como reproduzir

Os relatórios em [`relatorios/`](relatorios/) são cópias da execução de 07/12/2026, guardadas aqui porque são artefatos da entrega. Cada nova execução gera os relatórios em `target/`, que o `.gitignore` ignora. Nos XML do Surefire, a contagem do cabeçalho (`tests=`) também conta as reexecuções dos 2 testes que falham (`rerunFailingTestsCount=2` no pom da raiz).

Use o JDK 17 (`export JAVA_HOME=/usr/lib/jvm/java-17-openjdk`): com JDK mais novo, o Lombok quebra na compilação.

```bash
# na raiz do fork
./mvnw -pl modules/openapi-generator -am install -DskipTests          # uma vez
./mvnw -pl modules/openapi-generator test -Djacoco.append=false \
  -Dtest=OpenAPINormalizerJUnitTest,OpenAPINormalizerMockitoTest,OpenAPINormalizerIntegrationTest \
  -Dsurefire.failIfNoSpecifiedTests=false -Dmaven.test.failure.ignore=true   # suítes + JaCoCo
# resultados: modules/openapi-generator/target/surefire-reports/
# JaCoCo:     modules/openapi-generator/target/site/jacoco/org.openapitools.codegen/OpenAPINormalizer.html

# PIT (sem os testes @Tag("bug-conhecido"), que o pom exclui)
./mvnw -pl modules/openapi-generator test-compile org.pitest:pitest-maven:mutationCoverage \
  '-DtargetClasses=org.openapitools.codegen.OpenAPINormalizer*' \
  -DtargetTests=org.openapitools.codegen.OpenAPINormalizerJUnitTest,org.openapitools.codegen.OpenAPINormalizerMockitoTest,org.openapitools.codegen.OpenAPINormalizerIntegrationTest
# relatório: modules/openapi-generator/target/pit-reports/index.html

# planilha (precisa de openpyxl)
python3 entrega2/ludwig/gerar-planilha.py
```
