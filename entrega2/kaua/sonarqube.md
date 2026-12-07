# SonarQube: `MergedSpecBuilder` antes e depois (Kauã)

- **Servidor:** SonarQube Community Build 26.12.0 (local, Docker)
- **Scanner:** `sonar-maven-plugin` 5.1.0.4751
- **Perfil Java:** Sonar way comprehensive, o mesmo da [linha de base](../sonarqube-linha-de-base/README.md)
- **Antes:** projeto `cos482-grupo-linha-de-base`, **20 issues**. Veja [print](../sonarqube-linha-de-base/sonar-antes-kaua.png) e [lista](../sonarqube-linha-de-base/sonar-antes-kaua.md).
- **Depois:** projeto `cos482-kaua`, **0 issues**. Veja os prints [issues](evidencias/sonar-depois-kaua-issues.png) e [resumo](evidencias/sonar-depois-kaua-overview.png).

Comando da análise "depois" (o token é gerado na interface do SonarQube):

```powershell
.\mvnw.cmd -f modules/openapi-generator/pom.xml compile "org.sonarsource.scanner.maven:sonar-maven-plugin:5.1.0.4751:sonar" "-Dsonar.host.url=http://localhost:9000" "-Dsonar.token=<TOKEN>" "-Dsonar.projectKey=cos482-kaua" "-Dsonar.inclusions=**/MergedSpecBuilder.java" "-Dsonar.test.inclusions=**/MergedSpecBuilderJUnitTest.java,**/MergedSpecBuilderMockitoTest.java,**/MergedSpecBuilderIntegrationTest.java" "-Djacoco.skip=true"
```

## Resultado

| Métrica | Antes | Depois |
|---|---|---|
| Issues (todas de manutenibilidade) | 20 | **0** |
| Severidade alta (S1192, S3776) | 6 | 0 |
| Dívida técnica | — | 0 min (rating A) |
| Bugs / vulnerabilidades | 0 / 0 | 0 / 0 |
| Duplicação | — | 0,0% |
| Quality Gate | — | Passed |

## Correções

As linhas citadas são as do código **antes** das correções.

| Regra | Issues | Linhas | Problema | Correção |
|---|---|---|---|---|
| `java:S1192` | 3 | 77, 96 | Literais `".json"` (5×), `".yaml"` (4×) e `"merged spec"` (4×) repetidos | Constantes `JSON_EXTENSION`, `YAML_EXTENSION` e `DEFAULT_MERGED_INFO`, usadas na lista de extensões, nos construtores, no nome do arquivo de saída (novo método `mergedFileName`) e na limpeza da execução anterior |
| `java:S112` | 9 | 171, 182, 288, 528, 536, 545, 642, 716, 809 | `throw new RuntimeException(...)` genérico | Nova exceção `MergedSpecBuilder.SpecMergeException extends RuntimeException`. Ela continua não verificada, então os chamadores (`Generate` da CLI, `CodeGenMojo` e `ValidateMojo` do plugin Maven) compilam e se comportam como antes. Um `catch (RuntimeException)` continua pegando a exceção |
| `java:S3776` | 3 | 419 (`mergeSpecs`, complexidade 34), 621 (`resolveOperationIdConflicts`, 22), 704 (`mergePathItem`, 29) | Complexidade cognitiva acima de 15 | Métodos quebrados por responsabilidade. `mergeSpecs` → `addMergedServers`, `mergeSpecInto`, `mergePaths`, `mergeRootExtensions` e `mergeRootTags`. `resolveOperationIdConflicts` → `ensureUniqueOperationId` e `nextFreeOperationId`. `mergePathItem` → `mergePathOperations`, `mergePathParameters`, `mergePathServers` e `mergePathExtensions` |
| `java:S6353` | 3 | 571 | Regex de versão com `[0-9]` | `(0\|[1-9]\d*)\.(0\|[1-9]\d*)\.(0\|[1-9]\d*)`, que aceita as mesmas strings |
| `java:S108` | 2 | 841, 845 | `catch (IOException ignored) {}` vazio, repetido para `.json` e `.yaml` | Um laço sobre as duas extensões, com comentário no `catch` explicando que a limpeza é *best-effort* (o arquivo é reescrito logo depois) |

Durante a análise "depois", o SonarQube também apontou 2 issues no código de teste (que não
estava na linha de base). As duas foram corrigidas:

- `java:S5976`: CT-MSB-08..11 tinham o mesmo formato e viraram um único `@ParameterizedTest`, com
  os IDs mantidos no nome de cada execução;
- `java:S1612`: `s -> s.getUrl()` virou `Server::getUrl` no teste de integração.

## Garantia de que o comportamento não mudou

A refatoração não alterou nenhuma regra de fusão. Depois das correções rodaram:

| Suíte | Resultado |
|---|---|
| `MergedSpecBuilderTest` (suíte original do projeto, TestNG) | 54 / 54 PASS |
| As 3 suítes do grupo (`-DexcludedGroups=bug-conhecido`) | 76 / 76 PASS |
