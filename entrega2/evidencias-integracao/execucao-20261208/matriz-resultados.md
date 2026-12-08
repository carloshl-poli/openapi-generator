# Resultados por cenário de integração

As entradas e os resultados esperados vêm das matrizes dos integrantes. O resultado de cada cenário vem do XML Surefire da reexecução de 08/12/2026. Cada método é contado uma vez.

## Gabriel — leitura e validação

[XML Surefire](surefire/TEST-org.openapitools.codegen.validations.oas.OpenApiEvaluatorIntegrationTest.xml)

| Caso | Oráculo | Entrada ou configuração | Resultado esperado | Resultado | Método JUnit |
| --- | --- | --- | --- | --- | --- |
| I01 | R14 | spec-valida.yaml | 0 erros e 0 avisos | Aprovado | `i01ValidSpecificationHasNoIssues` |
| I02 | R14 | spec-sem-info.yaml | Parser: "attribute info is missing"; avaliador sem exceção e sem resultados | Aprovado | `i02MissingInfoIsReportedByParser` |
| I03 | R14 | spec-recomendacoes.yaml | Avisos exatamente: "Unused model: Orphan" e GET/HEAD com body | Aprovado | `i03RecommendationsEnabled` |
| I04 | R03 | spec-recomendacoes.yaml | Nenhum aviso | Falha conhecida | `i04RecommendationsDisabled` |
| I05 | R14 | spec-recomendacoes.yaml | Aviso de GET/HEAD com body suprimido | Aprovado | `i05GetWithBodySuppressedWithoutRecommend` |
| I06 | R11 | spec-tags-duplicadas.yaml ([pet, pet, store]) | Parser: "attribute tags.pet is repeated"; aviso "Duplicated tag(s): pet" sem store | Aprovado | `i06DuplicatedTags` |
| I07 | R14 | src/test/resources/3_0/petstore.yaml | 0 erros; nenhum aviso de tag duplicada | Aprovado | `i07PetstoreHasNoErrors` |

## Kauã — mesclagem

[XML Surefire](surefire/TEST-org.openapitools.codegen.config.MergedSpecBuilderIntegrationTest.xml)

