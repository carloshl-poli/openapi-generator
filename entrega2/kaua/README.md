# Entrega 2: Kauã (`MergedSpecBuilder`)

Classe sob teste: `modules/openapi-generator/src/main/java/org/openapitools/codegen/config/MergedSpecBuilder.java`.
Ela consolida várias especificações OpenAPI em uma só, nos modos REF (índice com `$ref`) e
DEEP (documento único).

## Antes e depois

| Métrica | Entrega 1 | Entrega 2 | Meta |
|---|---|---|---|
| Cobertura de desvios (JaCoCo, todas as arestas) | 79,1% (144/182) | **97,8% (178/182)** | ≥ 80% |
| Cobertura de linhas (JaCoCo) | — | 98,1% (368/375) | — |
| Escore de mutação (PIT) | 76% (113/149) | **98,1% (157/160)** | ≥ 80% |
| Issues SonarQube (Sonar way comprehensive) | 20 | **0** | — |
| Casos de teste do grupo | 28 | 77 (51 JUnit + 13 Mockito + 13 integração) | — |

## O que foi feito, por item da Entrega 2

| Item | Onde |
|---|---|
| 1. Mockito | [`MergedSpecBuilderMockitoTest`](../../modules/openapi-generator/src/test/java/org/openapitools/codegen/config/MergedSpecBuilderMockitoTest.java), casos MCK-01..13 |
| 2. Testes de integração | [`MergedSpecBuilderIntegrationTest`](../../modules/openapi-generator/src/test/java/org/openapitools/codegen/config/MergedSpecBuilderIntegrationTest.java), IT-MSB-01..13, com arquivos em [`src/test/resources/entrega2/kaua`](../../modules/openapi-generator/src/test/resources/entrega2/kaua) |
| 3. ISO/IEC 25010 | [iso25010.md](iso25010.md): Compatibilidade e Flexibilidade (seções 4.3 e 4.8 do documento do grupo) |
| 4. Selenium (E2E) | Caso K4 do Kanboard, validação do formulário de nova tarefa (seção 5.4 do plano E2E): [e2e-kanboard/](e2e-kanboard/) |
| 5. Funcional + estrutural + mutação | Funcional: [planilha](planilha-oraculos-matriz-MergedSpecBuilder-entrega2.xlsx) (oráculos R01–R21, matrizes JUnit/Mockito/integração, partições e limites). Estrutural: [relatorios/jacoco](relatorios/jacoco/org.openapitools.codegen.config/MergedSpecBuilder.html). Mutação: [mutantes.md](mutantes.md) e [relatorios/pit](relatorios/pit/index.html) |
| 6. SonarQube antes/depois | [sonarqube.md](sonarqube.md) e [evidencias/](evidencias/) |

