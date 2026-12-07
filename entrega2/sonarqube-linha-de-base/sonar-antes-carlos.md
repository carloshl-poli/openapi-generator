# SonarQube: estado inicial de `IgnoreLineParser.java` (Carlos)

- Servidor: SonarQube Community Build 26.12 (local, Docker)
- Perfil de regras: Sonar way comprehensive
- Projeto: `cos482-grupo-linha-de-base` (análise das 5 classes do grupo, 06/12/2026)
- Arquivo: `modules/openapi-generator/src/main/java/org/openapitools/codegen/ignore/rules/IgnoreLineParser.java`
- Total de issues: **9**

| # | Linha | Regra | Descrição da regra | Severidade (impacto) | Mensagem |
|---|---|---|---|---|---|
| 1 | 39 | `java:S9438` |  | Reliability: Low, Maintainability: Medium | Make this private field "final", it is never reassigned. |
| 2 | 49 | `java:S3776` |  | Maintainability: High | Refactor this method to reduce its Cognitive Complexity from 54 to the 15 allowed. |
| 3 | 56 | `java:S135` |  | Maintainability: Low | Reduce the total number of break and continue statements in this loop to use at most one. |
| 4 | 65 | `java:S127` |  | Maintainability: Medium | Refactor the code in order to not assign to this loop counter from within the loop body. |
| 5 | 80 | `java:S127` |  | Maintainability: Medium | Refactor the code in order to not assign to this loop counter from within the loop body. |
| 6 | 95 | `java:S127` |  | Maintainability: Medium | Refactor the code in order to not assign to this loop counter from within the loop body. |
| 7 | 117 | `java:S127` |  | Maintainability: Medium | Refactor the code in order to not assign to this loop counter from within the loop body. |
| 8 | 121 | `java:S127` |  | Maintainability: Medium | Refactor the code in order to not assign to this loop counter from within the loop body. |
| 9 | 135 | `java:S127` |  | Maintainability: Medium | Refactor the code in order to not assign to this loop counter from within the loop body. |
