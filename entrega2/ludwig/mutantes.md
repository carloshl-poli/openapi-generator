# Análise de mutantes (PIT): `OpenAPINormalizer` (Carlos Bruno)

Classes mutadas: `org.openapitools.codegen.OpenAPINormalizer*` (a classe e as internas `BaseFilter`, `Filter` e `SecuritySchemesFilter`).
Suítes: `OpenAPINormalizerJUnitTest`, `OpenAPINormalizerMockitoTest` e `OpenAPINormalizerIntegrationTest`, sem os 2 testes `@Tag("bug-conhecido")`, que o pom exclui do PIT.
Mutadores padrão do PIT 1.15.8 (`DEFAULTS`), com o plugin pitest-junit5 1.2.1. Comando no [README](README.md#relatórios-e-como-reproduzir).

## Resultado

| Execução | Mutantes | Mortos | Sobreviventes | Sem cobertura | Escore |
|---|---|---|---|---|---|
| Linha de base: suíte da Entrega 1 ([relatório](relatorios/pit-antes-entrega1/index.html), [print](prints/pit-antes-entrega1.png)) | 756 | 193 | 122 | 441 | 25,5% |
| Rodada 1: suítes da Entrega 2 até CT-NO-132 | 756 | 657 | 92 | 7 | 86,9% |
| **Final**: com CT-NO-133 a CT-NO-161 ([relatório](relatorios/pit/index.html), [print](prints/pit-ludwig.png)) | 756 | **755** | 0 | 1 | **99,9%** |

A rodada 1 já passava da meta de 80%. Mesmo assim, o item 5 pede que cada sobrevivente seja morto por um teste ou justificado como equivalente. Por isso os 99 mutantes vivos da rodada 1 (92 sobreviventes e 7 sem cobertura) foram analisados um a um:

- **98 foram mortos** por casos novos (CT-NO-133 a CT-NO-161, classes aninhadas `MutantesConfiguracaoELogs` e `MutantesEstruturas`). Cada caso cita no nome a linha do mutante.
- **1 é equivalente** (abaixo). Nenhum teste consegue matá-lo.

## Por que eles sobreviviam

Os 98 mutantes mortos na rodada final se agrupam em poucas fraquezas da suíte da rodada 1:

1. **Metadados copiados não eram conferidos** (36 mutantes). Ao trocar um `oneOf`/`anyOf` de 6 tipos por *any type* (`processSimplifyOneOf`/`processSimplifyAnyOf`), ao mover campos para o novo item do `allOf` (`processRefactorAllOfWithPropertiesOnly`) e ao converter um array 3.1 (`toArraySchema`), os testes olhavam só o tipo resultante. Remover a cópia de `title`, `default`, `examples`, `xml`, `readOnly` etc. passava despercebido. Mortos por CT-NO-154, CT-NO-156 e CT-NO-157, que conferem campo a campo.
2. **Efeitos que só aparecem no log** (24 mutantes). O erro de valor inválido em `SET_CONTAINER_TO_NULLABLE` e `SET_PRIMITIVE_TYPES_TO_NULLABLE`, o DEBUG da fusão de enums e as mensagens dos filtros só mudam o log. Mortos por CT-NO-133, 134, 136 a 138 e 140, que capturam o log com um `ListAppender` do logback e contam as mensagens.
3. **Retorno ignorado** (3 mutantes). `normalizeContent`, `normalizeParameters` e `normalizeHeaders` gravam o schema devolvido pela normalização. Na maioria dos casos, a normalização altera o próprio objeto e devolve a mesma instância, então remover o `setSchema` não mudava nada. CT-NO-142 usa um `oneOf` com um só item, que a normalização troca por **outra** instância.
4. **Campos não preenchidos antes da regra** (4 mutantes). `SET_BEARER_AUTH_FOR_NAME` apaga `bearerFormat`, `openIdConnectUrl`, as extensões e o `$ref`, mas os testes partiam de esquemas sem esses campos. CT-NO-143 preenche todos antes.
5. **Despacho de composições, guardas de regra e filtros vazios** (os 31 restantes). Exemplos: FILTER e SECURITY_SCHEMES_FILTER com só `;` (CT-NO-135), combinações como `allOf` + `oneOf`, `anyOf` + `properties`, `anyOf` de enums com outra composição, `REF_AS_PARENT_IN_ALLOF` via `normalizeSchema`, o limite exclusivo igual ao mínimo com escala diferente (`5.0` e `5`, CT-NO-159) e a classe customizada visível só para o *context classloader* (CT-NO-141, que compila uma subclasse em diretório temporário).

## Mutante equivalente

| Linha | Método | Mutação | Justificativa |
|---|---|---|---|
| 893 | `cleanupSecurityRequirements` | `return requirements` trocado por `return Collections.emptyList()` na guarda `if (requirements == null \|\| schemesToClean == null)` | **Código inalcançável.** O método é `private` e tem só dois chamadores, `cleanupGlobalSecurityRequirements` e `cleanupOperationSecurityRequirements`. Os dois só chamam quando `getSecurity() != null`, e o `schemesToClean` vem de `cleanupSecuritySchemeReferences`, que já retorna quando ele é `null`. Como nenhuma entrada pela API chega à linha 893, a mutação não muda nenhum comportamento observável. A guarda é programação defensiva e foi mantida, porque removê-la seria mudar o código de produção só por causa da métrica. É também o único desvio sem cobertura de `cleanupSecurityRequirements` no JaCoCo. |

Dois mutantes que pareciam equivalentes na análise inicial se mostraram matáveis:

- `skipNormalization` retornando `false` para schema nulo (linha 1229): CT-NO-161 chama o método diretamente.
- A condição negada em `Filter.logIfMatch` (linha 2787): CT-NO-136 conta as mensagens depois de cada chamada, e não só no final.

## Tabela completa: os 99 mutantes vivos da rodada 1

"Final" é o status na execução final. "Morto por" é o teste que o PIT registrou como o primeiro a matar o mutante (campo `killingTest` do `mutations.xml`). Outros testes podem matá-lo também.

| # | Método | Linha | Mutador | Mudança | Rodada 1 | Final | Morto por |
|---|---|---|---|---|---|---|---|
| 1 | `cleanupSecurityRequirements` | 893 | EmptyObjectReturnVals | replaced return value with Collections.emptyList | sem cobertura | NO_COVERAGE | equivalente (ver abaixo) |
| 2 | `hasComposedSchemaWithEnumsBeenSimplified` | 1816 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-140 (`enumSimplificationDebugLog`) |
| 3 | `hasComposedSchemaWithEnumsBeenSimplified` | 1816 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-140 (`enumSimplificationDebugLog`) |
| 4 | `hasComposedSchemaWithEnumsBeenSimplified` | 1817 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-140 (`enumSimplificationDebugLog`) |
| 5 | `hasComposedSchemaWithEnumsBeenSimplified` | 1817 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-140 (`enumSimplificationDebugLog`) |
| 6 | `hasComposedSchemaWithEnumsBeenSimplified` | 1818 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-140 (`enumSimplificationDebugLog`) |
| 7 | `hasComposedSchemaWithEnumsBeenSimplified` | 1818 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-140 (`enumSimplificationDebugLog`) |
| 8 | `hasComposedSchemaWithEnumsBeenSimplified` | 1818 | BooleanTrueReturnVals | replaced boolean return with true | sobrevivente | KILLED | CT-NO-140 (`enumSimplificationDebugLog`) |
| 9 | `isParentReferencedInChild` | 2132 | BooleanTrueReturnVals | replaced boolean return with true | sem cobertura | KILLED | CT-NO-160 (`repeatedInstanceIsNotParentReference`) |
| 10 | `loadNormalizerClass` | 230 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-141 (`normalizerClassFromContextClassLoaderOnly`) |
| 11 | `normalizeAllOf` | 1404 | VoidMethodCall | removed call to org/openapitools/codegen/OpenAPINormalizer::processUseAllOfRefAsParent | sobrevivente | KILLED | CT-NO-149 (`allOfAppliesRefAsParent`) |
| 12 | `normalizeAnyOf` | 1471 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-151 (`anyOfEnumsAndItems`) |
| 13 | `normalizeAnyOf` | 1468 | NullReturnVals | replaced return value with null | sobrevivente | KILLED | CT-NO-151 (`anyOfEnumsAndItems`) |
| 14 | `normalizeBinaryContentSchema31` | 2528 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-158 (`binaryTypeIsWritten`) |
| 15 | `normalizeBinaryContentSchema31` | 2529 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/Schema::setType | sobrevivente | KILLED | CT-NO-158 (`binaryTypeIsWritten`) |
| 16 | `normalizeComponentsResponses` | 967 | VoidMethodCall | removed call to org/openapitools/codegen/OpenAPINormalizer::normalizeResponse | sobrevivente | KILLED | CT-NO-144 (`unreferencedComponentResponse`) |
| 17 | `normalizeComponentsSecuritySchemes` | 729 | VoidMethodCall | removed call to io/swagger/v3/oas/models/security/SecurityScheme::setBearerFormat | sobrevivente | KILLED | CT-NO-143 (`bearerClearsEverything`) |
| 18 | `normalizeComponentsSecuritySchemes` | 731 | VoidMethodCall | removed call to io/swagger/v3/oas/models/security/SecurityScheme::setOpenIdConnectUrl | sobrevivente | KILLED | CT-NO-143 (`bearerClearsEverything`) |
| 19 | `normalizeComponentsSecuritySchemes` | 732 | VoidMethodCall | removed call to io/swagger/v3/oas/models/security/SecurityScheme::setExtensions | sobrevivente | KILLED | CT-NO-143 (`bearerClearsEverything`) |
| 20 | `normalizeComponentsSecuritySchemes` | 733 | VoidMethodCall | removed call to io/swagger/v3/oas/models/security/SecurityScheme::set$ref | sobrevivente | KILLED | CT-NO-143 (`bearerClearsEverything`) |
| 21 | `normalizeComposedSchema` | 1122 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-147 (`composedAnyOfAndPropertiesOnly`) |
| 22 | `normalizeComposedSchema` | 1126 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-147 (`composedAnyOfAndPropertiesOnly`) |
| 23 | `normalizeComposedSchema` | 1127 | VoidMethodCall | removed call to org/openapitools/codegen/OpenAPINormalizer::normalizeProperties | sobrevivente | KILLED | CT-NO-147 (`composedAnyOfAndPropertiesOnly`) |
| 24 | `normalizeComposedSchema` | 1115 | NullReturnVals | replaced return value with null | sem cobertura | KILLED | CT-NO-146 (`allOfPlusOneOf`) |
| 25 | `normalizeContent` | 590 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/MediaType::setSchema | sobrevivente | KILLED | CT-NO-142 (`normalizedSchemaIsStored`) |
| 26 | `normalizeExclusiveMaximum31` | 2611 | ConditionalsBoundary | changed conditional boundary | sobrevivente | KILLED | CT-NO-159 (`exclusiveBoundsKeepScale`) |
| 27 | `normalizeExclusiveMinimum31` | 2593 | ConditionalsBoundary | changed conditional boundary | sobrevivente | KILLED | CT-NO-159 (`exclusiveBoundsKeepScale`) |
| 28 | `normalizeHeaders` | 695 | VoidMethodCall | removed call to io/swagger/v3/oas/models/headers/Header::setSchema | sobrevivente | KILLED | CT-NO-142 (`normalizedSchemaIsStored`) |
| 29 | `normalizeOneOf` | 1441 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-150 (`oneOfDedupAndItems`) |
| 30 | `normalizeOneOf` | 1432 | VoidMethodCall | removed call to org/openapitools/codegen/utils/ModelUtils::deduplicateOneOfSchema | sobrevivente | KILLED | CT-NO-150 (`oneOfDedupAndItems`) |
| 31 | `normalizeParameters` | 638 | VoidMethodCall | removed call to io/swagger/v3/oas/models/parameters/Parameter::setSchema | sobrevivente | KILLED | CT-NO-142 (`normalizedSchemaIsStored`) |
| 32 | `normalizeSchema` | 1051 | VoidMethodCall | removed call to org/openapitools/codegen/OpenAPINormalizer::normalizeBinaryContentSchema31 | sobrevivente | KILLED | CT-NO-145 (`normalizeSchemaCallsEarlyRules`) |
| 33 | `normalizeSchema` | 1059 | VoidMethodCall | removed call to org/openapitools/codegen/OpenAPINormalizer::processNormalizeOtherThanObjectWithProperties | sobrevivente | KILLED | CT-NO-145 (`normalizeSchemaCallsEarlyRules`) |
| 34 | `processRefactorAllOfWithPropertiesOnly` | 2333 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/ObjectSchema::setRequired | sobrevivente | KILLED | CT-NO-156 (`refactorAllOfMovesAllFields`) |
| 35 | `processRefactorAllOfWithPropertiesOnly` | 2334 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/ObjectSchema::setAdditionalProperties | sobrevivente | KILLED | CT-NO-156 (`refactorAllOfMovesAllFields`) |
| 36 | `processRefactorAllOfWithPropertiesOnly` | 2335 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/ObjectSchema::setNullable | sobrevivente | KILLED | CT-NO-156 (`refactorAllOfMovesAllFields`) |
| 37 | `processRefactorAllOfWithPropertiesOnly` | 2337 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/ObjectSchema::setDeprecated | sobrevivente | KILLED | CT-NO-156 (`refactorAllOfMovesAllFields`) |
| 38 | `processRefactorAllOfWithPropertiesOnly` | 2338 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/ObjectSchema::setExample | sobrevivente | KILLED | CT-NO-156 (`refactorAllOfMovesAllFields`) |
| 39 | `processRefactorAllOfWithPropertiesOnly` | 2339 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/ObjectSchema::setExamples | sobrevivente | KILLED | CT-NO-156 (`refactorAllOfMovesAllFields`) |
| 40 | `processRefactorAllOfWithPropertiesOnly` | 2340 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/ObjectSchema::setTitle | sobrevivente | KILLED | CT-NO-156 (`refactorAllOfMovesAllFields`) |
| 41 | `processRefactorAllOfWithPropertiesOnly` | 2344 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/Schema::setRequired | sobrevivente | KILLED | CT-NO-156 (`refactorAllOfMovesAllFields`) |
| 42 | `processRefactorAllOfWithPropertiesOnly` | 2345 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/Schema::setAdditionalProperties | sobrevivente | KILLED | CT-NO-156 (`refactorAllOfMovesAllFields`) |
| 43 | `processRefactorAllOfWithPropertiesOnly` | 2346 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/Schema::setNullable | sobrevivente | KILLED | CT-NO-156 (`refactorAllOfMovesAllFields`) |
| 44 | `processRefactorAllOfWithPropertiesOnly` | 2348 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/Schema::setDeprecated | sobrevivente | KILLED | CT-NO-156 (`refactorAllOfMovesAllFields`) |
| 45 | `processRefactorAllOfWithPropertiesOnly` | 2349 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/Schema::setExample | sobrevivente | KILLED | CT-NO-156 (`refactorAllOfMovesAllFields`) |
| 46 | `processRefactorAllOfWithPropertiesOnly` | 2350 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/Schema::setExamples | sobrevivente | KILLED | CT-NO-156 (`refactorAllOfMovesAllFields`) |
| 47 | `processRefactorAllOfWithPropertiesOnly` | 2351 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/Schema::setTitle | sobrevivente | KILLED | CT-NO-156 (`refactorAllOfMovesAllFields`) |
| 48 | `processSetContainerToNullableRule` | 390 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-133 (`containerRuleErrorLog`) |
| 49 | `processSetContainerToNullableRule` | 390 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-133 (`containerRuleErrorLog`) |
| 50 | `processSetContainerToNullableRule` | 390 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-133 (`containerRuleErrorLog`) |
| 51 | `processSetPrimitiveTypesToNullableRule` | 419 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-134 (`primitiveRuleErrorLog`) |
| 52 | `processSetPrimitiveTypesToNullableRule` | 419 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-134 (`primitiveRuleErrorLog`) |
| 53 | `processSetPrimitiveTypesToNullableRule` | 419 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-134 (`primitiveRuleErrorLog`) |
| 54 | `processSetPrimitiveTypesToNullableRule` | 419 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-134 (`primitiveRuleErrorLog`) |
| 55 | `processSimplifyAnyOf` | 2256 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/Schema::setNullable | sobrevivente | KILLED | CT-NO-154 (`anyTypeKeepsMetadata`) |
| 56 | `processSimplifyAnyOf` | 2257 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/Schema::setExtensions | sobrevivente | KILLED | CT-NO-154 (`anyTypeKeepsMetadata`) |
| 57 | `processSimplifyAnyOf` | 2258 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/Schema::setTitle | sobrevivente | KILLED | CT-NO-154 (`anyTypeKeepsMetadata`) |
| 58 | `processSimplifyAnyOf` | 2259 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/Schema::setExample | sobrevivente | KILLED | CT-NO-154 (`anyTypeKeepsMetadata`) |
| 59 | `processSimplifyAnyOf` | 2260 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/Schema::setExamples | sobrevivente | KILLED | CT-NO-154 (`anyTypeKeepsMetadata`) |
| 60 | `processSimplifyAnyOf` | 2261 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/Schema::setDefault | sobrevivente | KILLED | CT-NO-154 (`anyTypeKeepsMetadata`) |
| 61 | `processSimplifyAnyOf` | 2262 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/Schema::setDeprecated | sobrevivente | KILLED | CT-NO-154 (`anyTypeKeepsMetadata`) |
| 62 | `processSimplifyAnyOfEnum` | 1760 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-152 (`anyOfEnumRuleGuards`) |
| 63 | `processSimplifyAnyOfEnum` | 1764 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-152 (`anyOfEnumRuleGuards`) |
| 64 | `processSimplifyAnyOfEnum` | 1764 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-140 (`enumSimplificationDebugLog`) |
| 65 | `processSimplifyAnyOfEnum` | 1767 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-153 (`anyOfEnumWithOtherComposition`) |
| 66 | `processSimplifyAnyOfEnum` | 1767 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-153 (`anyOfEnumWithOtherComposition`) |
| 67 | `processSimplifyAnyOfEnum` | 1767 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-153 (`anyOfEnumWithOtherComposition`) |
| 68 | `processSimplifyOneOf` | 1851 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/Schema::setDescription | sobrevivente | KILLED | CT-NO-154 (`anyTypeKeepsMetadata`) |
| 69 | `processSimplifyOneOf` | 1852 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/Schema::setNullable | sobrevivente | KILLED | CT-NO-154 (`anyTypeKeepsMetadata`) |
| 70 | `processSimplifyOneOf` | 1853 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/Schema::setExtensions | sobrevivente | KILLED | CT-NO-154 (`anyTypeKeepsMetadata`) |
| 71 | `processSimplifyOneOf` | 1854 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/Schema::setTitle | sobrevivente | KILLED | CT-NO-154 (`anyTypeKeepsMetadata`) |
| 72 | `processSimplifyOneOf` | 1855 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/Schema::setExample | sobrevivente | KILLED | CT-NO-154 (`anyTypeKeepsMetadata`) |
| 73 | `processSimplifyOneOf` | 1856 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/Schema::setExamples | sobrevivente | KILLED | CT-NO-154 (`anyTypeKeepsMetadata`) |
| 74 | `processSimplifyOneOf` | 1857 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/Schema::setDefault | sobrevivente | KILLED | CT-NO-154 (`anyTypeKeepsMetadata`) |
| 75 | `processSimplifyOneOf` | 1858 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/Schema::setDeprecated | sobrevivente | KILLED | CT-NO-154 (`anyTypeKeepsMetadata`) |
| 76 | `setNullable` | 2202 | NullReturnVals | replaced return value with null | sobrevivente | KILLED | CT-NO-155 (`setNullableReturnsSchema`) |
| 77 | `simplifyComposedSchemaWithEnums` | 1809 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-140 (`enumSimplificationDebugLog`) |
| 78 | `skipNormalization` | 1229 | BooleanFalseReturnVals | replaced boolean return with false | sobrevivente | KILLED | CT-NO-161 (`nullSchemaIsSkipped`) |
| 79 | `skipNormalization` | 1234 | BooleanFalseReturnVals | replaced boolean return with false | sobrevivente | KILLED | CT-NO-148 (`refIsNotMarkedVisited`) |
| 80 | `toArraySchema` | 2446 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/ArraySchema::setDefault | sobrevivente | KILLED | CT-NO-157 (`arrayKeepsAllMetadata`) |
| 81 | `toArraySchema` | 2447 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/ArraySchema::setTitle | sobrevivente | KILLED | CT-NO-157 (`arrayKeepsAllMetadata`) |
| 82 | `toArraySchema` | 2456 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/ArraySchema::setExtensions | sobrevivente | KILLED | CT-NO-157 (`arrayKeepsAllMetadata`) |
| 83 | `toArraySchema` | 2457 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/ArraySchema::setXml | sobrevivente | KILLED | CT-NO-157 (`arrayKeepsAllMetadata`) |
| 84 | `toArraySchema` | 2460 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/ArraySchema::setDeprecated | sobrevivente | KILLED | CT-NO-157 (`arrayKeepsAllMetadata`) |
| 85 | `toArraySchema` | 2461 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/ArraySchema::setReadOnly | sobrevivente | KILLED | CT-NO-157 (`arrayKeepsAllMetadata`) |
| 86 | `toArraySchema` | 2462 | VoidMethodCall | removed call to io/swagger/v3/oas/models/media/ArraySchema::setWriteOnly | sobrevivente | KILLED | CT-NO-157 (`arrayKeepsAllMetadata`) |
| 87 | `OpenAPINormalizer$Filter.lambda$apply$0` | 2824 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-137 (`filterLogs`) |
| 88 | `OpenAPINormalizer$Filter.logIfMatch` | 2787 | NegateConditionals | negated conditional | sem cobertura | KILLED | CT-NO-136 (`legacyLogIfMatch`) |
| 89 | `OpenAPINormalizer$Filter.logIfMatch` | 2788 | VoidMethodCall | removed call to org/openapitools/codegen/OpenAPINormalizer$Filter::logMatch | sem cobertura | KILLED | CT-NO-136 (`legacyLogIfMatch`) |
| 90 | `OpenAPINormalizer$Filter.logIfMatch` | 2790 | BooleanFalseReturnVals | replaced boolean return with false | sem cobertura | KILLED | CT-NO-136 (`legacyLogIfMatch`) |
| 91 | `OpenAPINormalizer$Filter.logIfMatch` | 2790 | BooleanTrueReturnVals | replaced boolean return with true | sem cobertura | KILLED | CT-NO-136 (`legacyLogIfMatch`) |
| 92 | `OpenAPINormalizer$Filter.parse` | 2782 | BooleanTrueReturnVals | replaced boolean return with true | sobrevivente | KILLED | CT-NO-135 (`emptyFiltersParseToFalse`) |
| 93 | `OpenAPINormalizer$BaseFilter.hasFilter` | 2638 | BooleanTrueReturnVals | replaced boolean return with true | sobrevivente | KILLED | CT-NO-135 (`emptyFiltersParseToFalse`) |
| 94 | `OpenAPINormalizer$BaseFilter.logIfMatch` | 2728 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-137 (`filterLogs`) |
| 95 | `OpenAPINormalizer$BaseFilter.logIfMatch` | 2729 | VoidMethodCall | removed call to org/openapitools/codegen/OpenAPINormalizer$BaseFilter::logMatch | sobrevivente | KILLED | CT-NO-137 (`filterLogs`) |
| 96 | `OpenAPINormalizer$BaseFilter.parse` | 2648 | BooleanTrueReturnVals | replaced boolean return with true | sobrevivente | KILLED | CT-NO-135 (`emptyFiltersParseToFalse`) |
| 97 | `OpenAPINormalizer$BaseFilter.parse` | 2652 | BooleanTrueReturnVals | replaced boolean return with true | sobrevivente | KILLED | CT-NO-135 (`emptyFiltersParseToFalse`) |
| 98 | `OpenAPINormalizer$SecuritySchemesFilter.apply` | 2897 | NegateConditionals | negated conditional | sobrevivente | KILLED | CT-NO-138 (`securityFilterLogs`) |
| 99 | `OpenAPINormalizer$SecuritySchemesFilter.usageMessage` | 2867 | EmptyObjectReturnVals | replaced return value with "" | sobrevivente | KILLED | CT-NO-139 (`securityFilterUsageMessage`) |
