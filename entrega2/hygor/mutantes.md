# Teste baseado em defeitos (PIT): `ExampleGenerator`

**Ferramenta:** PIT 1.15.8 + `pitest-junit5-plugin` 1.2.1 (configurados em `modules/openapi-generator/pom.xml`), mutadores padrão (`DEFAULTS`).
**Classe alvo:** `org.openapitools.codegen.examples.ExampleGenerator`
**Suítes:** `ExampleGeneratorJUnitTest`, `ExampleGeneratorMockitoTest` e `ExampleGeneratorIntegrationTest`, excluindo os testes marcados com `@Tag("bug-conhecido")` (CT-EG-24, CT-EG-25, CT-EG-29, CT-EG-45, CT-EG-48, CT-EG-52, I04, I05 e I06), conforme `<excludedGroup>bug-conhecido</excludedGroup>` no `pom.xml`, pois o PIT exige que todos os testes executados passem no código original.

## Enquadramento GQM (Basili & Rombach)

- **Meta:** Analisar as suítes automatizadas de `ExampleGenerator` com o propósito de avaliar sua eficácia na detecção de defeitos injetados, com respeito à capacidade de matar mutantes (*Mutation Coverage*), do ponto de vista da equipe de garantia de qualidade, no contexto da Entrega 2 de COS482 (OpenAPI Generator v7.25.0).
- **Questão Q1:** As suítes combinadas (JUnit + Mockito + Integração) atingem o critério mínimo de **≥ 80% de `Mutation Coverage`** sobre todos os mutantes gerados pelo conjunto `DEFAULTS` (sem excluir mutantes equivalentes da conta)?
- **Questão Q2:** Quais deficiências de oráculo ou cobertura os mutantes sobreviventes da linha de base revelaram, e os mutantes remanescentes após a expansão são equivalentes, defensivos inalcançáveis ou restritos a ramos de bugs conhecidos?
- **Métricas (escala de razão) e indicador:** `Mutation Coverage = mortos / total gerados` (indicador de aprovação: **≥ 80%**), `Line Coverage` e `Test Strength = mortos / cobertos` (reportada apenas como informação complementar; o critério oficial é `Mutation Coverage` sobre 100% dos mutantes gerados).

Comando de reprodução (a partir da raiz do fork):

```bash
./mvnw -pl modules/openapi-generator test-compile org.pitest:pitest-maven:mutationCoverage \
  -DtargetClasses=org.openapitools.codegen.examples.ExampleGenerator \
  -DtargetTests=org.openapitools.codegen.examples.ExampleGeneratorJUnitTest,org.openapitools.codegen.examples.ExampleGeneratorMockitoTest,org.openapitools.codegen.examples.ExampleGeneratorIntegrationTest
```

## Resultado (antes × depois)

| Medição | Classe | Suítes | Cobertura de linhas (PIT) | Mutantes | Mortos | Sobreviventes | Sem cobertura | Mutation Coverage | Test Strength |
|---|---|---|---|---|---|---|---|---|---|
| Antes ([relatório](relatorios/pit-antes-entrega1/index.html), [print](prints/pit-antes-hygor.png)) | original (`main`) | JUnit da Entrega 1 (`CT-EG-01`–`54`, sem `bug-conhecido`) | 95% (254/266) | 155 | 138 | 11 | 6 | **89%** (138/155) | 93% (138/149) |
| Depois ([relatório](relatorios/pit/index.html), [print](prints/pit-depois-hygor.png)) | refatorada (SonarQube) | JUnit (`CT-EG-01`–`61`) + Mockito (`M01`–`M18`) + Integração (`I01`–`I11`), sem `bug-conhecido` | **97% (256/263)** | 166 | 160 | 2 | 4 | **96%** (160/166) | **99%** (160/162) |

O total de mutantes passou de 155 para 166 porque a refatoração do SonarQube extraiu métodos privados auxiliares (gerando mutantes adicionais de `VoidMethodCall`, `NullReturnVals` e `EmptyObjectReturnVals` nas assinaturas `Optional` e helpers de mídia). Mesmo com mais mutantes e **sem remover nenhum mutante equivalente do denominador**, o escore subiu de **89% para 96%** (160/166), superando com folga a meta de ≥ 80%.

## Distribuição por operador de mutação (`DEFAULTS`)

| Operador (Mutator) | Antes (mortos/total) | Depois (mortos/total) | Sobreviventes (depois) | Sem cobertura (depois) | Taxa final |
|---|---|---|---|---|---|
| `BooleanFalseReturnVals` | 0/1 | 1/1 | 0 | 0 | **100%** |
| `BooleanTrueReturnVals` | 1/1 | 2/2 | 0 | 0 | **100%** |
| `ConditionalsBoundary` | 1/1 | 1/1 | 0 | 0 | **100%** |
| `EmptyObjectReturnVals` | 10/12 | 14/15 | 0 | 1 | **93%** |
| `Math` | 4/6 | 6/6 | 0 | 0 | **100%** |
| `NegateConditionals` | 84/91 | 79/82 | 2 | 1 | **96%** |
| `NullReturnVals` | 28/31 | 39/41 | 0 | 2 | **95%** |
| `PrimitiveReturns` | 2/4 | 4/4 | 0 | 0 | **100%** |
| `VoidMethodCall` | 8/8 | 14/14 | 0 | 0 | **100%** |
| **Total** | **138/155** | **160/166** | **2** | **4** | **96%** |

