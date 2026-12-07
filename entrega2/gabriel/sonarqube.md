# SonarQube: `OpenApiEvaluator` (Gabriel)

## Ambiente

- **Servidor:** SonarQube Community Build 26.12.0.136340 (local, Docker `sonarqube:community`), a mesma versão da linha de base do grupo
- **Scanner:** `sonar-maven-plugin` 5.1.0.4751
- **Perfil de regras Java:** Sonar way comprehensive (definido como padrão; o "Sonar way core" não aponta nenhuma issue nessas classes)
- **Escopo:** `sonar.inclusions=**/validations/oas/OpenApiEvaluator.java`, com a cobertura JaCoCo das três suítes
- **Data:** 07/12/2026

Comando usado (a partir da raiz do fork; o scanner não aceita `-pl`, por isso `-f`):

```bash
./mvnw -f modules/openapi-generator/pom.xml test org.sonarsource.scanner.maven:sonar-maven-plugin:5.1.0.4751:sonar \
  -Dtest=OpenApiEvaluatorJUnitTest,OpenApiEvaluatorMockitoTest,OpenApiEvaluatorIntegrationTest \
  -Dsurefire.failIfNoSpecifiedTests=false -Dmaven.test.failure.ignore=true \
  -Dsonar.host.url=http://localhost:9000 -Dsonar.token=<TOKEN> -Dsonar.projectKey=cos482-gabriel \
  "-Dsonar.inclusions=**/validations/oas/OpenApiEvaluator.java" "-Dsonar.test.exclusions=**/*" \
  -Dsonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml
```

## Antes e depois

| | Antes | Depois |
|---|---|---|
| Print | [linha de base do grupo](../sonarqube-linha-de-base/sonar-antes-gabriel.png) · [reprodução no meu ambiente](prints/sonar-antes-gabriel-reproducao.png) | [issues](prints/sonar-depois-gabriel.png) · [resumo](prints/sonar-depois-gabriel-resumo.png) |
| Issues | **3** ([lista](../sonarqube-linha-de-base/sonar-antes-gabriel.md)) | **0** |
| Complexidade cognitiva da classe | 36 (toda no método `validate`) | 26, distribuída entre `validate` e 8 métodos privados, nenhum acima do limite de 15 (a S3776 não é mais apontada) |
| Dívida técnica (`sqale_index`) | 30 min | 0 min |
| Notas de manutenibilidade / confiabilidade / segurança | A / A / A | A / A / A |
| Quality Gate | — | Passed |
| Cobertura de linhas / desvios (JaCoCo no Sonar) | — | 100% / 100% |

Antes de corrigir, analisei a versão original da classe (`main`) no meu ambiente (projeto `cos482-gabriel-antes`). A análise encontrou exatamente as mesmas 3 issues da linha de base (linhas 19, 37 e 136), o que mostra que o antes e o depois são comparáveis.

## Issues corrigidas

| # | Linha | Regra | Severidade | Correção | Status |
|---|---|---|---|---|---|
| 1 | 19 | `java:S9438`: *Make this private field "final", it is never reassigned* | Reliability Low, Maintainability Medium | `private final RuleConfiguration ruleConfiguration;` | Corrigida |
| 2 | 37 | `java:S3776`: *Refactor this method to reduce its Cognitive Complexity from 36 to the 15 allowed* | Maintainability High | `validate` virou um roteiro que chama métodos privados, um por bloco de validação: `addUnusedSchemaWarnings`, `validateSchemas`, `addDefaultNotInEnumWarnings` (com o predicado `hasDefaultNotInEnum`), `validateOperations`, `validateComponents`, `validateParameters` e `addDuplicateTagWarning`. Os blocos aninhados viraram cláusulas de guarda (`return` antecipado) | Corrigida |
| 3 | 136 | `java:S1155`: *Use isEmpty() to check whether the collection is empty or not* | Maintainability Low | `duplicated.size() > 0` virou `!duplicated.isEmpty()` | Corrigida |

Nenhuma issue precisou ser justificada.

## Garantia de que o comportamento não mudou

A refatoração mantém a ordem das validações e das consultas à `RuleConfiguration`, porque essa ordem define a ordem dos avisos que a CLI imprime. Também mantém o curto-circuito `isEnableRecommendations() && isEnableDefaultNotInEnumRecommendation()`, escrito agora como guarda `if (!a || !b) return;`.

| Suíte | Antes da refatoração | Depois da refatoração |
|---|---|---|
| `OpenApiEvaluatorJUnitTest` (Entrega 1, 28 casos) | 26 PASS, 2 FAIL (ct07 #25232, ct14 #25233) | 26 PASS, 2 FAIL (os mesmos) |
| `OpenApiEvaluatorTest` (suíte TestNG original do projeto, 10 casos) | 10 PASS | 10 PASS |

Os bugs conhecidos (#25232 e #25233) **não** foram corrigidos, porque a Entrega 2 exige comportamento inalterado. Os testes correspondentes receberam `@Tag("bug-conhecido")`.

A refatoração foi feita **antes** de medir cobertura e mutação, como pede o guia do grupo.
