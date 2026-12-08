# CT-K1 · Encerramento de tarefa e subtarefas no Kanboard

O executor baixa a imagem oficial do Kanboard **v1.2.58** pelo digest fixado, prepara um SQLite descartável, roda o Selenium e encerra o contêiner. A configuração, os dados iniciais e o código do teste estão nesta pasta.

## Requisitos

- Docker Engine local ou Docker Desktop com contêineres Linux, em execução e acessível pela linha de comando.
- Python 3.8+, JDK 17+, Maven 3.8+ e Firefox. Selenium WebDriver 4.37.0, JUnit Jupiter 5.14.4 e Surefire 3.5.3 estão declarados no `pom.xml`.
- Acesso à internet na primeira execução para baixar a imagem, as dependências do Maven e o geckodriver da plataforma. O Selenium Manager pode usar um geckodriver compatível já instalado no `PATH`. [Selenium Manager](https://www.selenium.dev/documentation/selenium_manager/)

## Executar

Abra um terminal nesta pasta e rode o comando abaixo. Se o Python 3 estiver disponível como `python3` ou `py -3`, use esse nome no lugar de `python`.

```text
python run-k1.py
```

O Docker escolhe uma porta disponível em `127.0.0.1`. Para definir a porta, use `python run-k1.py --port 18501`. Cada execução cria um contêiner e um banco novos. O executor usa a conta fictícia `admin/admin` na instância local e remove os recursos Docker daquela rodada ao terminar. Se o processo for encerrado à força, confira o nome do contêiner em `ambiente.log` antes de usar `docker rm -f -v <nome>`.

## Caso de teste

**RF-K1.** O fechamento de uma tarefa deve mudar suas subtarefas incompletas para **Done**. O teste usa particionamento pelo estado inicial da subtarefa e cobre **Todo** e **In progress**. [Fechamento de tarefas](https://docs.kanboard.org/v1/user/tasks/#closing-tasks) · [Estados das subtarefas](https://docs.kanboard.org/v1/user/subtasks/#changing-subtask-status)

| Etapa | Ação e resultado esperado |
| --- | --- |
| Preparação | `fixtures.py` usa a API JSON-RPC para criar o projeto `k1`, a tarefa aberta **K1 parent** e as subtarefas **K1 todo** em **Todo** e **K1 started** em **In progress**. |
| Estado inicial | O Selenium autentica pelo Firefox headless e confirma os títulos e os estados iniciais na interface. |
| Fechamento | O Selenium clica em **Close this task**, confirma em **Yes** e aguarda a ação **Open this task**. |
| Verificação | Após recarregar os detalhes, o Selenium confirma o pai com `Status: closed` e as duas subtarefas com o indicador `Subtask completed`. |

O Maven seleciona o método `KanboardTest#k1CloseCompletesSubtasks`. O resultado esperado é `Tests run: 1, Failures: 0, Errors: 0, Skipped: 0` e saída `0` do executor. [Teste Selenium](src/test/java/KanboardTest.java)

## Evidências

Cada execução grava uma subpasta em `evidencias/` e informa seu caminho no terminal. [Rodadas entregues](evidencias/) · [Validação do pacote](validacao/)

| Arquivo | Registro |
| --- | --- |
| `ambiente.log` | Ambiente, imagem, URL local e comando Maven utilizado. |
| `fixture-k1.json` e `kanboard.properties` | Dados iniciais e parâmetros lidos pelo teste. |
| `maven.log` e `junit/TEST-KanboardTest.xml` | Resultado do JUnit e estados observados. |
| `k1-inicial.png`, `k1-confirmacao.png`, `k1-final.png` e `k1-final.html` | Interface antes da ação, confirmação e estado final. |
| `servidor.log` e `limpeza.log` | Saída do contêiner e registro do descarte. |
| `erro.log` | Mensagem do executor quando uma falha impede a preparação ou a execução. |

## Validação do pacote

Em 7 de dezembro de 2026, no Linux, uma cópia isolada desta pasta executou o CT-K1 sobre a imagem oficial do Kanboard. O Maven e o Selenium Manager usaram caches inicialmente vazios. O JUnit registrou **1 teste, 0 falhas, 0 erros, 0 ignorados** em **5,539 s**. Após a recarga, o pai estava fechado e as duas subtarefas estavam concluídas. A validação confirmou a remoção do contêiner. [Ambiente](validacao/ambiente.log) · [XML do JUnit](validacao/junit/TEST-KanboardTest.xml) · [Captura final](validacao/k1-final.png) · [Limpeza](validacao/limpeza.log)