## Mutantes vivos na medição "antes" que passaram a morrer

Dos 17 mutantes vivos na medição inicial (11 sobreviventes e 6 sem cobertura), **11 famílias/instâncias foram mortas** pelas novas suítes (Mockito e Integração) e pelos 7 casos adicionais `CT-EG-55` a `CT-EG-61` em `ExampleGeneratorJUnitTest`:

| Linha (antes → depois) | Método / Mutante | Por que vivia na Entrega 1 | Caso de teste que passou a matar |
|---|---|---|---|
| 93 → 93 (`generateFromResponseSchema`) | `NegateConditionals` em `StringUtils.isEmpty($ref)` | O caminho `generateFromResponseSchema` com `$ref` de modelo só tinha asserções indiretas com `examples` nulo; com `M09` (mock do `Schema` com `$ref`) a troca de ramo quebra imediatamente | `m09MockedResponseSchemaWithRefDelegatesToExamplesMapAndAddsStatusCode` (`M09`, Mockito) |
| 231 → 222 (`resolvePropertyToExample`) | `NullReturnVals` no retorno `""` para `property == null` | Modelos válidos do parser não colocam `null` no mapa `properties`, deixando a guarda sem cobertura | `m18NullPropertyInsideObjectPropertiesMapHandledGracefully` (`M18`, Mockito — `Spy` de `ObjectSchema` com propriedade `null`) |
| 268 → 313 (`resolveNumberProperty`) | `NegateConditionals` em `isFloatSchema(property)` | `CT-EG-19` conferia apenas `isNumber()` e `!isIntegralNumber()`, sem distinguir precisão 32 bits (`float`) de 64 bits (`double`) | `floatPrecisionDiffersFromDouble` (`CT-EG-59`, JUnit) |
| 281 → 325 (`resolveIntegerProperty`) | `NegateConditionals` em `isLongSchema(property)` | `CT-EG-19` gerava inteiros em `[0, 10)`, que cabem igualmente em `int` e `long` | `int64MinimumAboveMaxIntPreservesLongPrecision` (`CT-EG-58`, JUnit — `minimum = 3_000_000_000L`) |
| 324 → 270 (`resolveRemainingPropertyTypes`) | `NegateConditionals` em `isObjectSchema(property)` | `CT-EG-51` (`new Schema<>()`) verificava apenas `value.has("content")`, aceitando tanto `""` quanto `"{}"` | `anyTypePropertyGeneratesEmptyString` (`CT-EG-61`, JUnit) |
| 342 → 378 (`randomNumber`, 2 mutantes) | `Math` (`* max` → `/ max`) e `PrimitiveReturns` (`→ 0.0d`) | `CT-EG-22` exigia apenas `value <= 50`; `0` satisfaz `<= 50` mesmo quando a multiplicação vira divisão ou `0.0` | `integerPositiveMaximumGeneratesNonZeroWithinRange` (`CT-EG-56`, JUnit — exige `[1, 50]`) |
| 344 → 380 (`randomNumber`, 2 mutantes) | `Math` (`* 10` → `/ 10`) e `PrimitiveReturns` (`→ 0.0d`) | Nenhum caso verificava que números sem limites ficam acima de `0.1` na faixa `(0, 10)` | `unboundedNumberUsesDefaultTenRange` (`CT-EG-57`, JUnit — exige `(0.1, 10)`) |
| 350 → 386 (`resolveModelToExample`) | `NullReturnVals` no retorno `schema.getExample()` quando `processedModels.contains(name)` | Em `CT-EG-34` (autorreferência `Node.next -> Node`), `schema.getExample()` ainda era `null` durante o ciclo; faltava um modelo que reutilizasse o mesmo `$ref` em duas propriedades distintas | `repeatedComponentReferenceReusesResolvedExample` (`CT-EG-60`, JUnit — `billingAddress` e `shippingAddress` → `Address`) |
| 441 → 478 (`hasValidRef`) | `BooleanFalseReturnVals` no retorno `true` para alternativa sem `$ref` | `CT-EG-37` testava `oneOf`/`anyOf` apenas com alternativas `$ref`, nunca com alternativa inline | `oneOfWithInlineAlternative` (`CT-EG-55`, JUnit) |

## Análise dos 6 mutantes remanescentes (mantidos no denominador)

Seguindo a regra da disciplina, **nenhum dos 6 mutantes vivos abaixo foi descontado do cálculo de `Mutation Coverage` (160/166 = 96%)**. Cada um foi inspecionado manualmente no código fonte de `ExampleGenerator.java`:

