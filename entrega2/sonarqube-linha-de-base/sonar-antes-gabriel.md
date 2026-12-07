# SonarQube: estado inicial de `OpenApiEvaluator.java` (Gabriel)

- Servidor: SonarQube Community Build 26.12 (local, Docker)
- Perfil de regras: Sonar way comprehensive
- Projeto: `cos482-grupo-linha-de-base` (análise das 5 classes do grupo, 06/12/2026)
- Arquivo: `modules/openapi-generator/src/main/java/org/openapitools/codegen/validations/oas/OpenApiEvaluator.java`
- Total de issues: **3**

| # | Linha | Regra | Descrição da regra | Severidade (impacto) | Mensagem |
|---|---|---|---|---|---|
| 1 | 19 | `java:S9438` |  | Reliability: Low, Maintainability: Medium | Make this private field "final", it is never reassigned. |
| 2 | 37 | `java:S3776` |  | Maintainability: High | Refactor this method to reduce its Cognitive Complexity from 36 to the 15 allowed. |
| 3 | 136 | `java:S1155` |  | Maintainability: Low | Use isEmpty() to check whether the collection is empty or not. |
