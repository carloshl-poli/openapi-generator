# ISO/IEC 25010: Manutenibilidade do `MergedSpecBuilder` (Kauã)

Rascunho da seção do Kauã para o documento do grupo. Ele avalia a característica
**Manutenibilidade** da classe `org.openapitools.codegen.config.MergedSpecBuilder` nas cinco
subcaracterísticas da ISO/IEC 25010. Para cada uma, indica como a classe **deveria ser** e
como verificar isso de forma objetiva.

**Escala de 1 a 5:**

- 1 = muito abaixo do esperado
- 2 = abaixo
- 3 = aceitável
- 4 = bom
- 5 = atende plenamente

A nota "antes" vale para o código da Entrega 1. A nota "depois" vale para o código após as
correções do SonarQube desta entrega.

**Dados usados:**

- SonarQube, perfil Sonar way comprehensive: 606 linhas de código, complexidade ciclomática 146,
  complexidade cognitiva 128, 20 → 0 issues;
- JaCoCo: 97,8% de cobertura de desvios;
- PIT: 98,1% de escore de mutação;
- leitura do código: 933 linhas físicas, 32 imports e 4 construtores públicos.

## Resumo

| Subcaracterística | Antes | Depois | Meta |
|---|---|---|---|
| Modularidade | 2 | 3 | 4 |
| Reusabilidade | 2 | 2 | 4 |
| Analisabilidade | 3 | 4 | 5 |
| Modificabilidade | 2 | 4 | 4 |
| Testabilidade | 3 | 4 | 5 |

## 1. Modularidade

> Grau em que o sistema é composto de componentes discretos, de modo que a mudança em um
> componente tenha impacto mínimo nos outros.

**Nota: 2 antes, 3 depois.**

**Justificativa:** a classe acumula quatro responsabilidades:

1. listar e ler arquivos;
2. validar e resolver a versão OpenAPI;
3. fundir o modelo (paths, components, segurança, servidores, metadados);
4. escrever a saída nos modos REF e DEEP.

Antes, três métodos passavam do limite de complexidade cognitiva 15: `mergeSpecs` (34),
`mergePathItem` (29) e `resolveOperationIdConflicts` (22). Depois da refatoração, nenhum método
passa de 15 (regra S3776 com 0 ocorrências). Mesmo assim, as quatro responsabilidades continuam
na mesma classe de 933 linhas.

**Como deveria ser:** um componente por responsabilidade, com interfaces pequenas:

- `SpecLoader`: lê e faz o parse dos arquivos;
- `OpenApiVersionResolver`: valida e escolhe a versão;
- `DeepSpecMerger`: funde modelos `OpenAPI` em memória, sem E/S;
- `RefIndexWriter` e `DeepSpecWriter`: escrevem a saída.

O `MergedSpecBuilder` ficaria só como fachada.

**Critérios verificáveis:**

- complexidade cognitiva ≤ 15 em todos os métodos (Sonar S3776 = 0). **Atendido.**
- nenhuma classe do recurso com mais de 300 linhas de código. **Não atendido** (606).
- a classe de fusão em memória não importa `java.nio.file`, `java.io` nem o parser. **Não atendido.**

## 2. Reusabilidade

> Grau em que um componente pode ser usado em mais de um sistema ou na construção de outros
> componentes.

**Nota: 2 antes, 2 depois.**

**Justificativa:** a parte mais reaproveitável é a fusão de vários `OpenAPI` em um. Ela está em
`mergeSpecs`, que tem visibilidade de pacote: hoje só os testes a chamam. A única API pública é
`buildMergedSpec()`, que exige arquivos em disco, escreve um arquivo e devolve o caminho dele.
Quem já tem os modelos em memória (outro plugin, um serviço web como o
`openapi-generator-online`) teria de gravar arquivos temporários para reutilizar a fusão. A
correção do SonarQube melhorou a análise e a modificação, mas não mudou isso.

**Como deveria ser:** uma API pública `OpenAPI merge(List<OpenAPI> specs, MergeOptions options)`,
sem efeitos colaterais, documentada e coberta por testes. A CLI, o plugin Maven e o modo REF
seriam apenas clientes dela.

**Critérios verificáveis:**

- existe método público que funde modelos em memória sem tocar o sistema de arquivos. **Não atendido.**
- os 3 chamadores atuais (`Generate`, `CodeGenMojo` e `ValidateMojo`) usam a mesma API, sem duplicar
  a lógica de opções. **Parcial:** cada um repete a conversão de `mergeMode`/`mergeConflictStrategy`.

## 3. Analisabilidade

> Facilidade de avaliar o impacto de uma mudança, diagnosticar deficiências ou causas de falhas e
> identificar partes a modificar.

**Nota: 3 antes, 4 depois.**

**Justificativa:**

**Pontos fortes:**