| Linha | Método | Mutador / Descrição | Status PIT | Classificação | Justificativa técnica |
|---|---|---|---|---|---|
| 94 | `generateFromResponseSchema` | `EmptyObjectReturnVals`: `Optional.of(...)` → `Optional.empty()` | `NO_COVERAGE` | **Ramo de bug conhecido (`#25236`)** | Alcançado somente quando `responseSchema` é inline (não-array, sem `$ref`) e `example` é `java.util.Map`. É exatamente o caminho exercitado por `CT-EG-45`, marcado com `@Tag("bug-conhecido")` (issue `#25236`) e excluído do PIT para manter a suíte verde. |
| 139 | `generate(Object, List)` | `NegateConditionals`: `else if (mediaType.startsWith(MIME_TYPE_XML))` | `SURVIVED` | **Mutante equivalente** | O corpo do `else if` executa apenas `LOGGER.warn(...)`, sem alterar `output` nem qualquer estado observável pela API pública. Negar a condição muda apenas o log, mantendo retorno idêntico (`[{output: none}]`). |
| 271 | `resolveRemainingPropertyTypes` | `NullReturnVals`: `return "{}"` → `return null` | `NO_COVERAGE` | **Ramo de bug conhecido (`#25237`)** | Alcançado apenas para propriedade `type: object` sem `properties`, exatamente o cenário de `CT-EG-48` e `I06` (`@Tag("bug-conhecido")`, issue `#25237`). Não se deve criar teste aceitando a string `"{}"` como correta, pois viola o oráculo OAS 3.0.3. |
| 297 | `resolveArrayProperty` | `NullReturnVals`: `return ""` → `return null` (quando `innerType == null`) | `NO_COVERAGE` | **Guarda defensiva inalcançável via OAS válido** | `resolveArrayProperty` só é chamada quando `ModelUtils.isArraySchema(property)` é `true`. Nesse caso, `ModelUtils.getSchemaItems(property)` nunca devolve `null` em OAS 3.0/3.1 (quando `items` está ausente, cria automaticamente um `StringSchema`/`Schema` padrão). |
| 315 | `resolveNumberProperty` | `NegateConditionals`: `else if (ModelUtils.isDoubleSchema(property))` | `SURVIVED` | **Mutante equivalente** | O ramo `true` devolve `BigDecimal.valueOf(randomNumber(min, max))` e o `else` devolve `double` (`randomNumber(min, max)`). Ambos os valores representam o mesmo número IEEE-754 de 64 bits e são serializados por `Json.pretty(...)` para o mesmo valor numérico JSON. |
| 431 | `traverseSchemaProperties` | `NegateConditionals`: `ModelUtils.isAllOfWithProperties(schema)` | `NO_COVERAGE` | **Cláusula defensiva redundante (equivalente)** | A linha 431 está no `else if` de `if (schema.getProperties() != null)` (linha 426). Portanto, ao chegar em 431, `schema.getProperties()` é garantidamente `null`, o que torna `ModelUtils.isAllOfWithProperties(schema)` (que exige `hasProperties(schema)`) estruturalmente sempre `false`. |

## Todos os mutantes (medição final — 166 mutantes)

