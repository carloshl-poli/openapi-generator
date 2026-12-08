# Inspeção de `IgnoreLineParser` no SonarQube

Em 07/12/2026, a inspeção passou de **9 para 0 ocorrências abertas**. As duas análises usaram SonarQube Community Build 26.12.0.136340, scanner Maven 5.1.0.4751 e o perfil Java **Sonar way comprehensive**. O escopo foi `IgnoreLineParser.java`. A versão anterior veio do commit `2bff8c16bca8` e reproduziu as nove ocorrências da linha de base do grupo. [Relatório da linha de base](../../sonarqube-linha-de-base/sonar-antes-carlos.md) · [Print da linha de base](../../sonarqube-linha-de-base/sonar-antes-carlos.png)

| Medida | Antes | Depois |
|---|---:|---:|
| Ocorrências abertas | 9 | 0 |
| Complexidade cognitiva do arquivo | 54 | 21 |
| Dívida técnica estimada | 266 min | 0 min |

[Captura da reprodução do antes](evidencias/sonarqube-20261207/SonarQube-antes.png) · [Métricas antes](evidencias/sonarqube-20261207/sonar-metricas-antes.json) · [Métricas depois](evidencias/sonarqube-20261207/sonar-metricas-depois.json)

![SonarQube registra zero ocorrências após a refatoração](evidencias/sonarqube-20261207/SonarQube-depois.png)

[Vista do arquivo analisado](evidencias/sonarqube-20261207/SonarQube-escopo-depois.png) · [Escopo da análise](evidencias/sonarqube-20261207/sonar-escopo-depois.json)

## Correções

| Regra | Linha inicial | Correção |
|---|---:|---|
| `S9438` | 39 | Declarar `Token.pattern` como `final`. O construtor é o único ponto de atribuição. |
| `S3776` | 49 | Separar a leitura de prefixos, curingas, escapes e barras em métodos privados. `parse` coordena a leitura e emite o texto acumulado ao final. |
| `S135` | 56 | Substituir o `for` com vários `continue` por um `while` com uma etapa de leitura por iteração. |
| `S127` | 65 | Encerrar a leitura de um comentário usando o comprimento da linha como próximo índice. |
| `S127` | 80 | Consumir o escape do `#` inicial e começar a varredura no terceiro caractere. |
| `S127` | 95 | Retornar o índice após os dois asteriscos em `consumeWildcard`. |
| `S127` | 117 | Retornar o índice após o espaço escapado em `consumeEscape`. |
| `S127` | 121 | Retornar o índice após a exclamação escapada em `consumeEscape`. |
| `S127` | 135 | Retornar o índice após a barra adicional em `consumeSlash`. |

O laço de `parse` atualiza o índice num único ponto. A análise posterior confirmou que as nove ocorrências foram resolvidas. [Código refatorado](../../../modules/openapi-generator/src/main/java/org/openapitools/codegen/ignore/rules/IgnoreLineParser.java) · [Ocorrências antes](evidencias/sonarqube-20261207/sonar-issues-antes.json) · [Ocorrências depois](evidencias/sonarqube-20261207/sonar-issues-depois.json)

## Verificação do comportamento

Os 40 casos do JUnit mantiveram o mesmo resultado individual, com **33 aprovações e sete falhas conhecidas**. Uma comparação adicional de 41.545 entradas produziu sequências idênticas de tokens, valores e exceções nas duas versões. [Log da comparação](evidencias/execucao-20261207-refatoracao/comparacao-funcional.log) · [Resultados unitários](README.md#5-resultados-e-análise)

| Medição | Antes | Depois | Meta |
|---|---:|---:|---:|
| Cobertura de desvios da classe (JaCoCo) | 94% (47/50) | 92% (38/41) | ≥ 80% |
| Escore de mutação (PIT) | 96% (43/45) | 92% (47/51) | ≥ 80% |

O GFC e a rastreabilidade estrutural foram atualizados para os métodos da versão refatorada. O escore posterior do PIT inclui nove timeouts, conforme detalhado no relatório de resultados. [GFC refatorado](gfc-parse-refatorado.svg) · [JaCoCo depois](evidencias/execucao-20261207-refatoracao/JaCoCo.png) · [PIT depois](evidencias/execucao-20261207-refatoracao/PIT.png)

## Reprodução da inspeção

Em uma cópia compilada de cada versão, associe o perfil **Sonar way comprehensive** ao projeto correspondente. Configure `SONAR_HOST_URL` e `SONAR_TOKEN` e execute na raiz da cópia, com JDK 21 e `projeto` definido como `cos482-u1-antes` ou `cos482-u1-depois`.

```bash
./mvnw -B -Ddevelocity.enabled=false -f modules/openapi-generator/pom.xml \
  org.sonarsource.scanner.maven:sonar-maven-plugin:5.1.0.4751:sonar \
  "-Dsonar.host.url=$SONAR_HOST_URL" "-Dsonar.projectKey=$projeto" \
  '-Dsonar.inclusions=**/ignore/rules/IgnoreLineParser.java' \
  '-Dsonar.test.exclusions=**/*' -Dsonar.scanner.skipJreProvisioning=true \
  -Dsonar.scm.disabled=true \
  "-Dsonar.coverage.jacoco.xmlReportPaths=$PWD/modules/openapi-generator/target/site/jacoco/jacoco.xml"
```

[Log da análise anterior](evidencias/sonarqube-20261207/sonar-antes.log) · [Log da análise posterior](evidencias/sonarqube-20261207/sonar-depois.log) · [Perfil antes](evidencias/sonarqube-20261207/sonar-perfil-antes.json) · [Perfil depois](evidencias/sonarqube-20261207/sonar-perfil-depois.json)
