# SonarQube: estado inicial de `ExampleGenerator.java` (Hygor)

- Servidor: SonarQube Community Build 26.12 (local, Docker)
- Perfil de regras: Sonar way comprehensive
- Projeto: `cos482-grupo-linha-de-base` (análise das 5 classes do grupo, 06/12/2026)
- Arquivo: `modules/openapi-generator/src/main/java/org/openapitools/codegen/examples/ExampleGenerator.java`
- Total de issues: **23**

| # | Linha | Regra | Descrição da regra | Severidade (impacto) | Mensagem |
|---|---|---|---|---|---|
| 1 | 33 | `java:S116` |  | Maintainability: Low | Rename this field "LOGGER" to match the regular expression '^[a-z][a-zA-Z0-9]*$'. |
| 2 | 35 | `java:S1135` |  | Maintainability: Info | Complete the task associated to this TODO comment. |
| 3 | 51 | `java:S9438` |  | Reliability: Low, Maintainability: Medium | Make this private field "final", it is never reassigned. |
| 4 | 52 | `java:S9438` |  | Reliability: Low, Maintainability: Medium | Make this private field "final", it is never reassigned. |
| 5 | 63 | `java:S1117` |  | Maintainability: Medium | Rename "examples" which hides the field declared at line 50. |
| 6 | 65 | `java:S1168` |  | Maintainability: Medium | Return an empty collection instead of null. |
| 7 | 78 | `java:S1168` |  | Maintainability: Medium | Return an empty collection instead of null. |
| 8 | 90 | `java:S1135` |  | Maintainability: Info | Complete the task associated to this TODO comment. |
| 9 | 91 | `java:S1168` |  | Maintainability: Medium | Return an empty collection instead of null. |
| 10 | 102 | `java:S3776` |  | Maintainability: High | Refactor this method to reduce its Cognitive Complexity from 24 to the 15 allowed. |
| 11 | 109 | `java:S1134` |  | Maintainability: Medium | Take the required action to fix the issue indicated by this comment. |
| 12 | 139 | `java:S1155` |  | Maintainability: Low | Use isEmpty() to check whether the collection is empty or not. |
| 13 | 147 | `java:S3776` |  | Maintainability: High | Refactor this method to reduce its Cognitive Complexity from 30 to the 15 allowed. |
| 14 | 153 | `java:S1134` |  | Maintainability: Medium | Take the required action to fix the issue indicated by this comment. |
| 15 | 191 | `java:S1155` |  | Maintainability: Low | Use isEmpty() to check whether the collection is empty or not. |
| 16 | 214 | `java:S1135` |  | Maintainability: Info | Complete the task associated to this TODO comment. |
| 17 | 220 | `java:S1155` |  | Maintainability: Low | Use isEmpty() to check whether the collection is empty or not. |
| 18 | 228 | `java:S3776` |  | Maintainability: High | Refactor this method to reduce its Cognitive Complexity from 47 to the 15 allowed. |
| 19 | 235 | `java:S2629` |  | Maintainability: Medium | Invoke method(s) only conditionally. |
| 20 | 235 | `java:S3457` |  | Maintainability: Medium | No need to call "toString()" method as formatting and string conversion is done by the Formatter. |
| 21 | 276 | `java:S1135` |  | Maintainability: Info | Complete the task associated to this TODO comment. |
| 22 | 306 | `java:S2629` |  | Maintainability: Medium | Invoke method(s) only conditionally. |
| 23 | 383 | `java:S1135` |  | Maintainability: Info | Complete the task associated to this TODO comment. |
