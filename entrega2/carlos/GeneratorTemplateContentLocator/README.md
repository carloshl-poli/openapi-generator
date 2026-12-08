# GeneratorTemplateContentLocator

## 1. Identificação

Unidade U2 da Entrega 2 de COS482, sob responsabilidade de Carlos Henrique de Almeida Leal. O método sob teste é `getFullTemplatePath(String)`, do módulo `openapi-generator`. A versão de referência é OpenAPI Generator v7.25.0. [Plano de testes unitários, seção 7.2](<../Plano de Testes Unitarios OpenAPI generator.docx>)

## 2. Especificação dos requisitos de teste

O Javadoc de `getFullTemplatePath(String)` é a fonte de informação para definir o oráculo de teste.

```java
/**
 * Get the template file path with template dir prepended, and use the library template if exists.
 * <p>
 * Precedence:
 * 1) (template dir)/libraries/(library)
 * 2) (template dir)
 * 3) (embedded template dir)/libraries/(library)
 * 4) (embedded template dir)
 * <p>
 * Where "template dir" may be user defined and "embedded template dir" are the built-in templates for the given generator.
 * <p>
 * Results are cached per {@code relativeTemplateFile} name because the filesystem/classpath probes are expensive
 * and the outcome is constant for the lifetime of this locator instance.
 *
 * @param relativeTemplateFile Template file
 * @return String Full template file path, or {@code null} if the template does not exist in any location
 */
@Override
public String getFullTemplatePath(String relativeTemplateFile)
```

O método deve retornar o caminho do template na primeira localização em que ele existe, segundo a precedência documentada. Se estiver ausente nas quatro localizações, o retorno esperado é `null`.

### Classes de equivalência

Para um mesmo nome de template relativo, os testes usam uma biblioteca configurada e diretórios configurado e embutido distintos. A tabela apresenta as localizações na ordem de precedência do Javadoc.

| Localização | Diretório em que se procura o template |
|---|---|
| L1 | `<template dir>/libraries/<biblioteca>` |
| L2 | `<template dir>` |
| L3 | `<embedded template dir>/libraries/<biblioteca>` |
| L4 | `<embedded template dir>` |

Cada classe reúne combinações de existência com o mesmo resultado esperado. A presença do template em uma localização de menor prioridade não altera esse resultado.

| Classe | Condição | Retorno esperado |
|---|---|---|
| CE01 | O template existe em L1. | Caminho do template em L1. |
| CE02 | O template está ausente em L1 e existe em L2. | Caminho do template em L2. |
| CE03 | O template está ausente em L1 e L2 e existe em L3. | Caminho do template em L3. |
| CE04 | O template está ausente em L1, L2 e L3 e existe em L4. | Caminho do template em L4. |
| CE05 | O template está ausente nas quatro localizações. | `null`. |

### Tabela de decisão e requisitos de teste

Cada linha define um requisito de teste. **S** indica que o template existe, **N** indica ausência e **—** indica que a existência pode variar sem alterar o retorno esperado.

| Requisito | L1 | L2 | L3 | L4 | Classe | Retorno esperado |
|---|:-:|:-:|:-:|:-:|---|---|
| RT01 | S | N | N | N | CE01 | Caminho em L1 |
| RT02 | N | S | N | N | CE02 | Caminho em L2 |
| RT03 | N | N | S | N | CE03 | Caminho em L3 |
| RT04 | N | N | N | S | CE04 | Caminho em L4 |
| RT05 | N | N | N | N | CE05 | `null` |
| RT06 | S | S | — | — | CE01 | Caminho em L1 |
| RT07 | S | N | S | — | CE01 | Caminho em L1 |
| RT08 | S | N | N | S | CE01 | Caminho em L1 |
| RT09 | N | S | S | — | CE02 | Caminho em L2 |
| RT10 | N | S | N | S | CE02 | Caminho em L2 |
| RT11 | N | N | S | S | CE03 | Caminho em L3 |

RT01–RT04 verificam o caminho retornado quando o template existe em uma única localização. RT05 verifica a ausência total. RT06–RT11 verificam a precedência entre os seis pares de localizações. A tabela abrange as 16 combinações de presença e ausência.

A seção 3 especificará pelo menos um caso para cada requisito. Nos casos de precedência, usar **N** nas células **—** permite isolar o par de localizações. A meta é satisfazer os 11 requisitos.

## 3. Especificação dos casos de teste

Cada caso usa uma nova instância de `GeneratorTemplateContentLocator` e um mock de `CodegenConfig` com a biblioteca `lib-teste`. O diretório configurado (`<temp>`) é temporário e contém os arquivos de L1 e L2. Os recursos de L3 e L4 ficam no classpath de teste, em `<embutido>` (`cos482/u2/embutido`).