- Javadoc nos métodos centrais;
- mensagens de conflito que dizem o quê e onde (`'find' (PUT /b)`, `GET /users`);
- após as correções, uma exceção própria (`SpecMergeException`) no lugar de `RuntimeException`
  genérico (S112, 9 ocorrências → 0);
- após as correções, constantes nomeadas no lugar de literais repetidos (S1192, 3 → 0);
- após as correções, nenhum `catch` vazio sem explicação (S108, 2 → 0).

**Pontos fracos que continuam:**

- quando um arquivo não pode ser lido, o log diz só "Failed to read file … It would be ignored",
  sem a causa (a exceção não é registrada);
- o defeito D01 (modo REF perde uma operação sem aviso, ver IT-MSB-04) é o pior caso para
  diagnóstico: nada no log indica a perda.

**Como deveria ser:** toda decisão que descarta informação (arquivo ignorado, operação ou
componente descartado, renomeação) gera log em nível WARN ou ERROR com o arquivo de origem e a
causa. Nenhuma perda de dados é silenciosa.

**Critérios verificáveis:**

- issues de manutenibilidade no SonarQube = 0. **Atendido.**
- todo `LOGGER.error`/`LOGGER.warn` dentro de `catch` recebe a exceção como último argumento.
  **Não atendido** (o `catch (Exception e)` de `parseSpecFiles` descarta a exceção).
- todo cenário de perda de operação tem teste que verifica um WARN ou uma exceção. **Não atendido**
  (D01).

## 4. Modificabilidade

> Grau em que o sistema pode ser modificado sem introduzir defeitos ou degradar a qualidade.

**Nota: 2 antes, 4 depois.**

**Justificativa:** antes, mudar o tratamento de conflitos de método exigia mexer num método de
complexidade 29, com laços e condicionais aninhados. Agora cada regra (operações, parâmetros,
servidores e extensões de rota) fica num método curto e nomeado. Duplicações viraram constantes ou
laços, como a limpeza dos arquivos `.json`/`.yaml`. A refatoração foi feita sem mudar o
comportamento, confirmado pelas suítes: 54/54 na suíte original e 76/76 nas do grupo. O que ainda
pesa: incluir um novo tipo de `components` exige lembrar de editar a lista em `mergeComponents`.
Antes da Entrega 2, 7 dos 10 tipos podiam ser removidos sem que nenhum teste falhasse (mutantes
sobreviventes).

**Como deveria ser:** mudanças locais. Uma regra de fusão nova ou alterada mexe em um método e em
um teste, e qualquer mudança de comportamento é pega pela suíte.

**Critérios verificáveis:**

- escore de mutação ≥ 80% (PIT). **Atendido** (98,1%; os 3 sobreviventes são equivalentes).
- duplicação de código ≤ 3%. **Atendido** (0,0%).
- complexidade ciclomática média por método ≤ 5. **Atendido** (146 / 55 ≈ 2,7 segundo o JaCoCo, que
  conta construtores e lambdas).

## 5. Testabilidade

> Eficácia e eficiência com que critérios de teste podem ser estabelecidos e testes executados
> para verificar se esses critérios foram atendidos.

**Nota: 3 antes, 4 depois.**

**Justificativa:** a fusão em memória (`mergeSpecs`) é fácil de testar. Já a leitura e a escrita
dependem de classes criadas dentro do método (`new OpenAPIParser()`, `new OpenAPIResolver(...)`,
`Files.*` estático), que não dá para substituir por dublês. Por isso, os testes de E/S e de erro
precisam de arquivos reais em `@TempDir`, e duas situações não puderam ser exercitadas:

- a exceção do parser;
- a falha do `ObjectMapper`.

Esses dois `catch` estão entre as 7 linhas (de 375) que ficaram sem cobertura. Dos 4 desvios não
cobertos (de 182), 3 são guardas defensivas que nenhuma entrada válida alcança. O quarto é o ramo
"REF sem servidores", inalcançável a partir de arquivos porque o parser sempre insere o servidor `/`.

Mesmo assim, a classe atingiu:

- 97,8% de cobertura de desvios;
- 98,1% de escore de mutação;
- 13 testes com Mockito: dependências de modelo (`OpenAPI`, `PathItem`, `Operation`, `Server`)
  simuladas e verificação de interações;
- 13 testes de integração.

**Como deveria ser:** dependências externas (parser, sistema de arquivos e serialização)
injetadas pelo construtor ou por fábrica. Assim todo caminho de erro pode ser testado com mocks,
sem disco, e sem código inalcançável.

**Critérios verificáveis:**

- cobertura de desvios ≥ 80% (JaCoCo). **Atendido** (97,8%).
- escore de mutação ≥ 80% (PIT). **Atendido** (98,1%).
- 100% dos `catch` exercitados por algum teste. **Não atendido:** 2 sem cobertura, por falta de
  ponto de injeção.
- suíte de unidade sem E/S em disco. **Não atendido:** os casos de modo REF e de erro de E/S
  precisam de `@TempDir`.
