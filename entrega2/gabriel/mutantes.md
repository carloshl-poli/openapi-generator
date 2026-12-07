# Teste baseado em defeitos (PIT): `OpenApiEvaluator`

**Ferramenta:** PIT 1.15.8 + `pitest-junit5-plugin` 1.2.1 (configurados no `modules/openapi-generator/pom.xml`), mutadores padrão (`DEFAULTS`).
**Classe alvo:** `org.openapitools.codegen.validations.oas.OpenApiEvaluator`
**Suítes:** `OpenApiEvaluatorJUnitTest`, `OpenApiEvaluatorMockitoTest`, `OpenApiEvaluatorIntegrationTest`, sem os testes `@Tag("bug-conhecido")` (ct07, ct14 e I04), que o pom exclui porque o PIT exige a suíte verde.

Comando (a partir da raiz do fork):

```bash
./mvnw -pl modules/openapi-generator test-compile org.pitest:pitest-maven:mutationCoverage \
  -DtargetClasses=org.openapitools.codegen.validations.oas.OpenApiEvaluator \
  -DtargetTests=org.openapitools.codegen.validations.oas.OpenApiEvaluatorJUnitTest,org.openapitools.codegen.validations.oas.OpenApiEvaluatorMockitoTest,org.openapitools.codegen.validations.oas.OpenApiEvaluatorIntegrationTest
```

## Resultado

| Medição | Classe | Suítes | Mutantes | Mortos | Sobreviventes | Sem cobertura | Escore |
|---|---|---|---|---|---|---|---|
| Antes ([relatório](relatorios/pit-antes-entrega1/index.html), [print](prints/pit-antes-entrega1.png)) | original (main) | JUnit da Entrega 1 | 37 | 32 | 2 | 3 | **86%** |
| Depois ([relatório](relatorios/pit/index.html), [print](prints/pit-gabriel.png)) | refatorada (SonarQube) | JUnit + Mockito + Integração | 45 | 45 | 0 | 0 | **100%** |

O número de mutantes mudou de 37 para 45 porque a refatoração do SonarQube extraiu métodos privados: cada chamada a um método `void` extraído gera um mutante `VoidMethodCall` a mais em `validate`.

## Mutantes que não morriam na medição "antes" e como foram tratados

Não restou nenhum mutante equivalente. Os 5 mutantes vivos da medição inicial foram mortos por testes novos:

| Linha (antes → depois) | Mutante | Por que vivia | Teste que matou |
|---|---|---|---|
| 54 → 77 (`validateSchemas`) | removed call to `List::forEach` (validação de cada esquema) | Nenhum caso ligava as regras de esquema (`oneof-properties-ambiguity`, `schema-type`, `nullable-deprecated`, `invalid-type`), então remover a validação dos esquemas não mudava nenhum resultado | `m05SchemaValidationsRunForEverySchema` (Mockito): liga só `isEnableOneOfWithPropertiesRecommendation()` e exige o aviso de `oneOf` com `properties` |
| 127 → 183 (`addDuplicateTagWarning`) | changed conditional boundary (`tags.size() > 1` vira `>= 1`) | **Parecia equivalente**: com uma única tag não existe duplicata, então a saída (`ValidationResult`) é idêntica. A diferença só aparece na interação: o mutante percorre a lista e lê `getName()` | `m14MockedSingleTagIsNotInspected` (Mockito): com uma `Tag` mockada, `verify(only, never()).getName()` falha no mutante |
| 47 → 65 (lambda da regra "Unused schema") | replaced return value with null | A função de avaliação da regra (`s -> Pass.empty()`) nunca era executada: o avaliador cria o aviso direto com `Validated.invalid(rule, msg)` | `ct29UnusedSchemaRuleEvaluatesToPass` (JUnit): obtém a regra pelo aviso (`Invalid.getRule()`), chama `evaluate(...)` e exige um resultado não nulo do tipo `Pass` |
| 67 → 96 (lambda da regra "default not in enum") | replaced return value with null | Mesmo motivo | `ct30DefaultNotInEnumRuleEvaluatesToPass` (JUnit) |
| 142 → 195 (lambda da regra "Duplicate tags") | replaced return value with null | Mesmo motivo (a função devolve `Fail.empty()`) | `ct31DuplicateTagsRuleEvaluatesToFail` (JUnit) |

