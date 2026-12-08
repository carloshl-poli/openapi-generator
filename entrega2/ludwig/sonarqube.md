# SonarQube: `OpenAPINormalizer` (Carlos Bruno)

Arquivo: [`OpenAPINormalizer.java`](../../modules/openapi-generator/src/main/java/org/openapitools/codegen/OpenAPINormalizer.java).

## Ambiente

- **Servidor:** SonarQube Community Build 26.12.0.136340 (local, Docker `sonarqube:community`), a mesma versão da linha de base do grupo
- **Scanner:** `sonar-maven-plugin` 5.1.0.4751
- **Perfil de regras Java:** Sonar way comprehensive (definido como padrão; o "Sonar way core" não aponta nenhuma issue nessas classes)
- **Escopo:** `sonar.inclusions=**/codegen/OpenAPINormalizer.java`, com a cobertura JaCoCo das três suítes
- **Data:** 07/12/2026

Comando usado (a partir da raiz do fork; o scanner não aceita `-pl`, por isso `-f`):

```bash
./mvnw -f modules/openapi-generator/pom.xml test org.sonarsource.scanner.maven:sonar-maven-plugin:5.1.0.4751:sonar \
  -Djacoco.append=false \
  -Dtest=OpenAPINormalizerJUnitTest,OpenAPINormalizerMockitoTest,OpenAPINormalizerIntegrationTest \
  -Dsurefire.failIfNoSpecifiedTests=false -Dmaven.test.failure.ignore=true \
  -Dsonar.host.url=http://localhost:9000 -Dsonar.token=<TOKEN> -Dsonar.projectKey=cos482-ludwig \
  "-Dsonar.inclusions=**/codegen/OpenAPINormalizer.java" "-Dsonar.test.exclusions=**/*" \
  -Dsonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml
```

## Antes

- [Print da linha de base](../sonarqube-linha-de-base/sonar-antes-ludwig.png) · [lista das 122 issues](../sonarqube-linha-de-base/sonar-antes-ludwig.md) (análise de 06/12/2026, projeto `cos482-grupo-linha-de-base`).
- **122 issues**: 16 de severidade alta, 40 média, 65 baixa e 1 informativa. Todas são de manutenibilidade; duas (S9438) também afetam a confiabilidade.
- **Reprodução no meu ambiente:** antes de comparar, analisei a versão original da classe (`origin/main`) no meu servidor, no projeto `cos482-ludwig-antes` ([print](prints/sonar-antes-ludwig-reproducao.png)). Deu as mesmas **122 issues**, e a lista de regra + linha é idêntica à da linha de base. Isso mostra que o antes e o depois são comparáveis. (O facet de severidade da tela mostra 67 "Low" porque conta os impactos: as duas S9438 têm um impacto baixo de confiabilidade além do médio de manutenibilidade.)

## O que foi corrigido

Corrigidas **119 de 122**. As 3 restantes (S1172) estão justificadas na seção seguinte. As correções seguiram a ordem pedida: primeiro as de severidade alta e média, depois as de baixa.

### Severidade alta (16 de 16)

| Regra | Qtd. | Onde | Correção |
|---|---|---|---|
| S3776 complexidade cognitiva | 11 | `processRules` (34), `cleanupSecuritySchemeReferences` (24), `cleanupPathItemSecuritySchemes` (16), `normalizeComponentsSchemas` (16), `fixSelfReferenceSchema` (19), `normalizeSchema` (41), `processUseAllOfRefAsParent` (18), `processReplaceOneOfByMapping` (18), `findProperty` (23), `processNormalize31Spec` (34), `normalizeExclusiveMinMax31` (18) | Cada método foi quebrado em métodos privados menores, com a mesma sequência de chamadas. Exemplos: `processRules` virou uma leitura por regra (`processSetContainerToNullableRule`, `processSetPrimitiveTypesToNullableRule`, ...); `normalizeSchema` passou a delegar para `normalizeSchemaByKind` e `normalizeComposedSchema`; `normalizeExclusiveMinMax31` foi separado em `normalizeExclusiveMinimum31` e `normalizeExclusiveMaximum31`. |
| S1192 literal repetido | 4 | `"string"`, `"integer"`, `"number"`, `"boolean"` | Constantes `TYPE_STRING`, `TYPE_INTEGER`, `TYPE_NUMBER` e `TYPE_BOOLEAN`. |
| S2696 campo estático alterado por método de instância | 1 | `ModelUtils.looseNullDefinitions = true` em `processRules` | A atribuição foi movida para o método estático `enableLooseNullDefinitions()`. O efeito global continua o mesmo, porque o flag é do `ModelUtils` e não do normalizador. |

