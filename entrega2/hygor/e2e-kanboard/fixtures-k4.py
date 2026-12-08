#!/usr/bin/env python3
"""Preparação do caso K4 / O4 (Ações Automáticas: fechar tarefa ao mover para 'Done') do Kanboard.

1. Sobe uma instância limpa do Kanboard v1.2.58 em Docker (container descartável, SQLite interno, sem volume),
   ou reutiliza a instância já ativa se executado com --reuse-container.
2. Cria, de forma idempotente pela API JSON-RPC, três projetos independentes para garantir isolamento total
   entre os testes JUnit (sem dependência de ordem de execução):
   - "COS482-K4-Config":     verifica a configuração e persistência da ação automática pela interface web.
   - "COS482-K4-Done":       contém a tarefa "K4 tarefa mover para Done" (Backlog) para validar fechamento
                             automático ao mover para "Done", busca status:closed e persistência pós-reload.
   - "COS482-K4-Controle":   contém a tarefa "K4 tarefa controle WIP" (Ready) para validar que mover para
                             "Work in progress" (coluna diferente de "Done") mantém a tarefa aberta.
3. Confirma as 4 colunas padrão ("Backlog", "Ready", "Work in progress", "Done") em cada projeto.
4. Grava kanboard.properties com URL, credenciais e IDs criados para consumo pela suíte Selenium.

Uso:
  python3 fixtures-k4.py
  python3 fixtures-k4.py --reuse-container
Limpeza:
  docker stop cos482-kanboard
"""
import argparse
import base64
import json
import os
import subprocess
import sys
import time
import urllib.error
import urllib.request

IMAGE = "kanboard/kanboard:v1.2.58"
CONTAINER = "cos482-kanboard"
PORT = int(os.environ.get("KANBOARD_PORT", "8090"))
BASE_URL = f"http://localhost:{PORT}"
USER, PASSWORD = "admin", "admin"
HERE = os.path.dirname(os.path.abspath(__file__))

EXPECTED_COLUMNS = ("Backlog", "Ready", "Work in progress", "Done")


def sh(*args, check=True):
    return subprocess.run(args, check=check, capture_output=True, text=True)


def wait_until_ready(timeout_seconds=60):
    for _ in range(timeout_seconds):
        try:
            if rpc("getVersion"):
                return
        except (urllib.error.URLError, ConnectionError, json.JSONDecodeError, OSError):
            pass
        time.sleep(1)
    sys.exit(f"Kanboard não respondeu em {BASE_URL} após {timeout_seconds} s")


def start_container():
    sh("docker", "rm", "-f", CONTAINER, check=False)
    sh("docker", "run", "-d", "--rm", "--name", CONTAINER, "-p", f"{PORT}:80", IMAGE)
    wait_until_ready()


def rpc(method, **params):
    body = json.dumps({"jsonrpc": "2.0", "method": method, "id": 1, "params": params}).encode("utf-8")
    request = urllib.request.Request(f"{BASE_URL}/jsonrpc.php", data=body, method="POST")
    request.add_header("Content-Type", "application/json")
    token = base64.b64encode(f"{USER}:{PASSWORD}".encode("utf-8")).decode("ascii")
    request.add_header("Authorization", f"Basic {token}")
    with urllib.request.urlopen(request, timeout=10) as response:
        payload = json.loads(response.read().decode("utf-8"))
    if "error" in payload:
        raise RuntimeError(f"JSON-RPC {method} falhou: {payload['error']}")
    return payload["result"]


def recreate_project(name, owner_id):
    """Remove projeto anterior de mesmo nome (idempotência) e cria um projeto limpo."""
    existing = rpc("getProjectByName", name=name)
    if existing and existing.get("id"):
        rpc("removeProject", project_id=int(existing["id"]))

    project_id = rpc("createProject", name=name, owner_id=owner_id)
    if not project_id:
        sys.exit(f"Falha ao criar projeto '{name}'")

    columns = rpc("getColumns", project_id=project_id)
    col_map = {col["title"]: int(col["id"]) for col in columns}
    missing = [col for col in EXPECTED_COLUMNS if col not in col_map]
    if missing:
        sys.exit(f"Projeto '{name}' sem colunas esperadas: {missing} (encontradas: {list(col_map.keys())})")
    return int(project_id), col_map


def main():
    parser = argparse.ArgumentParser(description="Prepara ambiente e fixtures do caso K4 (Kanboard v1.2.58).")
    parser.add_argument(
        "--reuse-container",
        action="store_true",
        help="Não recria o container Docker; apenas recria os projetos K4 na instância ativa.",
    )
    args = parser.parse_args()

    if args.reuse_container:
        wait_until_ready(timeout_seconds=15)
    else:
        start_container()

    admin = rpc("getUserByName", username=USER)
    if not admin or "id" not in admin:
        sys.exit(f"Usuário '{USER}' não encontrado")
    admin_id = int(admin["id"])

    config_project_id, config_cols = recreate_project("COS482-K4-Config", admin_id)
    done_project_id, done_cols = recreate_project("COS482-K4-Done", admin_id)
    control_project_id, control_cols = recreate_project("COS482-K4-Controle", admin_id)

    task_done_title = "K4 tarefa mover para Done"
    task_control_title = "K4 tarefa controle WIP"

    task_done_id = rpc(
        "createTask",
        project_id=done_project_id,
        title=task_done_title,
        column_id=done_cols["Backlog"],
        owner_id=admin_id,
    )
    task_control_id = rpc(
        "createTask",
        project_id=control_project_id,
        title=task_control_title,
        column_id=control_cols["Ready"],
        owner_id=admin_id,
    )
    if not all([task_done_id, task_control_id]):
        sys.exit("Falha ao criar tarefas determinísticas do caso K4")

    properties = {
        "kanboard.url": BASE_URL,
        "kanboard.user": USER,
        "kanboard.password": PASSWORD,
        "k4.config.project.id": config_project_id,
        "k4.config.project.name": "COS482-K4-Config",
        "k4.config.column.done.id": config_cols["Done"],
        "k4.done.project.id": done_project_id,
        "k4.done.project.name": "COS482-K4-Done",
        "k4.done.column.backlog.id": done_cols["Backlog"],
        "k4.done.column.done.id": done_cols["Done"],
        "k4.done.task.id": task_done_id,
        "k4.done.task.title": task_done_title,
        "k4.control.project.id": control_project_id,
        "k4.control.project.name": "COS482-K4-Controle",
        "k4.control.column.ready.id": control_cols["Ready"],
        "k4.control.column.wip.id": control_cols["Work in progress"],
        "k4.control.column.done.id": control_cols["Done"],
        "k4.control.task.id": task_control_id,
        "k4.control.task.title": task_control_title,
    }

    props_path = os.path.join(HERE, "kanboard.properties")
    with open(props_path, "w", encoding="utf-8") as handle:
        for key, value in properties.items():
            handle.write(f"{key}={value}\n")

    version = rpc("getVersion")
    print(f"Kanboard {version} pronto em {BASE_URL}; dados do K4 criados:")
    for key, value in properties.items():
        print(f"  {key}={value}")


if __name__ == "__main__":
    main()
