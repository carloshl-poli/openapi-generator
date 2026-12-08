# IgnoreLineParser

## 1. Identificação

Unidade U1 da Entrega 2 de COS482, sob responsabilidade de Carlos Henrique de Almeida Leal. O método sob teste é `parse(String)`, do módulo `openapi-generator`. A versão de referência é OpenAPI Generator v7.25.0. [Plano de testes unitários, seção 7.1](<../Plano de Testes Unitarios OpenAPI generator.docx>)

## 2. Especificação dos requisitos de teste

### 2.1 Teste funcional

#### Base de teste

- **Documentação de `.openapi-generator-ignore`.** Os exemplos mostram `#` no início de comentários, `!` no início de padrões de reinclusão, `/` no início de caminhos relativos à raiz, `/` no fim de padrões de diretório e `**` em padrões recursivos como `docs/**` e `src/**/Api/`. [Formato do arquivo de exclusão](../../../docs/customization.md#ignore-file-format)
- **Código das classes consumidoras.** `Rule.create()` recebe a `List<Part>` de `parse`, trata a lista vazia como ausência de regra e converte `ParserException` em `InvalidRule`. `Rule.getNegated()` consulta o primeiro token e `Rule.create()` consulta o último para identificar padrões de diretório. `Rule.getPattern()` concatena os valores das partes que compõem o padrão na ordem recebida. Esse uso fundamenta a verificação da ordem relativa e da correspondência entre token e valor. [Rule.java](../../../modules/openapi-generator/src/main/java/org/openapitools/codegen/ignore/rules/Rule.java)
- **Documentação de `.gitignore`.** Referência complementar para linha vazia, escapes `\#` e `\!` no início de padrões, espaços finais comuns e escapados e contextos de `*` e `**`. O manual histórico considera inválidas as demais sequências de asteriscos consecutivos. O manual atual as trata como asteriscos comuns. `Rule.create()` registra a interpretação histórica. [Manual do Git 2.0.5](https://git-scm.com/docs/gitignore/2.0.5#_pattern_format) · [Manual atual do Git](https://git-scm.com/docs/gitignore#_pattern_format) · [Rule.java](../../../modules/openapi-generator/src/main/java/org/openapitools/codegen/ignore/rules/Rule.java#L183)

#### Comportamentos esperados

| Elemento | Comportamento para derivar os requisitos |
|---|---|
| Linha vazia e texto comum | A lista vazia representa uma linha sem elementos, conforme adotado na Entrega 1. O texto comum mantém seu conteúdo na lista de `Part`. |
| Comentário | `#` na primeira posição identifica um comentário. `\#` na primeira posição representa um `#` literal. |
| Negação e escape | `!` inicial seguido de um padrão identifica uma negação. `\!` representa uma exclamação literal nos contextos de escape adotados. |
| Espaços | O espaço final comum é descartado. O espaço escapado é preservado na sua posição no padrão. |
| Barras | A barra inicial indica a raiz, a interna separa componentes e a final indica um padrão de diretório. |
| Curingas | `*` e `**` são distinguidos nos contextos documentados, como `docs/*`, `docs/**` e `src/**/Api/`. |
| Lista de partes | A lista preserva a ordem relativa dos elementos reconhecidos. Cada parte tem um token correspondente à sua função e um valor compatível com o conteúdo representado. |

#### Classes de equivalência e requisitos funcionais

O plano distingue categorias sintáticas e seus contextos de entrada. Cada classe abaixo se aplica à linha inteira ou ao elemento indicado. Uma linha pode exercitar mais de uma classe, como `dir/*`, que contém texto, barra interna e asterisco simples. Os nomes dos tokens seguem a representação usada na Entrega 1. [Plano de testes unitários, seção 7.1.4](<../Plano de Testes Unitarios OpenAPI generator.docx>) · [Planilha da Entrega 1](../../../entrega1/carlos/Oraculos-e-Matriz-de-Testes-IgnoreLineParser.xlsx)

| Classe | Condição de entrada | Requisito de teste | Resultado esperado |
|---|---|---|---|
| CE01 | Linha de comprimento zero. | RF01 | Retornar uma lista vazia. |
| CE02 | Trecho de texto comum, inclusive `#` ou `!` sem função sintática e espaços internos comuns. | RF02 | Representar o trecho como `TEXT`, preservando seu conteúdo. |
| CE03 | Linha iniciada por `#` sem escape. | RF03 | Retornar um único `COMMENT` com a linha completa como valor. |
| CE04 | Linha iniciada por `\#`. | RF04 | Tratar o `#` como parte literal do texto e omitir a barra de escape nesse trecho. |
| CE05 | `!` inicial sem escape, seguido de um padrão. | RF05 | Retornar `NEGATE` como primeiro token, com valor `!`, seguido das partes do padrão. |
| CE06 | Exclamação escapada em um padrão. | RF06 | Representar `\!` como `ESCAPED_EXCLAMATION` e preservar sua posição relativa. |
| CE07 | Espaço escapado em um padrão. | RF07 | Representar a barra seguida de espaço como `ESCAPED_SPACE` e preservar sua posição relativa. |
| CE08 | Um ou mais espaços comuns no fim do padrão. | RF08 | Descartar os espaços finais e preservar as partes anteriores. |
| CE09 | Asterisco simples fora de comentário. | RF09 | Representar `*` como `MATCH_ANY`. |
| CE10 | Dois asteriscos no início seguidos de `/`, no fim precedidos de `/` ou entre duas barras. | RF10 | Representar `**` como um único `MATCH_ALL`. |
| CE11 | Três ou mais asteriscos consecutivos fora de comentário. | RF11 | Lançar `ParserException` no início, no meio ou no fim do padrão, inclusive quando a sequência ocupa toda a linha. |
| CE12 | Barra no início de um caminho, com conteúdo depois dela. | RF12 | Representar `/` como `ROOTED_MARKER`. |
| CE13 | Barra entre componentes do caminho. | RF13 | Representar `/` como `PATH_DELIM`. |
| CE14 | Barra no fim de um caminho, com conteúdo antes dela. | RF14 | Representar `/` como `DIRECTORY_MARKER`. |
| CE15 | `!` isolado, sem padrão de negação. | RF16 | Lançar `ParserException`. |

**RF15 — Consistência da saída.** Todo retorno bem-sucedido deve ser uma `List<Part>` não nula. Cada parte deve ter token não nulo e valor compatível com o elemento representado. A lista deve preservar a ordem relativa desses elementos. Esse requisito se aplica aos casos com retorno bem-sucedido.

RF11 adota o oráculo da Entrega 1 para sequências de três ou mais asteriscos, com base na interpretação histórica e no tratamento de exceções pelo consumidor. RF16 adota `ParserException` para a negação sem padrão, cujo erro a documentação do formato deixa em aberto. T20 caracteriza o retorno para `**` isolado na versão de referência. RF10 cobre os contextos delimitados descritos nas fontes. [Planilha da Entrega 1](../../../entrega1/carlos/Oraculos-e-Matriz-de-Testes-IgnoreLineParser.xlsx) · [Rule.java](../../../modules/openapi-generator/src/main/java/org/openapitools/codegen/ignore/rules/Rule.java#L165)

#### Análise de valores-limite

Os limites selecionados exercitam mudanças de comprimento, posição ou quantidade que alteram a classificação ou a saída. `␠` representa um espaço U+0020. As entradas abaixo são representantes para a derivação dos casos da seção 3.

| Limite | Valores e posições a exercitar | Exemplos de entrada | Requisitos |
|---|---|---|---|
| VL01 | Comprimento zero e menor comprimento não vazio. | `""`, `a` | RF01, RF02 |
| VL02 | `#` na primeira posição, na segunda posição e escapado no início. | `#b`, `a#b`, `\#b` | RF02–RF04 |
| VL03 | `!` inicial com o menor padrão não vazio, `!` na segunda posição e `!` escapado no início. | `!a`, `a!b`, `\!a` | RF02, RF05, RF06 |
| VL04 | Exclamação escapada isolada, no início, entre trechos de texto e no fim. | `\!`, `\!a`, `a\!b`, `a\!` | RF06, RF15 |
| VL05 | Espaço escapado isolado, no início, entre trechos de texto e no fim. | `\␠`, `\␠a`, `a\␠b`, `a\␠` | RF07, RF15 |
| VL06 | Zero, um e dois espaços finais comuns, além de um espaço comum interno. | `a`, `a␠`, `a␠␠`, `a␠b` | RF02, RF08 |
| VL07 | Barra na primeira posição, entre componentes e na última posição. | `/a`, `a/b`, `a/` | RF12–RF14 |
| VL08 | Um, dois, três e quatro asteriscos consecutivos após uma barra. | `a/*`, `a/**`, `a/***`, `a/****` | RF09–RF11 |
| VL09 | Par de asteriscos no início, no interior e no fim, em contextos delimitados. | `**/a`, `a/**/b`, `a/**` | RF10 |
| VL10 | Três asteriscos no início, no interior e no fim, inclusive como linha inteira. | `***a`, `a***b`, `a***`, `***` | RF11 |

O plano estabelece **100% de cobertura das fronteiras das classes de equivalência**. A seção 3 deve associar casos a cada classe e a cada variante de fronteira selecionada, com o resultado esperado e o requisito correspondente. [Plano de testes unitários, seção 7.1.6](<../Plano de Testes Unitarios OpenAPI generator.docx>)

### 2.2 Teste estrutural

Os requisitos são as arestas do grafo de fluxo de controle de `parse`, conforme o critério **todas-arestas**. A meta é atingir **pelo menos 80% de cobertura de desvios na classe**, medida pelo JaCoCo.

![Grafo de fluxo de controle do parser refatorado, com as decisões D01 a D18](gfc-parse-refatorado.svg)

As saídas V e F e os ramos dos `switch` identificam 41 desvios para rastrear na seção 3.2. O grafo inclui `parse` e os métodos privados que ele chama. [Grafo anterior à refatoração](gfc-parse.svg)

### 2.3 Teste baseado em defeitos

O critério é **análise de mutantes**. Cada alteração gerada pelo PIT para a classe `IgnoreLineParser` define um requisito de teste a ser verificado com os oráculos da seção 2.1. A meta é atingir **pelo menos 80% de escore de mutação na classe**. [Plano de testes unitários, seções 7.1.4 e 7.1.6](<../Plano de Testes Unitarios OpenAPI generator.docx>)

| Requisito | Operador | Efeito a distinguir |
|---|---|---|
| RM01 | `NegateConditionalsMutator` | Inversão de uma decisão que altera o token, o valor ou a exceção. |
| RM02 | `ConditionalsBoundaryMutator` | Mudança no tratamento do valor que delimita uma condição. |
| RM03 | `MathMutator` | Mudança na aritmética dos índices que altera o caractere lido ou a identificação do fim da linha. |
| RM04 | `PrimitiveReturnsMutator` | Substituição do próximo índice por zero. |
| RM05 | `EmptyObjectReturnValsMutator` | Substituição de uma lista com partes por uma lista vazia. |
| RM06 | `VoidMethodCallMutator` | Supressão de chamadas que emitem partes ou acumulam texto. |

## 3. Especificação dos casos de teste

### 3.1 Teste funcional

A suíte reaproveita T01–T33 da Entrega 1 e acrescenta T34–T40 para completar as fronteiras. RF15 é verificado nos casos que esperam uma lista pela comparação da quantidade, da ordem, dos tokens e dos valores. `␠` indica um espaço U+0020. [Código da suíte](../../../modules/openapi-generator/src/test/java/org/openapitools/codegen/ignore/rules/IgnoreLineParserTest.java) · [Matriz da Entrega 1](../../../entrega1/carlos/Oraculos-e-Matriz-de-Testes-IgnoreLineParser.xlsx)

| Caso | Entrada | Requisitos | Resultado esperado |
|---|---|---|---|
| T01 | `""` | RF01 | `[]` |
| T02 | `file` | RF02 | `[TEXT("file")]` |
| T03 | `abc*def` | RF02, RF09 | `[TEXT("abc"), MATCH_ANY("*"), TEXT("def")]` |
| T04 | `#comentario` | RF03 | `[COMMENT("#comentario")]` |
| T05 | `# !*** /` | RF03 | `[COMMENT("# !*** /")]` |
| T06 | `\#foo` | RF04 | `[TEXT("#foo")]` |
| T07 | `\##emacs_bak_file##` | RF04 | `[TEXT("##emacs_bak_file##")]` |
| T08 | `a#b` | RF02 | `[TEXT("a#b")]` |
| T09 | `!` | RF16 | `ParserException` |
| T10 | `!file` | RF02, RF05 | `[NEGATE("!"), TEXT("file")]` |
| T11 | `a!b` | RF02 | `[TEXT("a!b")]` |
| T12 | `\!` | RF06 | `[ESCAPED_EXCLAMATION("\!")]` |
| T13 | `\!foo` | RF02, RF06 | `[ESCAPED_EXCLAMATION("\!"), TEXT("foo")]` |
| T14 | `\␠` | RF07 | `[ESCAPED_SPACE("\␠")]` |
| T15 | `\␠foo` | RF02, RF07 | `[ESCAPED_SPACE("\␠"), TEXT("foo")]` |
| T16 | `***a` | RF11 | `ParserException` |
| T17 | `****` | RF11 | `ParserException` |
| T18 | `***` | RF11 | `ParserException` |
| T19 | `a***b` | RF11 | `ParserException` |
| T20 | `**` | Caracterização | `[MATCH_ALL("**")]` |
| T21 | `dir/**` | RF02, RF10, RF13 | `[TEXT("dir"), PATH_DELIM("/"), MATCH_ALL("**")]` |
| T22 | `*` | RF09 | `[MATCH_ANY("*")]` |
| T23 | `dir/*` | RF02, RF09, RF13 | `[TEXT("dir"), PATH_DELIM("/"), MATCH_ANY("*")]` |
| T24 | `/dir` | RF02, RF12 | `[ROOTED_MARKER("/"), TEXT("dir")]` |
| T25 | `dir/` | RF02, RF14 | `[TEXT("dir"), DIRECTORY_MARKER("/")]` |
| T26 | `dir/file` | RF02, RF13 | `[TEXT("dir"), PATH_DELIM("/"), TEXT("file")]` |
| T27 | `file␠␠` | RF02, RF08 | `[TEXT("file")]` |
| T28 | `foo␠bar` | RF02 | `[TEXT("foo bar")]` |
| T29 | `a\!b` | RF06 | `[TEXT("a"), ESCAPED_EXCLAMATION("\!"), TEXT("b")]` |
| T30 | `foo\␠` | RF07 | `[TEXT("foo"), ESCAPED_SPACE("\␠")]` |
| T31 | `a\␠b` | RF07 | `[TEXT("a"), ESCAPED_SPACE("\␠"), TEXT("b")]` |
| T32 | `a***` | RF11 | `ParserException` |
| T33 | `**/foo` | RF02, RF10, RF13 | `[MATCH_ALL("**"), PATH_DELIM("/"), TEXT("foo")]` |
| T34 | `a` | RF02 | `[TEXT("a")]` |
| T35 | `!a` | RF02, RF05 | `[NEGATE("!"), TEXT("a")]` |
| T36 | `a\!` | RF06 | `[TEXT("a"), ESCAPED_EXCLAMATION("\!")]` |
| T37 | `a␠` | RF02, RF08 | `[TEXT("a")]` |
| T38 | `a/***` | RF11 | `ParserException` |
| T39 | `a/****` | RF11 | `ParserException` |
| T40 | `a/**/b` | RF02, RF10, RF13 | `[TEXT("a"), PATH_DELIM("/"), MATCH_ALL("**"), PATH_DELIM("/"), TEXT("b")]` |

A tabela relaciona cada limite aos casos que exercitam suas variantes na ordem da seção 2.1.

| Limite | Casos |
|---|---|
| VL01 | T01, T34 |
| VL02 | T04, T08, T06 |
| VL03 | T35, T11, T13 |
| VL04 | T12, T13, T29, T36 |
| VL05 | T14, T15, T31, T30 |
| VL06 | T34, T37, T27, T28 |
| VL07 | T24, T26, T25 |
| VL08 | T23, T21, T38, T39 |
| VL09 | T33, T40, T21 |
| VL10 | T16, T19, T32, T18 |

### 3.2 Teste estrutural

A tabela mostra um caso para cada saída exercitada das decisões do [GFC](gfc-parse-refatorado.svg). A relação foi traçada pelo fluxo do código para as entradas da suíte e conferida com os totais de desvios por linha do JaCoCo. O símbolo `—` indica uma saída sem caso correspondente.

| Decisão | Saídas e casos representativos |
|---|---|
| D01 | V (T02), F (T01) |
| D02 | V (T02), F (T01) |
| D03 | V (T01), F (T02) |
| D04 | `#` (T04), `!` (T09), `/` (T24), `\` (T06), `outro` (T02) |
| D05 | V (T09), F (T10) |
| D06 | V (T06), F (—) |
| D07 | V (T06), F (T12) |
| D08 | V (T02), F (T02) |
| D09 | `*` (T03), `/` (T21), `\` (T12), `outro` (T02) |
| D10 | V (T16), F (T03) |
| D11 | V (T16), F (T20) |
| D12 | V (T16), F (T33) |
| D13 | V (T03), F (T22) |
| D14 | V (T14), F (T12) |
| D15 | V (T12), F (—) |
| D16 | V (T25), F (T21) |
| D17 | V (T21), F (T33) |
| D18 | V (—), F (T21) |

### 3.3 Teste baseado em defeitos

O POM exclui do PIT os sete casos marcados com `bug-conhecido` (T18, T29–T32, T36 e T38). Os 33 casos restantes passaram no JUnit e compõem a suíte de mutação. A tabela identifica os casos que mataram ao menos um mutante de cada família. [POM do módulo](../../../modules/openapi-generator/pom.xml) · [Relatórios originais](evidencias/execucao-20261207-refatoracao/relatorios-originais.zip)

| Requisito | Casos registrados no XML do PIT |
|---|---|
| RM01 | T05, T07, T09, T12, T17, T22, T25, T26, T34 |
| RM02 | T05, T22, T34, T40 |
| RM03 | T12, T14, T17, T20, T22, T25, T34 |
| RM04 | T05. O PIT registrou sete timeouts e um mutante sem cobertura para esse operador. |
| RM05 | T05 |
| RM06 | T03, T25, T26 |

## 4. Execução

### 4.1 Teste funcional

A rodada de 07/12/2026 usou Linux x86-64, OpenJDK 21.0.12.1, Maven Wrapper 3.8.8 e Surefire 3.2.5. A cópia de execução partiu do commit `2bff8c16bca8` e recebeu o parser refatorado e a suíte local de 40 casos com sete tags `bug-conhecido`. [Inspeção e refatoração](sonarqube.md)

1. Na raiz do repositório, selecione o JDK 21 e confira `./mvnw -version`. Prepare uma cópia temporária para preservar os relatórios anteriores.

   ```bash
   rodada=$(mktemp -d)
   mkdir "$rodada/repo"
   git archive HEAD pom.xml mvnw .mvn modules docs google_checkstyle.xml |
     tar -xf - -C "$rodada/repo"
   fonte=modules/openapi-generator/src/main/java/org/openapitools/codegen/ignore/rules/IgnoreLineParser.java
   teste=modules/openapi-generator/src/test/java/org/openapitools/codegen/ignore/rules/IgnoreLineParserTest.java
   cp "$fonte" "$rodada/repo/$fonte"
   cp "$teste" "$rodada/repo/$teste"
   cd "$rodada/repo"
   ```

2. Execute a classe de teste completa. O Maven usa a opção de ignorar falhas para concluir a geração do relatório JaCoCo. O resultado funcional é o resumo do Surefire.

   ```bash
   ./mvnw -o -B -Dstyle.color=never -Ddevelocity.enabled=false \
     -pl modules/openapi-generator -am -Dtest=IgnoreLineParserTest \
     -Dsurefire.failIfNoSpecifiedTests=false -Dmaven.test.failure.ignore=true test \
     > "$rodada/junit-jacoco.log" 2>&1
   ```

3. Confira o total de casos e as falhas no log. O POM prevê duas reexecuções das falhas. Preserve o log e o XML Surefire em `evidencias/`. Remova `-o` se precisar baixar dependências.

[Log JUnit e JaCoCo](evidencias/execucao-20261207-refatoracao/junit-jacoco.log) · [XML Surefire](evidencias/execucao-20261207-refatoracao/TEST-org.openapitools.codegen.ignore.rules.IgnoreLineParserTest.xml)

### 4.2 Teste estrutural

O JaCoCo 0.8.12 foi executado junto da suíte da seção 4.1. O POM instrumenta o teste e gera o relatório na fase `test`. Na cópia temporária, abra `modules/openapi-generator/target/site/jacoco/org.openapitools.codegen.ignore.rules/IgnoreLineParser.html` e confira a coluna de desvios da classe. A captura foi feita no Firefox a partir desse HTML. [Relatórios originais](evidencias/execucao-20261207-refatoracao/relatorios-originais.zip)

### 4.3 Teste baseado em defeitos

Na mesma cópia temporária e com o JDK 21, execute o PIT 1.15.8 para a classe e a suíte do U1. O POM usa o plugin JUnit 5 do PIT e exclui a tag `bug-conhecido`. O relatório é gerado em `modules/openapi-generator/target/pit-reports/`.

```bash
./mvnw -o -B -Dstyle.color=never -Ddevelocity.enabled=false \
  -pl modules/openapi-generator -Djacoco.skip=true \
  -DtargetClasses=org.openapitools.codegen.ignore.rules.IgnoreLineParser \
  -DtargetTests=org.openapitools.codegen.ignore.rules.IgnoreLineParserTest \
  test-compile org.pitest:pitest-maven:mutationCoverage > "$rodada/pit.log" 2>&1
```

[Log PIT](evidencias/execucao-20261207-refatoracao/pit.log) · [Relatórios originais](evidencias/execucao-20261207-refatoracao/relatorios-originais.zip)

## 5. Resultados e análise

### 5.1 Teste funcional

O Surefire registrou **40 casos executados, 33 aprovados, 7 reprovados, zero erros e zero ignorados**. Passaram T01–T17, T19–T28, T33–T35, T37, T39 e T40. Os sete casos abaixo mantiveram as falhas nas duas reexecuções. O log traz o resumo da suíte e o XML lista os 40 resultados individuais. O atributo `tests` do cabeçalho XML corresponde à última reexecução de sete casos. [Log JUnit](evidencias/execucao-20261207-refatoracao/junit-jacoco.log) · [XML Surefire](evidencias/execucao-20261207-refatoracao/TEST-org.openapitools.codegen.ignore.rules.IgnoreLineParserTest.xml)

| Caso | Requisito | Resultado observado |
|---|---|---|
| T18 | RF11 | `***` retornou sem lançar `ParserException`. |
| T29 | RF06, RF15 | Para `a\!b`, o escape veio antes de `TEXT("ab")`. |
| T30 | RF07, RF15 | Para `foo\␠`, o espaço escapado veio antes de `TEXT("foo")`. |
| T31 | RF07, RF15 | Para `a\␠b`, o espaço escapado veio antes de `TEXT("ab")`. |
| T32 | RF11 | `a***` retornou sem lançar `ParserException`. |
| T36 | RF06, RF15 | Para `a\!`, o escape veio antes de `TEXT("a")`. |
| T38 | RF11 | `a/***` retornou sem lançar `ParserException`. |

T18, T32 e T38 reproduzem o defeito de três asteriscos no fim da linha. T29–T31 e T36 reproduzem a reordenação de escapes. Os sete casos têm a tag `bug-conhecido`. [Issue 1](https://github.com/carloshl-poli/openapi-generator/issues/1) · [Issue 2](https://github.com/carloshl-poli/openapi-generator/issues/2)

Os 16 requisitos funcionais têm ao menos um caso associado. A suíte exercitou **34 de 34 variantes de fronteira (100%)**. A contagem inclui as variantes exercitadas por casos reprovados. As divergências afetam RF06, RF07, RF11 e RF15.

### 5.2 Teste estrutural

O JaCoCo registrou **38 de 41 desvios cobertos (92% no HTML)** na classe `IgnoreLineParser`. A meta de 80% foi atingida. O método `parse(String)` cobriu seus quatro desvios. Na classe, as saídas sem cobertura foram D06–F, D15–F e D18–V.

![JaCoCo registra 92% de cobertura de desvios em IgnoreLineParser](evidencias/execucao-20261207-refatoracao/JaCoCo.png)

### 5.3 Teste baseado em defeitos

O PIT registrou **92% de escore de mutação (47/51)** para `IgnoreLineParser`. A meta de 80% foi atingida. O numerador inclui 38 mutantes mortos por testes e nove timeouts. A proporção de mutantes mortos por testes foi 74,5% (38/51).

| Operador | Gerados | Mortos por teste | Timeout | Sobreviveu | Sem cobertura |
|---|---:|---:|---:|---:|---:|
| `NegateConditionalsMutator` | 16 | 16 | 0 | 0 | 0 |
| `ConditionalsBoundaryMutator` | 7 | 5 | 0 | 2 | 0 |
| `MathMutator` | 14 | 11 | 2 | 0 | 1 |
| `PrimitiveReturnsMutator` | 9 | 1 | 7 | 0 | 1 |
| `EmptyObjectReturnValsMutator` | 1 | 1 | 0 | 0 | 0 |
| `VoidMethodCallMutator` | 4 | 4 | 0 | 0 | 0 |
| **Total** | **51** | **38** | **9** | **2** | **2** |

- **Sobrevivente não equivalente em `consumePrefix`, linha 88.** A troca de `>` por `>=` faz uma barra invertida isolada levar a uma tentativa de leitura fora da linha. Esse limite está fora dos escapes especificados nos testes funcionais.
- **Sobrevivente não equivalente em `consumeWildcard`, linha 122.** A troca de `<` por `<=` permite consultar o terceiro asterisco na última posição. T18, T32 e T38 recebem `ParserException` no mutante e retornam uma lista na versão analisada. Esses casos ficam fora do PIT enquanto falharem na versão original.
- **Sem cobertura em `consumeEscape`, linha 146.** Dois mutantes alteram o próximo índice para uma barra invertida sem escape reconhecido. A suíte não exercita D15–F.
- **Timeouts.** Sete mutações substituem o próximo índice por zero e duas trocam adição por subtração.

[Captura PIT após a refatoração](evidencias/execucao-20261207-refatoracao/PIT.png) · [Captura anterior](PIT.png) · [Log PIT](evidencias/execucao-20261207-refatoracao/pit.log) · [Relatórios originais](evidencias/execucao-20261207-refatoracao/relatorios-originais.zip)