O template existe apenas nas localizações indicadas. Cada caso chama `getFullTemplatePath` com a entrada da tabela e compara o retorno com o caminho esperado ou com `null`.

[Código da suíte](../../../modules/openapi-generator/src/test/java/org/openapitools/codegen/templating/GeneratorTemplateContentLocatorTest.java) · [Recursos de teste](../../../modules/openapi-generator/src/test/resources/cos482/u2/embutido/)

| Caso | Requisito | Entrada | Template presente em | Retorno esperado |
|---|---|---|---|---|
| CT01 | RT01 | `sem-embutido.mustache` | L1 | `<temp>/libraries/lib-teste/sem-embutido.mustache` |
| CT02 | RT02 | `sem-embutido.mustache` | L2 | `<temp>/sem-embutido.mustache` |
| CT03 | RT03 | `biblioteca.mustache` | L3 | `<embutido>/libraries/lib-teste/biblioteca.mustache` |
| CT04 | RT04 | `raiz.mustache` | L4 | `<embutido>/raiz.mustache` |
| CT05 | RT05 | `sem-embutido.mustache` | Nenhuma | `null` |
| CT06 | RT06 | `sem-embutido.mustache` | L1 e L2 | `<temp>/libraries/lib-teste/sem-embutido.mustache` |
| CT07 | RT07 | `biblioteca.mustache` | L1 e L3 | `<temp>/libraries/lib-teste/biblioteca.mustache` |
| CT08 | RT08 | `raiz.mustache` | L1 e L4 | `<temp>/libraries/lib-teste/raiz.mustache` |
| CT09 | RT09 | `biblioteca.mustache` | L2 e L3 | `<temp>/biblioteca.mustache` |
| CT10 | RT10 | `raiz.mustache` | L2 e L4 | `<temp>/raiz.mustache` |
| CT11 | RT11 | `ambos.mustache` | L3 e L4 | `<embutido>/libraries/lib-teste/ambos.mustache` |

## 4. Execução

A rodada de 07/12/2026 usou Linux x86-64, OpenJDK 21.0.12.1, Maven Wrapper 3.8.8 e Surefire 3.2.5. O código de produção executado estava no HEAD `2bff8c16bca8`, com a nova suíte na cópia de trabalho.

1. Selecione o JDK 21, abra um terminal na raiz do repositório e confira `./mvnw -version`.
2. Crie um diretório para a rodada e execute apenas a suíte do U2. O comando usa o cache local do Maven (`-o`), desativa o Develocity para evitar gravações no cache da extensão e desativa o JaCoCo para preservar relatórios anteriores. Se as dependências ainda precisarem ser baixadas, remova `-o`.

   ```bash
   evidencias=entrega2/carlos/GeneratorTemplateContentLocator/evidencias
   rodada=$(mktemp -d "$evidencias/execucao-XXXXXX")
   ./mvnw -o -B -Dstyle.color=never -Ddevelocity.enabled=false \
     -pl modules/openapi-generator -am -Dtest=GeneratorTemplateContentLocatorTest \
     -Dsurefire.failIfNoSpecifiedTests=false -Djacoco.skip=true test \
     > "$rodada/maven.log" 2>&1
   ```

3. Confira `BUILD SUCCESS` e os 11 casos no log. Copie o XML do Surefire para o diretório da rodada.

   ```bash
   tail -30 "$rodada/maven.log"
   cp modules/openapi-generator/target/surefire-reports/TEST-org.openapitools.codegen.templating.GeneratorTemplateContentLocatorTest.xml "$rodada/"
   ```

[Log Maven](evidencias/execucao-20261207-215501/maven.log) · [Relatório Surefire](evidencias/execucao-20261207-215501/TEST-org.openapitools.codegen.templating.GeneratorTemplateContentLocatorTest.xml)

## 5. Resultados e análise

Foram executados 11 casos. Todos passaram, com zero falhas, erros ou casos ignorados. A suíte levou 0,422 s segundo o Surefire.

| Caso | Requisito | Retorno confirmado | Resultado |
|---|---|---|---|
| CT01 | RT01 | Caminho em L1 | PASS |
| CT02 | RT02 | Caminho em L2 | PASS |
| CT03 | RT03 | Caminho em L3 | PASS |
| CT04 | RT04 | Caminho em L4 | PASS |
| CT05 | RT05 | `null` | PASS |
| CT06 | RT06 | Caminho em L1 | PASS |
| CT07 | RT07 | Caminho em L1 | PASS |
| CT08 | RT08 | Caminho em L1 | PASS |
| CT09 | RT09 | Caminho em L2 | PASS |
| CT10 | RT10 | Caminho em L2 | PASS |
| CT11 | RT11 | Caminho em L3 | PASS |

**Adequação funcional de 100% (11/11).** Os casos confirmaram os quatro caminhos isolados, o retorno de `null` e a precedência nos seis pares de localizações.