O item 4 (Selenium/E2E) foi feito no Kanboard v1.2.58, o sistema web secundário do grupo, porque o
openapi-generator não tem interface web própria. Veja a seção [Selenium (E2E): caso K4](#selenium-e2e-caso-k4).

### Casos novos na suíte JUnit

- **CT-MSB-29..41** (`AdditionalCases`): cobrem os desvios que a Entrega 1 deixava de fora:
  - campos nulos ou vazios;
  - servidores e extensões de rota;
  - segmento de versão maior que `int`;
  - servidores padrão.
- **CT-MSB-42..51** (`MutationDrivenCases`): um caso para cada grupo de mutantes sobreviventes.
  Veja a tabela em [mutantes.md](mutantes.md).
- **CT-MSB-08..11**: viraram um único `@ParameterizedTest` (pedido do SonarQube, regra S5976). Os IDs
  continuam no nome de cada execução.

## Defeito encontrado: D01

**IT-MSB-04.** No modo **REF**, quando a mesma rota aparece em dois arquivos (por exemplo
`GET /users` em `spec1-users.yaml` e `POST /users` em `spec2-orders.yaml`),
`generateRefMergedSpec` grava no índice só o `$ref` do último arquivo. O `GET /users` desaparece
do documento final sem nenhum aviso, e a estratégia `WARN`/`FAIL` não é aplicada. No modo DEEP o
mesmo cenário funciona: os métodos são unidos no mesmo `PathItem`.

O teste está marcado com `@Tag("bug-conhecido")` e fica fora da execução padrão
(`-DexcludedGroups=bug-conhecido`). Para vê-lo falhar:

```powershell
.\mvnw.cmd -pl modules/openapi-generator test "-Dtest=MergedSpecBuilderIntegrationTest#refWithSamePathInTwoFilesKeepsBothOperations" "-Dsurefire.failIfNoSpecifiedTests=false" "-Djacoco.skip=true"
```

## Selenium (E2E): caso K4

O teste abre o formulário de nova tarefa do Kanboard e tenta salvar 5 entradas inválidas: título vazio,
estimativa `1,5`, estimativa `abc`, referência com 192 caracteres e data de início depois da de vencimento.
Em cada uma, confere a mensagem embaixo do campo certo e que nenhuma tarefa foi criada. Depois salva uma entrada
válida com a referência de 191 caracteres (o limite) e confere os valores gravados. Os oráculos são a
documentação de tarefas do Kanboard e o `TaskValidator.php` da v1.2.58.

- [KanboardTest.java](e2e-kanboard/src/test/java/br/ufrj/cos482/kanboard/KanboardTest.java) (método `k4NewTaskFormValidation`)
- [fixtures-k4.py](e2e-kanboard/fixtures-k4.py) · [pom.xml](e2e-kanboard/pom.xml)

Resultado: **Aprovado** · [log](e2e-kanboard/evidencias/execucao-k4.log) ·
[relatório Surefire](e2e-kanboard/evidencias/TEST-br.ufrj.cos482.kanboard.KanboardTest.xml) ·
prints dos passos [2](e2e-kanboard/evidencias/k4-passo2-title.png), [3](e2e-kanboard/evidencias/k4-passo3-time_estimated.png),
[4](e2e-kanboard/evidencias/k4-passo4-time_estimated.png), [5](e2e-kanboard/evidencias/k4-passo5-reference.png),
[6](e2e-kanboard/evidencias/k4-passo6-date_started.png) e [7](e2e-kanboard/evidencias/k4-passo7-quadro.png)

Na pasta `e2e-kanboard/` (Docker, Python 3 e Java 17; Firefox ou `-Dbrowser=chrome`):

```powershell
python fixtures-k4.py
..\..\..\mvnw.cmd -f pom.xml "-Dtest=KanboardTest#k4NewTaskFormValidation" test
docker stop cos482-kanboard
```

Observação fora do teste: um título só com espaços é aceito, e a tarefa é criada com o título em branco.

## Como reproduzir

Na raiz do repositório (Java 17; o Maven Wrapper baixa o Maven):

```powershell
# testes das 3 suítes + relatório JaCoCo (modules/openapi-generator/target/site/jacoco)
.\mvnw.cmd -pl modules/openapi-generator test "-Dtest=MergedSpecBuilderJUnitTest,MergedSpecBuilderMockitoTest,MergedSpecBuilderIntegrationTest" "-DexcludedGroups=bug-conhecido" "-Dsurefire.failIfNoSpecifiedTests=false"

# suíte original do projeto (regressão após a refatoração)
.\mvnw.cmd -pl modules/openapi-generator test "-Dtest=MergedSpecBuilderTest" "-Dsurefire.failIfNoSpecifiedTests=false" "-Djacoco.skip=true"
```

O comando do PIT está em [mutantes.md](mutantes.md) e o do SonarQube em [sonarqube.md](sonarqube.md).

Resultados desta entrega (06/12/2026):

- 3 suítes do grupo: 76 execuções, 0 falhas;
- `MergedSpecBuilderTest` (suíte original): 54/54 PASS.

## Arquivos

```
entrega2/kaua/
├── README.md                          este arquivo
├── iso25010.md                       item 3: Compatibilidade e Flexibilidade
├── mutantes.md                        item 5: mutação e mutantes equivalentes
├── sonarqube.md                       item 6: 20 issues → 0, com as correções
├── planilha-oraculos-matriz-MergedSpecBuilder-entrega2.xlsx   item 5: teste funcional
├── evidencias/                        prints do SonarQube "depois"
├── e2e-kanboard/                      item 4: caso K4 do Kanboard (Selenium) e evidências
└── relatorios/
    ├── jacoco/                        relatório de cobertura da classe
    └── pit/                           relatório de mutação
```