| Caso | Oráculo | Entrada ou configuração | Resultado esperado | Resultado | Método JUnit |
| --- | --- | --- | --- | --- | --- |
| IT-MSB-01 | R03/R14 | spec1-users.yaml, spec2-orders.yaml | Documento único que o parser lê; operationIds, 2 schemas, servers [api.empresa.com/v1, orders.empresa.com] | Aprovado | `deepMergeOfRealFilesIsParsable` |
| IT-MSB-02 | R21 | Documento DEEP → gerador java | User.java, Order.java; APIs com getUsers(, createUser(, getOrders( | Aprovado | `deepMergeFeedsCodeGeneration` |
| IT-MSB-03 | R02/R20 | spec1 + spec2 em REF | $ref ../entradas/spec2-orders.yaml#/paths/~1orders resolvido; schema Order disponível | Aprovado | `refIndexResolvesToOriginalFiles` |
| IT-MSB-04 | R20 | /users em spec1 (GET) e spec2 (POST) | GET e POST /users presentes (ou aviso/erro conforme estratégia) | Falha conhecida | `refWithSamePathInTwoFilesKeepsBothOperations` |
| IT-MSB-05 | R08 | spec1 + spec-conflito-metodo.yaml | GET /users = getUsers (primeiro) | Aprovado | `realMethodConflictUnderWarnKeepsFirst` |
| IT-MSB-06 | R08/R19 | spec1 + spec-conflito-metodo.yaml | SpecMergeException com "GET /users"; nenhum arquivo escrito | Aprovado | `realMethodConflictUnderFailWritesNothing` |
| IT-MSB-07 | R05 | spec1 + spec-incompativel-31.yaml | Exceção cita [3.0.3, 3.1.0] | Aprovado | `realIncompatibleVersionsRejected` |
| IT-MSB-08 | R01 | a-invalido.yaml + b-users.yaml | Inválido ignorado; rotas do válido presentes | Aprovado | `invalidFileInDirectoryIsIgnored` |
| IT-MSB-09 | R01 | Só invalido.yaml | "No valid specifications found to merge" | Aprovado | `onlyInvalidFilesFail` |
| IT-MSB-10 | R19 | Mesma pasta, 2 execuções | Saídas idênticas; saída anterior não vira entrada | Aprovado | `rerunInSameDirectoryIgnoresPreviousOutput` |
| IT-MSB-11 | R19 | Pasta chamada api.json no lugar do arquivo | Fusão não é bloqueada | Aprovado | `undeletableLeftoverDoesNotBlockMerge` |
| IT-MSB-12 | R01/R19 | Caminho que não existe | Mensagem "Exception while listing files in spec root directory"; causa NoSuchFileException | Aprovado | `missingInputDirectoryFails` |
| IT-MSB-13 | R19 | outputDir aponta para um arquivo (REF e DEEP) | SpecMergeException com causa IOException nos dois modos | Aprovado | `outputDirectoryThatIsAFileFails` |

## Carlos Bruno — normalização e geração

[XML Surefire](surefire/TEST-org.openapitools.codegen.OpenAPINormalizerIntegrationTest.xml)

| Caso | Oráculo | Entrada ou configuração | Resultado esperado | Resultado | Método JUnit |
| --- | --- | --- | --- | --- | --- |
| I01 | R00/R01 | spec-normalizer.yaml, regras padrão, gerador java | Pet.active Boolean; PetApi e BasicApi | Aprovado | `i01DefaultRules` |
| I02 | R00 | DISABLE_ALL | ActiveEnum gerado | Aprovado | `i02DisableAll` |
| I03 | R04 | KEEP_ONLY_FIRST_TAG_IN_OPERATION | só PetApi com getPet | Aprovado | `i03KeepOnlyFirstTag` |
| I04 | R06 | REMOVE_X_INTERNAL | AdminApi com adminStatus | Aprovado | `i04RemoveXInternal` |
| I05 | R05 | SET_TAGS_FOR_ALL_OPERATIONS=loja | só LojaApi com as 2 operações | Aprovado | `i05SetTagsForAllOperations` |
| I06 | R15 | FILTER inválido | erro registrado e código gerado mesmo assim | Aprovado | `i06InvalidFilterFailsSafe` |
| I07 | R02/R01 | parser + normalizador sem gerador | Status sem oneOf; active sem enum; info mantida | Aprovado | `i07ParserAndNormalizer` |

## Hygor — leitura e geração de exemplos

[XML Surefire](surefire/TEST-org.openapitools.codegen.examples.ExampleGeneratorIntegrationTest.xml)

| Caso | Oráculo | Entrada ou configuração | Resultado esperado | Resultado | Método JUnit |
| --- | --- | --- | --- | --- | --- |
| I01 | R12 | spec-exemplos.yaml GET /pets/{id} (200, application/json) | id=10, name="Rex", autorreferência parent cortada | Aprovado | `i01SpecExemplosPetPreservesExamplesAndCutsSelfRef` |
| I02 | R03 | spec-exemplos.yaml GET /status (200, application/json) | contentType=application/json; {id:1, name:"Rex"} (não aciona #25236) | Aprovado | `i02SpecExemplosInlineObjectExampleWorksAcrossParserBoundary` |
| I03 | R04 | spec-objeto-livre.yaml GET /health (200, application/json) | contentType=application/json; {status:"UP", uptime:42} | Aprovado | `i03SpecObjetoLivrePreservesFreeFormExample` |
| I04 | R07 | spec-exemplos.yaml GET /temperature (Reading: celsius max -5, level exclMin 0) | celsius <= -5 e level > 0 | Falha conhecida | `i04SpecExemplosReadingNumericConstraints` |
| I05 | R09 | spec-exemplos.yaml GET /temperature (Reading.samples minItems=3) | Array com >= 3 itens | Falha conhecida | `i05SpecExemplosReadingArrayMinItems` |
| I06 | R12 | spec-exemplos.yaml GET /temperature (Reading.metadata type:object) | metadata é objeto JSON ({}) | Falha conhecida | `i06SpecExemplosReadingEmptyObjectMetadata` |
| I07 | R13 | example_generator_test.yaml GET /generate_from_response_schema_with_allOf_child_composed_model | Propriedades dos 3 níveis mescladas no JSON | Aprovado | `i07UpstreamSpecAllOfHierarchy` |
| I08 | R13 | example_generator_test.yaml endpoints oneOf e anyOf | Ambos resolvem ExampleSchema ("example schema property value") | Aprovado | `i08UpstreamSpecOneOfAndAnyOfResolveFirstAlternative` |
| I09 | R04 | example_generator_test.yaml GET /generate_from_response_schema_with_date_format | date_with_example="2024-01-01", date_without_example="2000-01-23" | Aprovado | `i09UpstreamSpecDateParsedFromYamlFormattedInUtc` |
| I10 | R01 | Spec YAML Catalog API (Book + Author, produces JSON e XML, xml.name="book") | 2 entradas: JSON com UUID/enum/$ref e XML com <book>/<title> | Aprovado | `i10MultiComponentSpecGeneratesBothJsonAndXml` |
| I11 | R12 | Spec YAML Org API (Department <-> Manager, maxItems=3, additionalProperties uri) | Ordem [code,tags,labels,lead], 3 tags, uri no mapa, ciclo cortado | Aprovado | `i11MultiComponentSpecIndirectCycleMapArrayAndPropertyOrder` |
