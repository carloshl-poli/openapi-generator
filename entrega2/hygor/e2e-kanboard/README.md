# Teste de Sistema E2E — Kanboard v1.2.58 (Caso K5 / Objetivo O5)

**Integrante:** Hygor Knust  
**Disciplina:** COS482 — Qualidade de Software (Entrega 2, item 4)  
**Funcionalidade sob teste:** Ações Automáticas (`\Kanboard\Action\TaskCloseColumn` no evento `task.move.column`) — fechar automaticamente uma tarefa ao movê-la para a coluna `Done` (seção 5.5 do Plano E2E; os nomes de arquivos `fixtures-k4.py`, `execucao-e2e-k4.log` e os métodos Java `k4*` preservam o identificador original do código e correspondem ao slot `K5 / O5` no plano do grupo).  
**Oráculo funcional:** [Documentação oficial de Automatic Actions — Kanboard v1](https://docs.kanboard.org/v1/user/automatic_actions/).

## Pré-requisitos

- Docker (imagem `kanboard/kanboard:v1.2.58`)
- Python 3 (apenas biblioteca padrão, sem dependências externas)
- JDK 17+ (testado com OpenJDK 17)
- Maven Wrapper do repositório (`../../../mvnw`) ou Maven 3.8+
- Google Chrome (padrão via Selenium Manager) ou Mozilla Firefox (`-Dbrowser=firefox`)

## Estrutura do Módulo

- `fixtures-k4.py`: sobe um container descartável limpo do Kanboard `v1.2.58` na porta `8090` (`cos482-kanboard`), valida as 4 colunas padrão (`Backlog`, `Ready`, `Work in progress`, `Done`), cria de forma idempotente 3 projetos independentes (`COS482-K4-Config`, `COS482-K4-Done`, `COS482-K4-Controle`) com tarefas determinísticas e grava `kanboard.properties`.
- `pom.xml`: módulo Maven com Selenium WebDriver `4.37.0` e JUnit Jupiter `5.10.2`.
- `src/test/java/br/ufrj/cos482/kanboard/pages/`: Page Objects (`LoginPage`, `AutomaticActionsPage`, `BoardPage`, `TaskDetailPage`, `SearchPage`) sem nenhuma asserção embutida e usando apenas esperas explícitas (`WebDriverWait` + `ExpectedConditions`).
- `src/test/java/br/ufrj/cos482/kanboard/KanboardTest.java`: suíte JUnit 5 com 3 casos de teste independentes (`k4ConfigureAutomaticActionViaUi`, `k4MovingTaskToDoneAutomaticallyClosesAndPersists`, `k4MovingControlTaskToWorkInProgressKeepsTaskOpen`).
- `evidencias/`: relatórios Surefire (`.xml` e `.txt`), log completo da execução (`execucao-e2e-k4.log`) e capturas de tela reais (`01-acao-automatica-configurada.png` a `04-tarefa-controle-aberta.png`).

## Como Executar

A partir do diretório `entrega2/hygor/e2e-kanboard/`:

```bash
# 1. Preparar instância limpa do Kanboard v1.2.58 e criar fixtures do caso K5 / O5
python3 fixtures-k4.py

# 2. Executar a suíte E2E (Chrome headless por padrão; use -Dbrowser=firefox para Firefox)
../../../mvnw -f pom.xml -Dbrowser=chrome -Dscreenshots.dir=evidencias test

# 3. Encerrar e remover o container descartável após a execução
docker stop cos482-kanboard
```

Opções úteis:
- `-Dbrowser=firefox`: executa com Mozilla Firefox via Selenium Manager.
- `-Dheadless=false`: abre a janela do navegador durante a execução.
- `-Dtest=KanboardTest#k4MovingTaskToDoneAutomaticallyClosesAndPersists`: executa apenas um teste específico.

## Casos de Teste Implementados

| Caso | Método JUnit | Cenário e Oráculo |
|---|---|---|
| K5-CT1 | `k4ConfigureAutomaticActionViaUi` | Configura pela UI a regra `Close a task` para `Move a task to another column` (`Column = Done`) e valida persistência após reload. |
| K5-CT2 | `k4MovingTaskToDoneAutomaticallyClosesAndPersists` | Move `K4 tarefa mover para Done` (`Backlog` -> `Done`); valida desaparecimento do quadro aberto, status `closed` nos detalhes, persistência após reload e retorno na busca `status:closed`. |
| K5-CT3 | `k4MovingControlTaskToWorkInProgressKeepsTaskOpen` | Move `K4 tarefa controle WIP` (`Ready` -> `Work in progress`, diferente de `Done`); valida permanência como `open` no quadro e detalhes após reload e ausência em `status:closed`. |

## Evidências Coletadas

- `evidencias/TEST-br.ufrj.cos482.kanboard.KanboardTest.xml` — relatório XML do Maven Surefire
- `evidencias/br.ufrj.cos482.kanboard.KanboardTest.txt` — resumo textual do Maven Surefire
- `evidencias/execucao-e2e-k4.log` — saída completa do `fixtures-k4.py`, Maven e versões de ambiente
- `evidencias/01-acao-automatica-configurada.png` — tabela de Ações Automáticas exibindo a regra `TaskCloseColumn` persistida
- `evidencias/02-board-antes-mover.png` — quadro Kanban antes da movimentação com a tarefa aberta em `Backlog`
- `evidencias/03-tarefa-fechada-apos-done.png` — detalhes da tarefa após mover para `Done` com status `closed` e ação `Open this task`
- `evidencias/04-tarefa-controle-aberta.png` — quadro Kanban com a tarefa de controle permanecendo aberta em `Work in progress`