| # | Linha | Método | Mutador | Descrição | Status | Teste que matou (suíte) |
|---|---|---|---|---|---|---|
| 1 | 58 | `<init>` | `VoidMethodCall` | removed call to java/text/SimpleDateFormat::setTimeZone | KILLED | `dateExampleFormattedInUtc` (JUnit) |
| 2 | 63 | `generateFromResponseSchema` | `NegateConditionals` | negated conditional | KILLED | `noExampleNoRefNoArray` (JUnit) |
| 3 | 64 | `generateFromResponseSchema` | `EmptyObjectReturnVals` | replaced return value with Collections.emptyList for org/openapitools/codegen/examples/ExampleGenerator::generateFromResponseSchema | KILLED | `noExampleNoRefNoArray` (JUnit) |
| 4 | 72 | `generateFromResponseSchema` | `EmptyObjectReturnVals` | replaced return value with Collections.emptyList for org/openapitools/codegen/examples/ExampleGenerator::generateFromResponseSchema | KILLED | `primitiveExampleByMediaType` (JUnit) |
| 5 | 76 | `generateFromResponseSchema` | `NegateConditionals` | negated conditional | KILLED | `noExampleNoRefNoArray` (JUnit) |
| 6 | 76 | `generateFromResponseSchema` | `NegateConditionals` | negated conditional | KILLED | `noExampleNoRefNoArray` (JUnit) |
| 7 | 76 | `generateFromResponseSchema` | `NegateConditionals` | negated conditional | KILLED | `noExampleNoRefNoArray` (JUnit) |
| 8 | 81 | `generateFromResponseSchema` | `NegateConditionals` | negated conditional | KILLED | `primitiveExampleByMediaType` (JUnit) |
| 9 | 81 | `generateFromResponseSchema` | `NegateConditionals` | negated conditional | KILLED | `primitiveExample` (JUnit) |
| 10 | 82 | `generateFromResponseSchema` | `EmptyObjectReturnVals` | replaced return value with Optional.empty for org/openapitools/codegen/examples/ExampleGenerator::generateFromResponseSchema | KILLED | `primitiveExample` (JUnit) |
| 11 | 85 | `generateFromResponseSchema` | `NegateConditionals` | negated conditional | KILLED | `statusCodeOnEveryExample` (JUnit) |
| 12 | 86 | `generateFromResponseSchema` | `NegateConditionals` | negated conditional | KILLED | `arrayResponse` (JUnit) |
| 13 | 87 | `generateFromResponseSchema` | `EmptyObjectReturnVals` | replaced return value with Optional.empty for org/openapitools/codegen/examples/ExampleGenerator::generateFromResponseSchema | KILLED | `arrayResponse` (JUnit) |
| 14 | 93 | `generateFromResponseSchema` | `NegateConditionals` | negated conditional | KILLED | `m09MockedResponseSchemaWithRefDelegatesToExamplesMapAndAddsStatusCode` (Mockito) |
| 15 | 94 | `generateFromResponseSchema` | `EmptyObjectReturnVals` | replaced return value with Optional.empty for org/openapitools/codegen/examples/ExampleGenerator::generateFromResponseSchema | NO_COVERAGE | — |
| 16 | 97 | `generateFromResponseSchema` | `EmptyObjectReturnVals` | replaced return value with Optional.empty for org/openapitools/codegen/examples/ExampleGenerator::generateFromResponseSchema | KILLED | `statusCodeOnEveryExample` (JUnit) |
| 17 | 104 | `generate` | `NegateConditionals` | negated conditional | KILLED | `nullProperty` (JUnit) |
| 18 | 105 | `generate` | `EmptyObjectReturnVals` | replaced return value with Collections.emptyList for org/openapitools/codegen/examples/ExampleGenerator::generate | KILLED | `m01ExplicitExamplesBypassCollaborators` (Mockito) |
| 19 | 111 | `generate` | `VoidMethodCall` | removed call to org/openapitools/codegen/examples/ExampleGenerator::addPropertyExampleForMediaType | KILLED | `booleanDefault` (JUnit) |
| 20 | 113 | `generate` | `EmptyObjectReturnVals` | replaced return value with Collections.emptyList for org/openapitools/codegen/examples/ExampleGenerator::generate | KILLED | `nullProperty` (JUnit) |
| 21 | 117 | `generate` | `NegateConditionals` | negated conditional | KILLED | `m05UnknownModelQueriesExamplesMapOnceAndReturnsNone` (Mockito) |
| 22 | 118 | `generate` | `EmptyObjectReturnVals` | replaced return value with Collections.emptyList for org/openapitools/codegen/examples/ExampleGenerator::generate | KILLED | `m02ExplicitExamplesForModelBypassCollaborators` (Mockito) |
| 23 | 124 | `generate` | `VoidMethodCall` | removed call to org/openapitools/codegen/examples/ExampleGenerator::addModelExampleForMediaType | KILLED | `m05UnknownModelQueriesExamplesMapOnceAndReturnsNone` (Mockito) |
| 24 | 126 | `generate` | `EmptyObjectReturnVals` | replaced return value with Collections.emptyList for org/openapitools/codegen/examples/ExampleGenerator::generate | KILLED | `m05UnknownModelQueriesExamplesMapOnceAndReturnsNone` (Mockito) |
| 25 | 131 | `generate` | `NegateConditionals` | negated conditional | KILLED | `primitiveExample` (JUnit) |
| 26 | 135 | `generate` | `NegateConditionals` | negated conditional | KILLED | `primitiveExample` (JUnit) |
| 27 | 139 | `generate` | `NegateConditionals` | negated conditional | SURVIVED | — |
| 28 | 145 | `generate` | `EmptyObjectReturnVals` | replaced return value with Collections.emptyList for org/openapitools/codegen/examples/ExampleGenerator::generate | KILLED | `primitiveExample` (JUnit) |
| 29 | 150 | `resolveMediaTypes` | `NegateConditionals` | negated conditional | KILLED | `nothingProducible` (JUnit) |
| 30 | 150 | `resolveMediaTypes` | `EmptyObjectReturnVals` | replaced return value with Collections.emptyList for org/openapitools/codegen/examples/ExampleGenerator::resolveMediaTypes | KILLED | `m05UnknownModelQueriesExamplesMapOnceAndReturnsNone` (Mockito) |
| 31 | 154 | `isJsonMediaType` | `NegateConditionals` | negated conditional | KILLED | `nothingProducible` (JUnit) |
| 32 | 154 | `isJsonMediaType` | `NegateConditionals` | negated conditional | KILLED | `nothingProducible` (JUnit) |
| 33 | 154 | `isJsonMediaType` | `BooleanTrueReturnVals` | replaced boolean return with true for org/openapitools/codegen/examples/ExampleGenerator::isJsonMediaType | KILLED | `nothingProducible` (JUnit) |
| 34 | 165 | `generateFromExplicitExamples` | `EmptyObjectReturnVals` | replaced return value with Collections.emptyList for org/openapitools/codegen/examples/ExampleGenerator::generateFromExplicitExamples | KILLED | `m02ExplicitExamplesForModelBypassCollaborators` (Mockito) |
| 35 | 169 | `ensureNonEmptyOutput` | `NegateConditionals` | negated conditional | KILLED | `nullProperty` (JUnit) |
| 36 | 174 | `ensureNonEmptyOutput` | `EmptyObjectReturnVals` | replaced return value with Collections.emptyList for org/openapitools/codegen/examples/ExampleGenerator::ensureNonEmptyOutput | KILLED | `nullProperty` (JUnit) |
| 37 | 178 | `addGeneratedExample` | `NegateConditionals` | negated conditional | KILLED | `booleanDefault` (JUnit) |
| 38 | 186 | `addPropertyExampleForMediaType` | `NegateConditionals` | negated conditional | KILLED | `nullProperty` (JUnit) |
| 39 | 191 | `addPropertyExampleForMediaType` | `NegateConditionals` | negated conditional | KILLED | `nothingProducible` (JUnit) |
| 40 | 193 | `addPropertyExampleForMediaType` | `VoidMethodCall` | removed call to org/openapitools/codegen/examples/ExampleGenerator::addGeneratedExample | KILLED | `booleanDefault` (JUnit) |
| 41 | 194 | `addPropertyExampleForMediaType` | `NegateConditionals` | negated conditional | KILLED | `nothingProducible` (JUnit) |
| 42 | 196 | `addPropertyExampleForMediaType` | `VoidMethodCall` | removed call to org/openapitools/codegen/examples/ExampleGenerator::addGeneratedExample | KILLED | `propertyAsXml` (JUnit) |
| 43 | 203 | `addModelExampleForMediaType` | `NegateConditionals` | negated conditional | KILLED | `m05UnknownModelQueriesExamplesMapOnceAndReturnsNone` (Mockito) |
| 44 | 203 | `addModelExampleForMediaType` | `NegateConditionals` | negated conditional | KILLED | `m05UnknownModelQueriesExamplesMapOnceAndReturnsNone` (Mockito) |
| 45 | 205 | `addModelExampleForMediaType` | `NegateConditionals` | negated conditional | KILLED | `m05UnknownModelQueriesExamplesMapOnceAndReturnsNone` (Mockito) |
| 46 | 207 | `addModelExampleForMediaType` | `VoidMethodCall` | removed call to org/openapitools/codegen/examples/ExampleGenerator::addGeneratedExample | KILLED | `oneOfWithInlineAlternative` (JUnit) |
| 47 | 209 | `addModelExampleForMediaType` | `NegateConditionals` | negated conditional | KILLED | `modelAsXml` (JUnit) |
| 48 | 209 | `addModelExampleForMediaType` | `NegateConditionals` | negated conditional | KILLED | `modelWithCustomMediaType` (JUnit) |
| 49 | 212 | `addModelExampleForMediaType` | `VoidMethodCall` | removed call to org/openapitools/codegen/examples/ExampleGenerator::addGeneratedExample | KILLED | `modelAsXml` (JUnit) |
| 50 | 220 | `resolvePropertyToExample` | `NegateConditionals` | negated conditional | KILLED | `booleanDefault` (JUnit) |
| 51 | 222 | `resolvePropertyToExample` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolvePropertyToExample | KILLED | `m18NullPropertyInsideObjectPropertiesMapHandledGracefully` (Mockito) |
| 52 | 226 | `resolvePropertyToExample` | `NegateConditionals` | negated conditional | KILLED | `booleanDefault` (JUnit) |
| 53 | 227 | `resolvePropertyToExample` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolvePropertyToExample | KILLED | `declaredExampleWins` (JUnit) |
| 54 | 229 | `resolvePropertyToExample` | `NegateConditionals` | negated conditional | KILLED | `booleanDefault` (JUnit) |
| 55 | 230 | `resolvePropertyToExample` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolvePropertyToExample | KILLED | `booleanDefault` (JUnit) |
| 56 | 232 | `resolvePropertyToExample` | `NegateConditionals` | negated conditional | KILLED | `fixedFormatValues` (JUnit) |
| 57 | 233 | `resolvePropertyToExample` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolvePropertyToExample | KILLED | `lengthFollowsMaxItemsWithCapOfFive` (JUnit) |
| 58 | 235 | `resolvePropertyToExample` | `NegateConditionals` | negated conditional | KILLED | `fixedFormatValues` (JUnit) |
| 59 | 236 | `resolvePropertyToExample` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolvePropertyToExample | KILLED | `fixedFormatValues` (JUnit) |
| 60 | 238 | `resolvePropertyToExample` | `NegateConditionals` | negated conditional | KILLED | `fixedFormatValues` (JUnit) |
| 61 | 239 | `resolvePropertyToExample` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolvePropertyToExample | KILLED | `fixedFormatValues` (JUnit) |
| 62 | 241 | `resolvePropertyToExample` | `NegateConditionals` | negated conditional | KILLED | `fixedFormatValues` (JUnit) |
| 63 | 242 | `resolvePropertyToExample` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolvePropertyToExample | KILLED | `numericTypeIsPreserved` (JUnit) |
| 64 | 244 | `resolvePropertyToExample` | `NegateConditionals` | negated conditional | KILLED | `fixedFormatValues` (JUnit) |
| 65 | 246 | `resolvePropertyToExample` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolvePropertyToExample | KILLED | `fixedFormatValues` (JUnit) |
| 66 | 248 | `resolvePropertyToExample` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolvePropertyToExample | KILLED | `fixedFormatValues` (JUnit) |
| 67 | 252 | `resolveRemainingPropertyTypes` | `NegateConditionals` | negated conditional | KILLED | `fixedFormatValues` (JUnit) |
| 68 | 253 | `resolveRemainingPropertyTypes` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveRemainingPropertyTypes | KILLED | `degenerateRange` (JUnit) |
| 69 | 255 | `resolveRemainingPropertyTypes` | `NegateConditionals` | negated conditional | KILLED | `fixedFormatValues` (JUnit) |
| 70 | 256 | `resolveRemainingPropertyTypes` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveRemainingPropertyTypes | KILLED | `mapUsesKeyPlaceholder` (JUnit) |
| 71 | 258 | `resolveRemainingPropertyTypes` | `NegateConditionals` | negated conditional | KILLED | `fixedFormatValues` (JUnit) |
| 72 | 259 | `resolveRemainingPropertyTypes` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveRemainingPropertyTypes | KILLED | `fixedFormatValues` (JUnit) |
| 73 | 261 | `resolveRemainingPropertyTypes` | `NegateConditionals` | negated conditional | KILLED | `fixedFormatValues` (JUnit) |
| 74 | 262 | `resolveRemainingPropertyTypes` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveRemainingPropertyTypes | KILLED | `fixedFormatValues` (JUnit) |
| 75 | 264 | `resolveRemainingPropertyTypes` | `NegateConditionals` | negated conditional | KILLED | `firstEnumValue` (JUnit) |
| 76 | 265 | `resolveRemainingPropertyTypes` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveRemainingPropertyTypes | KILLED | `defaultBeatsEnum` (JUnit) |
| 77 | 267 | `resolveRemainingPropertyTypes` | `NegateConditionals` | negated conditional | KILLED | `anyTypePropertyGeneratesEmptyString` (JUnit) |
| 78 | 268 | `resolveRemainingPropertyTypes` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveRemainingPropertyTypes | KILLED | `danglingReference` (JUnit) |
| 79 | 270 | `resolveRemainingPropertyTypes` | `NegateConditionals` | negated conditional | KILLED | `anyTypePropertyGeneratesEmptyString` (JUnit) |
| 80 | 271 | `resolveRemainingPropertyTypes` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveRemainingPropertyTypes | NO_COVERAGE | — |
| 81 | 273 | `resolveRemainingPropertyTypes` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveRemainingPropertyTypes | KILLED | `anyTypePropertyGeneratesEmptyString` (JUnit) |
| 82 | 280 | `resolveExplicitPropertyExample` | `NegateConditionals` | negated conditional | KILLED | `declaredExampleWins` (JUnit) |
| 83 | 281 | `resolveExplicitPropertyExample` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveExplicitPropertyExample | KILLED | `dateExampleFormattedInUtc` (JUnit) |
| 84 | 283 | `resolveExplicitPropertyExample` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveExplicitPropertyExample | KILLED | `declaredExampleWins` (JUnit) |
| 85 | 288 | `resolveBooleanProperty` | `NegateConditionals` | negated conditional | KILLED | `booleanDefault` (JUnit) |
| 86 | 289 | `resolveBooleanProperty` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveBooleanProperty | KILLED | `booleanDefault` (JUnit) |
| 87 | 291 | `resolveBooleanProperty` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveBooleanProperty | KILLED | `booleanDefault` (JUnit) |
| 88 | 296 | `resolveArrayProperty` | `NegateConditionals` | negated conditional | KILLED | `lengthFollowsMaxItemsWithCapOfFive` (JUnit) |
| 89 | 297 | `resolveArrayProperty` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveArrayProperty | NO_COVERAGE | — |
| 90 | 299 | `resolveArrayProperty` | `NegateConditionals` | negated conditional | KILLED | `lengthFollowsMaxItemsWithCapOfFive` (JUnit) |
| 91 | 304 | `resolveArrayProperty` | `ConditionalsBoundary` | changed conditional boundary | KILLED | `lengthFollowsMaxItemsWithCapOfFive` (JUnit) |
| 92 | 304 | `resolveArrayProperty` | `NegateConditionals` | negated conditional | KILLED | `lengthFollowsMaxItemsWithCapOfFive` (JUnit) |
| 93 | 307 | `resolveArrayProperty` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveArrayProperty | KILLED | `lengthFollowsMaxItemsWithCapOfFive` (JUnit) |
| 94 | 313 | `resolveNumberProperty` | `NegateConditionals` | negated conditional | KILLED | `floatPrecisionDiffersFromDouble` (JUnit) |
| 95 | 314 | `resolveNumberProperty` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveNumberProperty | KILLED | `floatPrecisionDiffersFromDouble` (JUnit) |
| 96 | 315 | `resolveNumberProperty` | `NegateConditionals` | negated conditional | SURVIVED | — |
| 97 | 316 | `resolveNumberProperty` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveNumberProperty | KILLED | `floatPrecisionDiffersFromDouble` (JUnit) |
| 98 | 318 | `resolveNumberProperty` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveNumberProperty | KILLED | `numericTypeIsPreserved` (JUnit) |
| 99 | 325 | `resolveIntegerProperty` | `NegateConditionals` | negated conditional | KILLED | `int64MinimumAboveMaxIntPreservesLongPrecision` (JUnit) |
| 100 | 326 | `resolveIntegerProperty` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveIntegerProperty | KILLED | `numericTypeIsPreserved` (JUnit) |
| 101 | 328 | `resolveIntegerProperty` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveIntegerProperty | KILLED | `degenerateRange` (JUnit) |
| 102 | 333 | `resolveMapProperty` | `NegateConditionals` | negated conditional | KILLED | `mapUsesKeyPlaceholder` (JUnit) |
| 103 | 335 | `resolveMapProperty` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveMapProperty | KILLED | `mapUsesKeyPlaceholder` (JUnit) |
| 104 | 340 | `resolveStringProperty` | `NegateConditionals` | negated conditional | KILLED | `defaultBeatsEnum` (JUnit) |
| 105 | 341 | `resolveStringProperty` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveStringProperty | KILLED | `defaultBeatsEnum` (JUnit) |
| 106 | 344 | `resolveStringProperty` | `NegateConditionals` | negated conditional | KILLED | `firstEnumValue` (JUnit) |
| 107 | 344 | `resolveStringProperty` | `NegateConditionals` | negated conditional | KILLED | `firstEnumValue` (JUnit) |
| 108 | 347 | `resolveStringProperty` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveStringProperty | KILLED | `firstEnumValue` (JUnit) |
| 109 | 350 | `resolveStringProperty` | `NegateConditionals` | negated conditional | KILLED | `fixedFormatValues` (JUnit) |
| 110 | 350 | `resolveStringProperty` | `NegateConditionals` | negated conditional | KILLED | `propertyNameFallback` (JUnit) |
| 111 | 350 | `resolveStringProperty` | `NegateConditionals` | negated conditional | KILLED | `fixedFormatValues` (JUnit) |
| 112 | 352 | `resolveStringProperty` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveStringProperty | KILLED | `fixedFormatValues` (JUnit) |
| 113 | 355 | `resolveStringProperty` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveStringProperty | KILLED | `propertyNameFallback` (JUnit) |
| 114 | 361 | `resolveRefProperty` | `NegateConditionals` | negated conditional | KILLED | `danglingReference` (JUnit) |
| 115 | 362 | `resolveRefProperty` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveRefProperty | KILLED | `danglingReference` (JUnit) |
| 116 | 364 | `resolveRefProperty` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveRefProperty | KILLED | `repeatedComponentReferenceReusesResolvedExample` (JUnit) |
| 117 | 368 | `getPropertyValue` | `NegateConditionals` | negated conditional | KILLED | `numericTypeIsPreserved` (JUnit) |
| 118 | 368 | `getPropertyValue` | `EmptyObjectReturnVals` | replaced Double return value with 0 for org/openapitools/codegen/examples/ExampleGenerator::getPropertyValue | KILLED | `integerPositiveMaximumGeneratesNonZeroWithinRange` (JUnit) |
| 119 | 372 | `randomNumber` | `NegateConditionals` | negated conditional | KILLED | `integerPositiveMaximumGeneratesNonZeroWithinRange` (JUnit) |
| 120 | 372 | `randomNumber` | `NegateConditionals` | negated conditional | KILLED | `integerMinimumOnly` (JUnit) |
| 121 | 373 | `randomNumber` | `Math` | Replaced double subtraction with addition | KILLED | `degenerateRange` (JUnit) |
| 122 | 374 | `randomNumber` | `Math` | Replaced double multiplication with division | KILLED | `degenerateRange` (JUnit) |
| 123 | 374 | `randomNumber` | `Math` | Replaced double addition with subtraction | KILLED | `degenerateRange` (JUnit) |
| 124 | 374 | `randomNumber` | `PrimitiveReturns` | replaced double return with 0.0d for org/openapitools/codegen/examples/ExampleGenerator::randomNumber | KILLED | `degenerateRange` (JUnit) |
| 125 | 375 | `randomNumber` | `NegateConditionals` | negated conditional | KILLED | `numericTypeIsPreserved` (JUnit) |
| 126 | 376 | `randomNumber` | `Math` | Replaced double addition with subtraction | KILLED | `integerMinimumOnly` (JUnit) |
| 127 | 376 | `randomNumber` | `PrimitiveReturns` | replaced double return with 0.0d for org/openapitools/codegen/examples/ExampleGenerator::randomNumber | KILLED | `integerMinimumOnly` (JUnit) |
| 128 | 377 | `randomNumber` | `NegateConditionals` | negated conditional | KILLED | `numericTypeIsPreserved` (JUnit) |
| 129 | 378 | `randomNumber` | `Math` | Replaced double multiplication with division | KILLED | `integerPositiveMaximumGeneratesNonZeroWithinRange` (JUnit) |
| 130 | 378 | `randomNumber` | `PrimitiveReturns` | replaced double return with 0.0d for org/openapitools/codegen/examples/ExampleGenerator::randomNumber | KILLED | `integerPositiveMaximumGeneratesNonZeroWithinRange` (JUnit) |
| 131 | 380 | `randomNumber` | `Math` | Replaced double multiplication with division | KILLED | `unboundedNumberUsesDefaultTenRange` (JUnit) |
| 132 | 380 | `randomNumber` | `PrimitiveReturns` | replaced double return with 0.0d for org/openapitools/codegen/examples/ExampleGenerator::randomNumber | KILLED | `floatPrecisionDiffersFromDouble` (JUnit) |
| 133 | 385 | `resolveModelToExample` | `NegateConditionals` | negated conditional | KILLED | `oneOfWithInlineAlternative` (JUnit) |
| 134 | 386 | `resolveModelToExample` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveModelToExample | KILLED | `repeatedComponentReferenceReusesResolvedExample` (JUnit) |
| 135 | 393 | `resolveModelToExample` | `NegateConditionals` | negated conditional | KILLED | `oneOfWithInlineAlternative` (JUnit) |
| 136 | 395 | `resolveModelToExample` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveModelToExample | KILLED | `repeatedCallsAreStable` (JUnit) |
| 137 | 396 | `resolveModelToExample` | `NegateConditionals` | negated conditional | KILLED | `oneOfWithInlineAlternative` (JUnit) |
| 138 | 398 | `resolveModelToExample` | `VoidMethodCall` | removed call to org/openapitools/codegen/examples/ExampleGenerator::traverseSchemaProperties | KILLED | `modelWithNullMediaTypes` (JUnit) |
| 139 | 399 | `resolveModelToExample` | `VoidMethodCall` | removed call to io/swagger/v3/oas/models/media/Schema::setExample | KILLED | `modelWithNullMediaTypes` (JUnit) |
| 140 | 400 | `resolveModelToExample` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveModelToExample | KILLED | `modelWithNullMediaTypes` (JUnit) |
| 141 | 401 | `resolveModelToExample` | `NegateConditionals` | negated conditional | KILLED | `oneOfWithInlineAlternative` (JUnit) |
| 142 | 401 | `resolveModelToExample` | `NegateConditionals` | negated conditional | KILLED | `oneOfWithInlineAlternative` (JUnit) |
| 143 | 403 | `resolveModelToExample` | `VoidMethodCall` | removed call to org/openapitools/codegen/examples/ExampleGenerator::resolveAllOfSchemaProperties | KILLED | `nestedAllOf` (JUnit) |
| 144 | 404 | `resolveModelToExample` | `VoidMethodCall` | removed call to io/swagger/v3/oas/models/media/Schema::setExample | KILLED | `nestedAllOf` (JUnit) |
| 145 | 405 | `resolveModelToExample` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveModelToExample | KILLED | `nestedAllOf` (JUnit) |
| 146 | 406 | `resolveModelToExample` | `NegateConditionals` | negated conditional | KILLED | `topLevelArrayModel` (JUnit) |
| 147 | 406 | `resolveModelToExample` | `NegateConditionals` | negated conditional | KILLED | `oneOfWithInlineAlternative` (JUnit) |
| 148 | 413 | `resolveModelToExample` | `NegateConditionals` | negated conditional | KILLED | `oneOfWithInlineAlternative` (JUnit) |
| 149 | 416 | `resolveModelToExample` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveModelToExample | KILLED | `oneOfWithInlineAlternative` (JUnit) |
| 150 | 417 | `resolveModelToExample` | `NegateConditionals` | negated conditional | KILLED | `topLevelArrayModel` (JUnit) |
| 151 | 417 | `resolveModelToExample` | `NegateConditionals` | negated conditional | KILLED | `topLevelEnumModel` (JUnit) |
| 152 | 418 | `resolveModelToExample` | `NullReturnVals` | replaced return value with null for org/openapitools/codegen/examples/ExampleGenerator::resolveModelToExample | KILLED | `topLevelArrayModel` (JUnit) |
| 153 | 426 | `traverseSchemaProperties` | `NegateConditionals` | negated conditional | KILLED | `modelWithNullMediaTypes` (JUnit) |
| 154 | 431 | `traverseSchemaProperties` | `NegateConditionals` | negated conditional | KILLED | `nestedAllOf` (JUnit) |
| 155 | 431 | `traverseSchemaProperties` | `NegateConditionals` | negated conditional | NO_COVERAGE | — |
| 156 | 432 | `traverseSchemaProperties` | `VoidMethodCall` | removed call to org/openapitools/codegen/examples/ExampleGenerator::resolveAllOfSchemaProperties | KILLED | `nestedAllOf` (JUnit) |
| 157 | 446 | `resolveAllOfSchemaProperties` | `NegateConditionals` | negated conditional | KILLED | `nestedAllOf` (JUnit) |
| 158 | 451 | `resolveAllOfSchemaProperties` | `NegateConditionals` | negated conditional | KILLED | `nestedAllOf` (JUnit) |
| 159 | 454 | `resolveAllOfSchemaProperties` | `NegateConditionals` | negated conditional | KILLED | `allOfMergesProperties` (JUnit) |
| 160 | 460 | `resolveAllOfSchemaProperties` | `NegateConditionals` | negated conditional | KILLED | `allOfWithDanglingReference` (JUnit) |
| 161 | 462 | `resolveAllOfSchemaProperties` | `VoidMethodCall` | removed call to org/openapitools/codegen/examples/ExampleGenerator::traverseSchemaProperties | KILLED | `allOfMergesProperties` (JUnit) |
| 162 | 466 | `resolveAllOfSchemaProperties` | `VoidMethodCall` | removed call to org/openapitools/codegen/examples/ExampleGenerator::traverseSchemaProperties | KILLED | `nestedAllOf` (JUnit) |
| 163 | 472 | `hasValidRef` | `NegateConditionals` | negated conditional | KILLED | `oneOfWithInlineAlternative` (JUnit) |
| 164 | 475 | `hasValidRef` | `NegateConditionals` | negated conditional | KILLED | `firstResolvableAlternative` (JUnit) |
| 165 | 475 | `hasValidRef` | `BooleanTrueReturnVals` | replaced boolean return with true for org/openapitools/codegen/examples/ExampleGenerator::hasValidRef | KILLED | `firstResolvableAlternative` (JUnit) |
| 166 | 478 | `hasValidRef` | `BooleanFalseReturnVals` | replaced boolean return with false for org/openapitools/codegen/examples/ExampleGenerator::hasValidRef | KILLED | `oneOfWithInlineAlternative` (JUnit) |

O "teste que matou" corresponde ao primeiro teste registrado pelo PIT como falhando para o mutante; outros casos das três suítes também podem detectar o mesmo mutante.