### Severidade média (37 de 40)

| Regra | Qtd. | Correção |
|---|---|---|
| S1066 `if` aninhado que pode ser unido | 7 | Condições unidas com `&&` (`normalizeComponentsSchemas`, `fixSelfReferenceSchema` ×2, `clearOneOf`, `findProperty`, `ensureInheritanceForDiscriminatorMappings`, `processNormalizeOtherThanObjectWithProperties`). |
| S112 `RuntimeException` genérica | 7 | Trocada por `IllegalArgumentException`, mantendo a mesma mensagem. Uma das 7 (`"Unknown schema type found in normalizer"`) ficava num ramo inalcançável de `normalizeSchema`: o `else if (schema instanceof Schema)` anterior é sempre verdadeiro para um `Schema` não nulo. O ramo foi removido. |
| S2629 argumento de log calculado sempre | 5 | Concatenação trocada por placeholders `{}` (`processReplaceOneOfByMapping`, `findProperty`), e chamadas como argumento (`inputRules.get(...)`, `String.valueOf(type)`) trocadas por variáveis já calculadas (`processRules`, `processNormalize31Spec`). |
| S1117 variável local esconde campo | 4 | Em `Filter.hasPathStarting`, `hasTag`, `hasOperationId` e `hasMethod`, as variáveis locais tinham o mesmo nome dos campos do filtro. Foram renomeadas (`pathFilters`, `tags`, `operationIds`, `methods`). |
| S1871 ramos com o mesmo código | 3 | Em `processSetPrimitiveTypesToNullable`, os quatro ramos que chamavam `setNullable` viraram uma só condição com `\|\|`. |
| S9438 campo privado que pode ser `final` | 2 | `rules` e `anyTypeTreeSet` agora são `final`. |
| S2864 iterar `keySet` e buscar o valor | 2 | `normalizeContent` e `normalizeHeaders` iteram direto sobre os valores do mapa. |
| S5413 `remove(i)` dentro de laço indexado | 2 | `fixSelfReferenceSchema` passou a usar `removeIf`. **Esta correção muda um resultado, de propósito:** com dois itens autorreferentes seguidos no `oneOf`/`anyOf`, o código original pulava o segundo (o índice avançava depois da remoção) e ele continuava na spec. Ver DEF-03 na planilha e o caso CT-NO-124. |
| S125 código comentado | 2 | Removido (`normalizeSchema` e `processNormalize31Spec`). |
| S3457 concatenação em string de formato | 2 | Placeholders `{}` do SLF4J. |
| S9355 comentário com tag Javadoc sem `/**` | 1 | Comentário de `removeUnsupportedSchemasFromAllOf` convertido para Javadoc. |
| S1172 parâmetro não usado | 3 | **Não corrigida.** Ver abaixo. |

### Severidade baixa e informativa (66 de 66)

| Regra | Qtd. | Correção |
|---|---|---|
| S116 nome de campo fora do padrão e S1170 campo `final` que deveria ser `static` | 26 + 26 | Os 26 nomes de regra (`ENABLE_ALL`, `DISABLE_ALL`, `REF_AS_PARENT_IN_ALLOF`, ...) eram campos de instância `final String`. Viraram `static final`, o que resolve as duas regras de uma vez sem mudar o nome nem o valor. A visibilidade (pacote) foi mantida. |
| S3626 `continue` redundante / S135 vários `continue` no laço | 2 + 1 | Laço de `normalizeContent` reescrito com uma condição só. |
| S1126 `if/else` que devolve booleano | 2 | `return` direto da expressão (`isSelfReference`, `skipNormalization`). |
| S1155 `size() > 0` / `size() == 0` | 2 | `isEmpty()`. |
| S1905 cast desnecessário | 2 | Removido em `processSimplifyAnyOfStringAndEnumString`. |
| S4201 `null` checado antes de `instanceof` | 1 | Checagem removida (`fixSelfReferenceSchema`). |
| S1659 várias variáveis na mesma declaração | 1 | Uma declaração por linha. |
| S1124 ordem dos modificadores | 1 | `protected abstract static class BaseFilter`. |
| S1612 lambda que pode ser referência de método | 1 | `path::startsWith`. |
| S1135 TODO (info) | 1 | O TODO de `processUseAllOfRefAsParent` ("need to check for requestBodies?") saiu na extração de `markReferencedSchemaAsParent`. A dúvida não se aplica: a regra só lê `components/schemas`. |

