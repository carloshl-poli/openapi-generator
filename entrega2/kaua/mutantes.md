# Teste de mutação: `MergedSpecBuilder` (Kauã)

- **Ferramenta:** PIT 1.15.8 com `pitest-junit5-plugin` 1.2.1, mutadores padrão (`DEFAULTS`)
- **Classe-alvo:** `org.openapitools.codegen.config.MergedSpecBuilder`
- **Suítes:** `MergedSpecBuilderJUnitTest`, `MergedSpecBuilderMockitoTest`, `MergedSpecBuilderIntegrationTest`. Os testes com a tag `bug-conhecido` ficam de fora (ver IT-MSB-04 no [README](README.md)).
- **Relatório:** [relatorios/pit/index.html](relatorios/pit/index.html) (XML em [relatorios/pit/mutations.xml](relatorios/pit/mutations.xml))

Comando, executado na raiz do repositório:

```powershell
.\mvnw.cmd -pl modules/openapi-generator test-compile org.pitest:pitest-maven:mutationCoverage "-Djacoco.skip=true" "-DtargetClasses=org.openapitools.codegen.config.MergedSpecBuilder" "-DtargetTests=org.openapitools.codegen.config.MergedSpecBuilderJUnitTest*,org.openapitools.codegen.config.MergedSpecBuilderMockitoTest*,org.openapitools.codegen.config.MergedSpecBuilderIntegrationTest*"
```

O `*` no fim de cada suíte é obrigatório: sem ele o PIT não encontra as classes `@Nested`.

## Evolução do escore

| Momento | Suítes | Mutantes | Mortos | Escore |
|---|---|---|---|---|
| Linha de base (código original, Entrega 1) | JUnit CT-MSB-01..28 | 149 | 113 | **76%** |
| Após Mockito, integração e CT-MSB-29..41 (código refatorado) | 3 suítes | 160 | 137 | 86% |
| Após CT-MSB-42..50 (mutantes sobreviventes) | 3 suítes | 160 | 156 | 98% |
| **Final**, após CT-MSB-51 | 3 suítes | 160 | **157** | **98,1%** |

O total passou de 149 para 160 porque a refatoração pedida pelo SonarQube criou métodos menores
(`mergeSpecInto`, `mergePaths`, `mergeRootTags`, `ensureUniqueOperationId`...). Cada lambda e cada
retorno novo gera mutantes próprios.

Um dos 157 detectados é um `TIMED_OUT` (linha 717, `nextFreeOperationId`). Ao negar a condição do
`while`, o laço nunca termina, e o PIT conta esse caso como mutante detectado.

## Mutantes mortos pelos casos novos

Na rodada de 86%, sobraram 22 sobreviventes e 1 mutante sem cobertura. Cada um apontava uma
lacuna real nos testes:

| Linha / método | Mutação | O que faltava testar | Caso que matou |
|---|---|---|---|
| 869–879 `mergeComponents` (7 mutantes) | chamada a `mergeComponentMap` removida | Só schemas, parâmetros e securitySchemes eram testados. Responses, requestBodies, headers, examples, links, callbacks e pathItems podiam sumir sem que nenhum teste falhasse | CT-MSB-42 |
| 499/500 `mergeSpecInto` | condição negada / `setExternalDocs` removido | `externalDocs` da raiz nunca era verificado | CT-MSB-43 |
| 503/504 `mergeSpecInto` | condição negada / chamada removida | `webhooks` (OpenAPI 3.1) nunca era verificado | CT-MSB-44 |
| 542 `mergeRootTags` | lambda retorna sempre `true` | Faltava uma tag de nome novo: com o mutante, nenhuma tag nova entraria | CT-MSB-45 |
| 809 `mergePathParameters` | `existing.getParameters() != null` negado | O parâmetro existente era sempre repetido na entrada, então perdê-lo não mudava o resultado | CT-MSB-50 |
| 858 `parameterIdentity` | retorno `""` no ramo `$ref` | Nunca havia dois `$ref` diferentes na mesma rota | CT-MSB-50 |
| 199 `buildMergedSpecFromList` | `deleteMergedFileFromPreviousRun` removido | A limpeza só era testada no modo diretório | CT-MSB-47 |
| 909 filtro de `getAllSpecFilesInDirectory` | lambda `!isDirectory` retorna `true` | Faltava uma pasta com nome `*.yaml` | CT-MSB-48 |
| 228 `buildMergedSpec` e 291 `parseSpecFiles` | condição de resolver `$ref` externo negada | Nenhum teste DEEP tinha `$ref` para outro arquivo | CT-MSB-49 |
| 610 `resolveOutputVersion` | `> 0` trocado por `>= 0` | Empate entre versões diferentes como texto (`3.0.0` × `3.0.99999999999`) | CT-MSB-51 |

## Mutantes equivalentes (3)

Um mutante é equivalente quando nenhuma entrada distingue o comportamento dele do original. Por
isso, nenhum teste consegue matá-lo.

### 1. Linha 274, `parseSpecFiles`: chamada `options.setResolve(false)` removida

O construtor de `ParseOptions` (swagger-parser-core 2.1.46) não inicializa o campo `resolve`, que
fica com o valor padrão do Java, `false`. Verificado com `javap -c`: o construtor atribui
`resolveCombinators`, `validateInternalRefs` etc., mas não `resolve`. Remover a chamada deixa o
objeto no mesmo estado, então o mutante é **equivalente**. A chamada fica no código porque
documenta a intenção, e o comentário acima dela explica por que não se pode resolver ali.

### 2. Linha 646, `compareVersions`: `i < length` trocado por `i <= length`

O mutante faz uma volta a mais, com `i == length`. Nessa volta, `parseVersionSegment` devolve `0`
para as duas versões, porque o índice está fora do array. Como `0 == 0`, o laço termina e
retorna `0`, como o original. O resultado é o mesmo para qualquer entrada, então o mutante é
**equivalente**.

### 3. Linha 657, `parseVersionSegment`: `index >= parts.length` trocado por `index > parts.length`

O mutante só se comporta diferente quando `index == parts.length`. Esse índice nunca chega ao
método:

- `resolveOutputVersion` rejeita antes qualquer versão que não tenha exatamente três partes
  (regex de `isWellFormedVersion`);
- `majorMinor` pede só os índices 0 e 1;
- `compareVersions` recebe duas versões de três partes, então `i` vai no máximo até 2.

A guarda `index >= parts.length` é código defensivo. É o mesmo desvio que o JaCoCo mostra como não
coberto. Como o caso nunca ocorre, o mutante é **equivalente**.

## Escore descontando os equivalentes

Sem os 3 equivalentes, o escore é 157 / 157 = **100%** dos mutantes não equivalentes.