Os casos ct29 a ct31 verificam um contrato observável: quem consome o `ValidationResult` recebe, em cada aviso, a regra de origem com severidade `WARNING` e uma função de avaliação que devolve um resultado válido (não nulo).

## Todos os mutantes (medição final)

| # | Linha | Método | Mutador | Descrição | Status | Teste que matou (suíte) |
|---|---|---|---|---|---|---|
| 1 | 39 | `validate` | NegateConditionals | negated conditional | KILLED | `ct01NullSpecificationReturnsEmptyResult` (JUnit) |
| 2 | 39 | `validate` | NullReturnVals | replaced return value with null for validate | KILLED | `m01NullSpecificationDoesNotTouchConfiguration` (Mockito) |
| 3 | 46 | `validate` | VoidMethodCall | removed call to addUnusedSchemaWarnings | KILLED | `ct06UnusedSchemaRuleDisabled` (JUnit) |
| 4 | 47 | `validate` | VoidMethodCall | removed call to validateSchemas | KILLED | `m05SchemaValidationsRunForEverySchema` (Mockito) |
| 5 | 48 | `validate` | VoidMethodCall | removed call to addDefaultNotInEnumWarnings | KILLED | `ct08DefaultNotInEnumIsReported` (JUnit) |
| 6 | 51 | `validate` | VoidMethodCall | removed call to validateOperations | KILLED | `m06MockedOpenApiReadsEverySection` (Mockito) |
| 7 | 52 | `validate` | VoidMethodCall | removed call to validateComponents | KILLED | `m07MockedComponentsEmptySecuritySchemes` (Mockito) |
| 8 | 53 | `validate` | VoidMethodCall | removed call to validateParameters | KILLED | `ct17UnderscoreHeaderInComponents` (JUnit) |
| 9 | 55 | `validate` | VoidMethodCall | removed call to addDuplicateTagWarning | KILLED | `ct31DuplicateTagsRuleEvaluatesToFail` (JUnit) |
| 10 | 57 | `validate` | NullReturnVals | replaced return value with null for validate | KILLED | `m14MockedSingleTagIsNotInspected` (Mockito) |
| 11 | 64 | `addUnusedSchemaWarnings` | NegateConditionals | negated conditional | KILLED | `m05SchemaValidationsRunForEverySchema` (Mockito) |
| 12 | 65 | `lambda$addUnusedSchemaWarnings$0` | NullReturnVals | replaced return value with null for lambda$addUnusedSchemaWarnings$0 | KILLED | `ct29UnusedSchemaRuleEvaluatesToPass` (JUnit) |
| 13 | 66 | `addUnusedSchemaWarnings` | VoidMethodCall | removed call to List::forEach | KILLED | `m03OnlyUnusedSchemaRuleOn` (Mockito) |
| 14 | 66 | `lambda$addUnusedSchemaWarnings$1` | VoidMethodCall | removed call to ValidationResult::addResult | KILLED | `m03OnlyUnusedSchemaRuleOn` (Mockito) |
| 15 | 77 | `validateSchemas` | VoidMethodCall | removed call to List::forEach | KILLED | `m05SchemaValidationsRunForEverySchema` (Mockito) |
| 16 | 88 | `addDefaultNotInEnumWarnings` | NegateConditionals | negated conditional | KILLED | `m02AllOptionsOffProduceNoWarnings` (Mockito) |
| 17 | 89 | `addDefaultNotInEnumWarnings` | NegateConditionals | negated conditional | KILLED | `ct08DefaultNotInEnumIsReported` (JUnit) |
| 18 | 96 | `lambda$addDefaultNotInEnumWarnings$0` | NullReturnVals | replaced return value with null for lambda$addDefaultNotInEnumWarnings$0 | KILLED | `ct30DefaultNotInEnumRuleEvaluatesToPass` (JUnit) |
| 19 | 98 | `addDefaultNotInEnumWarnings` | NegateConditionals | negated conditional | KILLED | `ct11NullDefault` (JUnit) |
| 20 | 99 | `addDefaultNotInEnumWarnings` | VoidMethodCall | removed call to ValidationResult::addResult | KILLED | `ct08DefaultNotInEnumIsReported` (JUnit) |
| 21 | 110 | `hasDefaultNotInEnum` | BooleanTrueReturnVals | replaced boolean return with true for hasDefaultNotInEnum | KILLED | `ct11NullDefault` (JUnit) |
| 22 | 110 | `hasDefaultNotInEnum` | NegateConditionals | negated conditional | KILLED | `ct11NullDefault` (JUnit) |
| 23 | 110 | `hasDefaultNotInEnum` | NegateConditionals | negated conditional | KILLED | `ct10EmptyEnum` (JUnit) |
| 24 | 110 | `hasDefaultNotInEnum` | NegateConditionals | negated conditional | KILLED | `ct11NullDefault` (JUnit) |
| 25 | 112 | `hasDefaultNotInEnum` | NegateConditionals | negated conditional | KILLED | `ct08DefaultNotInEnumIsReported` (JUnit) |
| 26 | 121 | `validateOperations` | NegateConditionals | negated conditional | KILLED | `m14MockedSingleTagIsNotInspected` (Mockito) |
| 27 | 124 | `validateOperations` | VoidMethodCall | removed call to Paths::forEach | KILLED | `m10MockedPathItemGetWithBody` (Mockito) |
| 28 | 127 | `lambda$validateOperations$0` | NegateConditionals | negated conditional | KILLED | `m10MockedPathItemGetWithBody` (Mockito) |
| 29 | 129 | `lambda$validateOperations$0` | VoidMethodCall | removed call to Map::forEach | KILLED | `m10MockedPathItemGetWithBody` (Mockito) |
| 30 | 130 | `lambda$validateOperations$1` | NegateConditionals | negated conditional | KILLED | `m10MockedPathItemGetWithBody` (Mockito) |
| 31 | 134 | `lambda$validateOperations$1` | NegateConditionals | negated conditional | KILLED | `m10MockedPathItemGetWithBody` (Mockito) |
| 32 | 150 | `validateComponents` | NegateConditionals | negated conditional | KILLED | `m14MockedSingleTagIsNotInspected` (Mockito) |
| 33 | 154 | `validateComponents` | NegateConditionals | negated conditional | KILLED | `m05SchemaValidationsRunForEverySchema` (Mockito) |
| 34 | 154 | `validateComponents` | NegateConditionals | negated conditional | KILLED | `m08MockedComponentsSecuritySchemeUnderscore` (Mockito) |
| 35 | 155 | `validateComponents` | VoidMethodCall | removed call to Collection::forEach | KILLED | `m08MockedComponentsSecuritySchemeUnderscore` (Mockito) |
| 36 | 161 | `validateComponents` | NegateConditionals | negated conditional | KILLED | `m05SchemaValidationsRunForEverySchema` (Mockito) |
| 37 | 168 | `validateParameters` | VoidMethodCall | removed call to List::forEach | KILLED | `ct17UnderscoreHeaderInComponents` (JUnit) |
| 38 | 183 | `addDuplicateTagWarning` | ConditionalsBoundary | changed conditional boundary | KILLED | `m14MockedSingleTagIsNotInspected` (Mockito) |
| 39 | 183 | `addDuplicateTagWarning` | NegateConditionals | negated conditional | KILLED | `ct02EmptySpecificationWithAllRulesEnabled` (JUnit) |
| 40 | 183 | `addDuplicateTagWarning` | NegateConditionals | negated conditional | KILLED | `m14MockedSingleTagIsNotInspected` (Mockito) |
| 41 | 188 | `addDuplicateTagWarning` | VoidMethodCall | removed call to List::forEach | KILLED | `ct31DuplicateTagsRuleEvaluatesToFail` (JUnit) |
| 42 | 190 | `lambda$addDuplicateTagWarning$0` | NegateConditionals | negated conditional | KILLED | `ct26DistinctTags` (JUnit) |
| 43 | 194 | `addDuplicateTagWarning` | NegateConditionals | negated conditional | KILLED | `ct31DuplicateTagsRuleEvaluatesToFail` (JUnit) |
| 44 | 195 | `lambda$addDuplicateTagWarning$1` | NullReturnVals | replaced return value with null for lambda$addDuplicateTagWarning$1 | KILLED | `ct31DuplicateTagsRuleEvaluatesToFail` (JUnit) |
| 45 | 196 | `addDuplicateTagWarning` | VoidMethodCall | removed call to ValidationResult::addResult | KILLED | `ct31DuplicateTagsRuleEvaluatesToFail` (JUnit) |

O "teste que matou" é o primeiro teste que o PIT registrou como falhando para aquele mutante. Outros testes também podem matá-lo.
