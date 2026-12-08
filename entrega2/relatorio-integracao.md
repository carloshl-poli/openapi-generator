# Relatório de testes de integração — OpenAPI Generator

**Complementação após o prazo.** As execuções e a consolidação deste relatório foram realizadas em 08/12/2026, na branch `entrega2-carlos-pos-prazo`.

## Escopo

Foram executadas as quatro suítes do plano coletivo para o OpenAPI Generator v7.25.0. Elas exercitam a leitura e validação de especificações, a mesclagem, a normalização e geração de código e a geração de exemplos de resposta. Os componentes, os YAMLs e o sistema de arquivos são reais. [Plano de teste de integração](https://docs.google.com/document/d/1ieHIPaIk56Njqnr8YGgVIY2dhYIjm-jcy5ipvg6XQQw/edit?tab=t.0#heading=h.guy3iwfcp9lm)

| Integração | Código | Entradas e oráculos |
| --- | --- | --- |
| Leitura e validação — Gabriel | [OpenApiEvaluatorIntegrationTest](../modules/openapi-generator/src/test/java/org/openapitools/codegen/validations/oas/OpenApiEvaluatorIntegrationTest.java) | [YAMLs do CTM-OE-01](../entrega1/gabriel/testes-manuais/entradas/) · [Petstore](../modules/openapi-generator/src/test/resources/3_0/petstore.yaml) · [Matriz](gabriel/planilha-oraculos-matriz-OpenApiEvaluator.xlsx) |
| Mesclagem — Kauã | [MergedSpecBuilderIntegrationTest](../modules/openapi-generator/src/test/java/org/openapitools/codegen/config/MergedSpecBuilderIntegrationTest.java) | [YAMLs](../modules/openapi-generator/src/test/resources/entrega2/kaua/) · [Matriz](kaua/planilha-oraculos-matriz-MergedSpecBuilder-entrega2.xlsx) |
| Normalização e geração — Carlos Bruno | [OpenAPINormalizerIntegrationTest](../modules/openapi-generator/src/test/java/org/openapitools/codegen/OpenAPINormalizerIntegrationTest.java) | [YAML do CTM-NO-01](../entrega1/ludwig/testes-manuais/entradas/spec-normalizer.yaml) · [Matriz](ludwig/planilha-oraculos-matriz-OpenAPINormalizer.xlsx) |
| Leitura e geração de exemplos — Hygor | [ExampleGeneratorIntegrationTest](https://github.com/carloshl-poli/openapi-generator/blob/ce383b22eac6124f94eb3c438bad25c51c4a1437/modules/openapi-generator/src/test/java/org/openapitools/codegen/examples/ExampleGeneratorIntegrationTest.java) | [YAMLs do CTM-EG-01](../entrega1/hygor/testes-manuais/entradas/) · [YAML do projeto](https://github.com/carloshl-poli/openapi-generator/blob/ce383b22eac6124f94eb3c438bad25c51c4a1437/modules/openapi-generator/src/test/resources/3_0/example_generator_test.yaml) · [Matriz](https://github.com/carloshl-poli/openapi-generator/blob/ce383b22eac6124f94eb3c438bad25c51c4a1437/entrega2/hygor/planilha-oraculos-matriz-ExampleGenerator.xlsx) |

## Execução

O ambiente foi Linux Mint 22.2 x86-64, OpenJDK 21.0.12.1, Maven Wrapper 3.8.8, JUnit Jupiter 5.10.2, Surefire 3.2.5 e swagger-parser 2.1.46. As suítes foram executadas em duas cópias isoladas entre 00h29 e 00h30, horário de Brasília.

| Rodada | Revisão executada | Evidência |
| --- | --- | --- |
| Gabriel, Kauã e Carlos Bruno | `8f891c2c5635642aaa653916771f2fe6b0576a98` | [Log Maven](evidencias-integracao/execucao-20261208/maven-base.log) |
| Hygor | `ce383b22eac6124f94eb3c438bad25c51c4a1437`, branch `entrega2-hygor` | [Log Maven](evidencias-integracao/execucao-20261208/maven-hygor.log) |

Para reproduzir, prepare uma cópia de cada revisão, incluindo `entrega1/` com os YAMLs referenciados pelos testes, e selecione o JDK 21. Na raiz da primeira cópia, execute o comando abaixo. Na cópia da revisão de Hygor, use `-Dtest=ExampleGeneratorIntegrationTest`. Use `-o` quando as dependências já estiverem no cache Maven.

```bash
./mvnw -o -B -Dstyle.color=never -Ddevelocity.enabled=false \
  -pl modules/openapi-generator -am \
  -Dtest=OpenApiEvaluatorIntegrationTest,MergedSpecBuilderIntegrationTest,OpenAPINormalizerIntegrationTest \
  -Dsurefire.failIfNoSpecifiedTests=false -Djacoco.skip=true test
```

Os comandos incluíram os casos com `@Tag("bug-conhecido")`. As duas rodadas retornaram código 1 e `BUILD FAILURE` pelas falhas de asserção registradas abaixo. O Surefire repetiu cada falha duas vezes. A contagem usa os casos individuais do XML e o resumo final do Maven, pois o cabeçalho de alguns XMLs e os resumos TXT refletem a última reexecução.

## Resultados e análise

| Suíte | Executados | Aprovados | Falhas conhecidas | XML Surefire |
| --- | ---: | ---: | ---: | --- |
| OpenApiEvaluatorIntegrationTest | 7 | 6 | 1 | [XML](evidencias-integracao/execucao-20261208/surefire/TEST-org.openapitools.codegen.validations.oas.OpenApiEvaluatorIntegrationTest.xml) |
| MergedSpecBuilderIntegrationTest | 13 | 12 | 1 | [XML](evidencias-integracao/execucao-20261208/surefire/TEST-org.openapitools.codegen.config.MergedSpecBuilderIntegrationTest.xml) |
| OpenAPINormalizerIntegrationTest | 7 | 7 | 0 | [XML](evidencias-integracao/execucao-20261208/surefire/TEST-org.openapitools.codegen.OpenAPINormalizerIntegrationTest.xml) |
| ExampleGeneratorIntegrationTest | 11 | 8 | 3 | [XML](evidencias-integracao/execucao-20261208/surefire/TEST-org.openapitools.codegen.examples.ExampleGeneratorIntegrationTest.xml) |
| **Total** | **38** | **33** | **5** | |

Houve zero falhas novas, zero erros de teste, zero casos ignorados e zero casos excluídos das quatro suítes selecionadas. Os resultados por caso coincidiram com os registros históricos. [Matriz da reexecução](evidencias-integracao/execucao-20261208/matriz-resultados.md) · [Registro de Gabriel](gabriel/README.md#2-integração-item-2) · [Registro de Kauã](kaua/README.md) · [Registro de Carlos Bruno](ludwig/README.md#2-integração-item-2) · [Registro de Hygor](https://github.com/carloshl-poli/openapi-generator/blob/ce383b22eac6124f94eb3c438bad25c51c4a1437/entrega2/hygor/README.md)

| Suíte e caso | Divergência observada | Referência |
| --- | --- | --- |
| Validação, I04 | Sem `--recommend`, o avaliador emitiu o aviso `Unused model: Orphan`. | [Issue #25232](https://github.com/OpenAPITools/openapi-generator/issues/25232) |
| Mesclagem, IT-MSB-04 | Em modo `REF`, o índice de duas especificações com a rota `/users` perdeu o método `GET` da primeira. | [Defeito D01](kaua/README.md#defeito-encontrado-d01) |
| Exemplos, I04 | A geração produziu `celsius=0` e `level=0` para restrições de `celsius ≤ -5` e `level > 0`. | [Issue #25234](https://github.com/OpenAPITools/openapi-generator/issues/25234) |
| Exemplos, I05 | O array `samples` foi gerado com dois itens. O esquema exige pelo menos três. | [Issue #25235](https://github.com/OpenAPITools/openapi-generator/issues/25235) |
| Exemplos, I06 | `metadata` foi serializado como a string `"{}"`. O esquema exige um objeto JSON. | [Issue #25237](https://github.com/OpenAPITools/openapi-generator/issues/25237) |

### Adequação aos critérios do plano

Os totais abaixo indicam o que foi exercitado. Um caso que falhou ainda exercita a classe, a regra ou o limite a que está associado.

| Integração | Critério | Resultado |
| --- | --- | --- |
| Validação | Partições de equivalência e de configuração | Foram exercitadas as sete classes vinculadas à integração na matriz para entradas e diagnósticos (EC03, EC04, EC08, EC09, EC19, EC23 e EC26). As duas classes vinculadas à chave global de recomendações também foram exercitadas, EC05 ligada e EC07 desligada. Em EC07, I04 falhou e I05 confirmou a supressão do aviso de GET com corpo. |
| Mesclagem | Partições de equivalência | Exercitadas 9/9 partições associadas aos casos classificados como partição na aba **Matriz Integração**, incluindo os modos REF e DEEP, a geração Java e as condições de entrada e saída. |
| Mesclagem | Tabela de decisão | Exercitadas 2/2 regras selecionadas pelo plano para conflito de método em DEEP. IT-MSB-05 verificou WARN e IT-MSB-06 verificou FAIL. IT-MSB-04 exercita também a rota repetida em REF. |
| Mesclagem | Valores-limite | Exercitados 2/2 valores no limite inferior de arquivos válidos. IT-MSB-09 executou com zero arquivos válidos e IT-MSB-08 com um. |
| Normalização | Partições por configuração | A matriz vincula CE-03, CE-23 e CE-26 aos casos I02, I05 e I06. Os sete cenários foram aprovados e cobrem também a configuração padrão, as regras isoladas e o consumo direto do modelo. O plano deixa a seleção das partições a validar, portanto a taxa global do critério fica sem medição. |
| Exemplos | Cenários integrados e regressão de defeitos | Foram executados 11/11 cenários. Os oito casos sem a tag `bug-conhecido` passaram. As quatro famílias foram verificadas. I04, I05 e I06 reproduziram F1, F2 e F4. I02 verificou que F3 não se manifesta no fluxo selecionado com entrada lida pelo parser. |

Na seção de exemplos do plano, a verificação de F3 está atribuída ao I07. A matriz e a implementação mostram que ela pertence ao I02. O I07 verifica a composição `allOf` multinível. As métricas históricas de JaCoCo e PIT do Hygor vêm da execução combinada de três suítes e não foram medidas nesta reexecução. [Suíte de Hygor](https://github.com/carloshl-poli/openapi-generator/blob/ce383b22eac6124f94eb3c438bad25c51c4a1437/modules/openapi-generator/src/test/java/org/openapitools/codegen/examples/ExampleGeneratorIntegrationTest.java) · [Métricas históricas](https://github.com/carloshl-poli/openapi-generator/blob/ce383b22eac6124f94eb3c438bad25c51c4a1437/entrega2/hygor/README.md)