## O que foi justificado (3 issues)

**S1172, parâmetro `visitedSchemas` não usado** em `normalizeBooleanSchema`, `normalizeIntegerSchema` e `normalizeProperties` (média).
Os três métodos são `protected`, e a classe foi feita para ser estendida: a regra `NORMALIZER_CLASS` carrega uma subclasse do usuário, e a documentação (docs/customization.md) recomenda sobrescrever esses métodos. Remover o parâmetro muda a assinatura e quebra, sem aviso de compilação, toda subclasse que tenha `@Override` nesses métodos. O parâmetro também mantém o mesmo contrato dos outros métodos `normalize*`, que usam `visitedSchemas` para evitar ciclos. A issue fica aberta como decisão de design (marcar como "Won't fix" no SonarQube).

## Prova de que o comportamento não mudou

1. **Antes da refatoração**, no código original: 117/117 testes passando (suíte do projeto `OpenAPINormalizerTest`, 70 casos, mais a suíte da Entrega 1, 47 casos).
2. **Depois da refatoração**: as mesmas suítes passam, e ainda o `DefaultCodegenTest` (167 casos, que usa o normalizador em quase todos). Total de 291/291 na época. A suíte final desta entrega (JUnit, Mockito e integração) também passa, exceto os 2 casos `@Tag("bug-conhecido")`.
3. **Execução diferencial**: a suíte nova inteira (237 testes na época) foi rodada contra uma cópia do código **original**. Só 4 casos tiveram resultado diferente do código refatorado, e os 4 são esperados:
   - CT-NO-52 e CT-NO-93 falham nas duas versões (defeitos DEF-01 e DEF-02, que já existiam);
   - CT-NO-124 falha só no original, que mantém o segundo item autorreferente (correção S5413, DEF-03);
   - CT-NO-97 falha só no original, que lança `RuntimeException` onde agora sai `IllegalArgumentException` (S112, mesma mensagem).

## Depois

- [Print das issues](prints/sonar-depois-ludwig.png) · [print do resumo](prints/sonar-depois-ludwig-resumo.png) (projeto `cos482-ludwig`, análise de 07/12/2026)

| | Antes | Depois |
|---|---|---|
| Issues | **122** | **3** (S1172, justificadas acima) |
| Severidade alta | 16 | 0 |
| Severidade média | 40 | 3 |
| Severidade baixa / info | 66 | 0 |
| Dívida técnica (`sqale_index`) | 680 min (1d 3h) | 15 min |
| Complexidade cognitiva da classe | 629 | 519, nenhum método acima do limite de 15 (a S3776 não é mais apontada) |
| Notas de manutenibilidade / confiabilidade / segurança | A / A / A | A / A / A |
| Quality Gate | Passed | Passed |
| Cobertura (JaCoCo no Sonar): geral / linhas / desvios | — | 97,5% / 98,8% / 95,6% |

As 3 issues que sobraram são exatamente as previstas: S1172 nas linhas 1268, 1273 e 1278 (`normalizeBooleanSchema`, `normalizeIntegerSchema` e `normalizeProperties`). O S2629 em `processReplaceOneOfByMapping`, que eu tinha deixado como ponto a conferir, não foi apontado.
A cobertura de desvios no Sonar (95,6%, 812/849) difere um pouco da do relatório JaCoCo da classe (95,5%, 780/817) porque o Sonar conta o arquivo `.java` inteiro, incluindo as classes internas `BaseFilter`, `Filter` e `SecuritySchemesFilter` (32 desvios, todos cobertos).
