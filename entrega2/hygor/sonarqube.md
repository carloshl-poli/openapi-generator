# SonarQube: `ExampleGenerator` (Hygor)

## Objetivo da análise (GQM)

- **Meta (Goal):** Analisar a classe `org.openapitools.codegen.examples.ExampleGenerator` com o propósito de **reduzir a dívida técnica de manutenibilidade e confiabilidade** com respeito aos **code smells e à complexidade cognitiva** do ponto de vista da **equipe de desenvolvimento/manutenção** no contexto do **OpenAPI Generator v7.25.0 (COS482 — Entrega 2)**.
- **Questões (Questions):**
  - **Q1:** Quais issues de análise estática (especialmente métodos com complexidade cognitiva acima do limite de 15 e dívida autoadmitida) aumentam o custo de manutenção de `ExampleGenerator`?
  - **Q2:** A refatoração elimina essas issues e reduz o esforço estimado de remediação (SQALE) **sem alterar o comportamento funcional** da classe (inclusive preservando contratos públicos e os defeitos conhecidos `#25234`–`#25237`, dado que dívida técnica ≠ defeito)?
- **Métricas (Metrics):** número de issues abertas e aceitas (*Won't Fix*) no perfil *Sonar way comprehensive*, complexidade cognitiva da classe e por método, dívida técnica (`sqale_index`), razão de dívida (`sqale_debt_ratio`), notas SQALE (Manutenibilidade/Confiabilidade/Segurança) e resultado da regressão das suítes de teste.

## Ambiente

- **Servidor:** SonarQube Community Build 26.12.0.136340 (local, Docker `sonarqube:community`), mesma versão da linha de base do grupo
- **Scanner:** `sonar-maven-plugin` 5.1.0.4751
- **Perfil de regras Java:** *Sonar way comprehensive* (608 regras; definido como padrão no servidor, pois o *Sonar way core* não aponta issues nessas classes)
- **Escopo:** `sonar.inclusions=**/examples/ExampleGenerator.java`, com a cobertura JaCoCo importada de `target/site/jacoco/jacoco.xml`
- **Data:** 07/12/2026

Comando usado (a partir da raiz do fork, com JDK 17):

```bash
./mvnw -f modules/openapi-generator/pom.xml test org.sonarsource.scanner.maven:sonar-maven-plugin:5.1.0.4751:sonar \
  -Dtest=ExampleGeneratorJUnitTest \
  -Dsurefire.failIfNoSpecifiedTests=false -Dmaven.test.failure.ignore=true \
  -Dsonar.host.url=http://localhost:9000 -Dsonar.token=<TOKEN> -Dsonar.projectKey=cos482-hygor \
  "-Dsonar.projectName=COS482 Hygor - ExampleGenerator (depois)" \
  "-Dsonar.inclusions=**/examples/ExampleGenerator.java" "-Dsonar.test.exclusions=**/*" \
  -Dsonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml
```

## Antes e depois

| Indicador / Métrica | Antes (original em `main`) | Depois (refatorada) |
|---|---|---|
| Prints | [linha de base do grupo](../sonarqube-linha-de-base/sonar-antes-hygor.png) · [reprodução local](prints/sonar-antes-hygor-reproducao.png) | [issues](prints/sonar-depois-hygor.png) · [resumo](prints/sonar-depois-hygor-resumo.png) |
| Issues abertas (`violations`) | **23** ([lista completa](../sonarqube-linha-de-base/sonar-antes-hygor.md): 3 High, 11 Medium, 6 Low, 5 Info) | **0** abertas (22 corrigidas no código + 1 aceita como *Won't Fix*) |
| Issues aceitas (*Accepted / Won't Fix*) | 0 | **1** (`java:S1168`, linha 64 — contrato público `return null`) |
| Issues de confiabilidade (*Reliability*) | 2 (Low) | **0** |
| Complexidade cognitiva da classe | **159** (3 métodos acima de 15: 24, 30 e 47) | **105** (-34%; **nenhum método acima do limite de 15**, máximo = 12) |
| Dívida técnica (`sqale_index`) | **189 min (3h 9min)** | **0 min** em issues abertas (30 min na issue aceita `S1168`) |
| Razão de dívida (`sqale_debt_ratio`) | **1,7%** | **0,0%** em issues abertas (0,3% antes do aceite) |
| Notas (Manut. / Conf. / Seg.) | A / A / A | **A / A / A** |
| Quality Gate | Passed | **Passed** |
| Cobertura (JaCoCo no Sonar, suíte E1) | 93,5% geral (96,6% linhas / 89,4% desvios) | **94,8% geral (97,3% linhas / 91,0% desvios)** |
| Linhas de código (`ncloc`) | 369 | 397 |

Antes da refatoração, a versão original da classe (`main`) foi analisada no mesmo servidor local (`cos482-hygor-antes`), reproduzindo exatamente as mesmas **23 issues** e **3h 9min** de esforço da linha de base do grupo (`entrega2/sonarqube-linha-de-base/sonar-antes-hygor.md`), garantindo comparabilidade direta entre o antes e o depois.

## O que mudou e por quê (22 issues corrigidas + 1 justificada)

| Grupo / Regra | Linhas (antes) | Qtd. | Severidade | O que mudou e impacto na manutenibilidade (juros evitados) | Status |
|---|---|---|---|---|---|
| `java:S3776` (Complexidade cognitiva > 15) | 102 (CC 24), 147 (CC 30), 228 (CC 47) | 3 | Maintainability: High | **Extração de métodos privados coesos** preservando rigorosamente a ordem de avaliação original. Os blocos duplicados das sobrecargas de `generate(...)` foram extraídos em `resolveMediaTypes`, `isJsonMediaType`, `generateFromExplicitExamples`, `ensureNonEmptyOutput`, `addGeneratedExample`, `addPropertyExampleForMediaType` e `addModelExampleForMediaType`. A cadeia de 14 tipos de `resolvePropertyToExample` (CC 47) foi particionada em dois despachantes sequenciais (`resolvePropertyToExample` [CC 8] e `resolveRemainingPropertyTypes` [CC 7]) delegando cada tipo complexo para um auxiliar dedicado (`resolveExplicitPropertyExample`, `resolveBooleanProperty`, `resolveArrayProperty`, `resolveNumberProperty`, `resolveIntegerProperty`, `resolveMapProperty`, `resolveStringProperty`, `resolveRefProperty`). Isso elimina o aninhamento profundo e a duplicação entre os fluxos de `Schema` e `modelName`, reduzindo o custo cognitivo e o risco de regressão em alterações futuras. | Corrigida (3/3) |
| `java:S9438` (Campo privado nunca reatribuído sem `final`) | 51, 52 | 2 | Reliability: Low, Maintainability: Medium | `openAPI` e `random` passaram a ser `private final`. Torna a imutabilidade da referência explícita ao compilador e a quem mantém a classe, removendo as 2 issues de confiabilidade. | Corrigida (2/2) |
| `java:S116` (Convenção de nome de campo) | 33 | 1 | Maintainability: Low | `LOGGER` passou de `private final Logger` (por instância) para `private static final Logger`, seguindo o padrão SLF4J/Java para constantes de classe e evitando alocar o campo em cada instância. | Corrigida (1/1) |
| `java:S1117` (Variável local ocultando campo) | 63 | 1 | Maintainability: Medium | Variável local `examples` em `generateFromResponseSchema` renomeada para `responseExamples`, eliminando sombreamento do campo protegido `this.examples` e evitando confusão de leitura. | Corrigida (1/1) |
| `java:S1168` (Retornar coleção vazia em vez de `null`) — auxiliares internos | 78, 91 | 2 | Maintainability: Medium | O auxiliar privado `generateFromResponseSchema(Schema, Set)` passou a retornar `Optional<List<Map<String, String>>>` (`Optional.empty()` em vez de `null`), tornando a ausência de resultado explícita no tipo de retorno interno sem alterar a assinatura pública. | Corrigida (2/2) |
| `java:S1168` (Retornar coleção vazia em vez de `null`) — API pública | 65 (agora 64) | 1 | Maintainability: Medium | **Mantido `return null;` (Accepted / Won't Fix).** Alterar o retorno público de `generateFromResponseSchema(String, Schema, Set)` de `null` para lista vazia quebraria o contrato público verificado pela suíte oficial do projeto (`ExampleGeneratorTest#generateFromResponseSchemaWithNoExample`, linha 101: `assertNull(examples)`) e pela suíte do grupo (`ExampleGeneratorJUnitTest`, CT-EG-12). Registrada como *Accepted* com justificativa no SonarQube. | Justificada (*Won't Fix*) |
| `java:S1134` (`FIXME` de reatribuição de parâmetro) | 109, 153 | 2 | Maintainability: Medium | Os dois `FIXME` reclamavam da reatribuição do parâmetro `mediaTypes`. A substituição por `resolveMediaTypes(mediaTypes)` remove a mutação de parâmetro e quita a dívida autoadmitida. | Corrigida (2/2) |
| `java:S1155` (`size() == 0` em vez de `isEmpty()`) | 139, 191, 220 | 3 | Maintainability: Low | Centralizado em `ensureNonEmptyOutput(output)` usando `output.isEmpty()`, eliminando as três ocorrências e a repetição do bloco `{output=none}`. | Corrigida (3/3) |
| `java:S2629` e `java:S3457` (Avaliação incondicional e `.toString()` em log) | 235 (x2), 306 | 3 | Maintainability: Medium | Em `resolveExplicitPropertyExample`, o valor já lido `explicitExample` é passado diretamente ao placeholder `{}` de `LOGGER.debug` (sem `property.getExample().toString()`). Em `resolveStringProperty`, `enumValues.get(0)` é guardado em `firstEnum` antes de logar e retornar. Evita chamadas desnecessárias quando o nível `DEBUG` está desligado. | Corrigida (3/3) |
| `java:S1135` (Comentários `TODO` sem dono/prazo) | 35, 90, 214, 276, 383 | 5 | Maintainability: Info | Dívida autoadmitida acumulada desde o código upstream (comentários `TODO` de 7 a 11 anos sem tarefa associada): removidos ou reescritos como comentários descritivos do comportamento atual preservado, sem alterar nenhuma regra de negócio. | Corrigida (5/5) |

## Garantia de que o comportamento não mudou (regressão)

Conforme o princípio da disciplina (*dívida técnica ≠ defeito* e *"refatorar sem teste é reescrever no escuro"*), nenhum dos quatro defeitos upstream documentados na Entrega 1 (`#25234`, `#25235`, `#25236`, `#25237`) foi alterado nesta refatoração. Os seis casos normativos correspondentes (`CT-EG-24`, `CT-EG-25`, `CT-EG-29`, `CT-EG-45`, `CT-EG-48` e `CT-EG-52`) foram marcados com `@Tag("bug-conhecido")` em `ExampleGeneratorJUnitTest` para permitir a execução do PIT mantendo os oráculos originais.

| Suíte | Antes da refatoração | Depois da refatoração |
|---|---|---|
| `ExampleGeneratorTest` (suíte TestNG oficial do projeto) | 14/14 PASS | **14/14 PASS** |
| `ExampleGeneratorJUnitTest` (Entrega 1 completa, 54 casos / 80 invocações) | 73 PASS, 7 FAIL (6 casos: F1–F4) | **73 PASS, 7 FAIL** (exatamente os mesmos casos e mensagens) |
| `ExampleGeneratorJUnitTest` com `-Dgroups=!bug-conhecido` | 73/73 PASS | **73/73 PASS** |

A refatoração foi concluída e verificada **antes** das medições finais de JaCoCo e PIT (com as suítes Mockito e de Integração), conforme o fluxo definido pelo grupo.
