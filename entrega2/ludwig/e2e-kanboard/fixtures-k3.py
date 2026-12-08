#!/usr/bin/env python3
"""Preparação do caso K3 (limite de tarefas por coluna) do Plano de Teste E2E do Kanboard.

1. Sobe uma instância limpa do Kanboard v1.2.58 em Docker (container descartável, SQLite interno, sem volume).
2. Cria, pela API JSON-RPC, os dados do teste, nesta ordem:
   createProject ("k3", colunas padrão e uma única swimlane), getColumns,
   updateColumn (coluna "Work in progress", task_limit = 3) e createTask para cada tarefa:
       Work in progress (limite 3):  K3 wip 1, K3 wip 2                              -> n = L - 1
       Backlog (sem limite, 0):      K3 backlog 1, K3 backlog 2, K3 backlog 3, K3 backlog 4
3. Grava kanboard.properties, lido pelo teste Selenium.

Uso: python3 fixtures-k3.py        (limpeza: docker stop cos482-kanboard)
"""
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
TASK_LIMIT = 3
HERE = os.path.dirname(os.path.abspath(__file__))


def sh(*args, check=True):
    return subprocess.run(args, check=check, capture_output=True, text=True)


def start_container():
    sh("docker", "rm", "-f", CONTAINER, check=False)
    sh("docker", "run", "-d", "--rm", "--name", CONTAINER, "-p", f"{PORT}:80", IMAGE)
    for _ in range(60):
        try:
            if rpc("getVersion"):
                return
        except (urllib.error.URLError, ConnectionError, json.JSONDecodeError):
            pass
        time.sleep(1)
    sys.exit("Kanboard não respondeu em 60 s")


def rpc(method, **params):
    body = json.dumps({"jsonrpc": "2.0", "method": method, "id": 1, "params": params}).encode()
    request = urllib.request.Request(f"{BASE_URL}/jsonrpc.php", data=body, method="POST")
    request.add_header("Content-Type", "application/json")
    token = base64.b64encode(f"{USER}:{PASSWORD}".encode()).decode()
    request.add_header("Authorization", f"Basic {token}")
    with urllib.request.urlopen(request, timeout=10) as response:
        payload = json.loads(response.read())
    if "error" in payload:
        raise RuntimeError(f"{method}: {payload['error']}")
    return payload["result"]


def main():
    start_container()
    admin_id = rpc("getUserByName", username=USER)["id"]

    project_id = rpc("createProject", name="k3", owner_id=admin_id)
    if not project_id:
        sys.exit("falha ao criar o projeto k3")

    columns = {c["title"]: c for c in rpc("getColumns", project_id=project_id)}
    if set(columns) != {"Backlog", "Ready", "Work in progress", "Done"}:
        sys.exit(f"colunas inesperadas no projeto k3: {sorted(columns)}")
    wip, backlog = columns["Work in progress"], columns["Backlog"]
    if int(backlog["task_limit"]) != 0:
        sys.exit("a coluna Backlog deveria vir sem limite de tarefas")
    if not rpc("updateColumn", column_id=int(wip["id"]), title=wip["title"], task_limit=TASK_LIMIT):
        sys.exit("falha ao definir o limite da coluna Work in progress")

    swimlanes = rpc("getActiveSwimlanes", project_id=project_id)
    if len(swimlanes) != 1:
        sys.exit(f"o projeto k3 deveria ter uma única swimlane, tem {len(swimlanes)}")

    tasks = {}
    for title, column in [("K3 wip 1", wip), ("K3 wip 2", wip)] + \
            [(f"K3 backlog {i}", backlog) for i in range(1, 5)]:
        task_id = rpc("createTask", project_id=project_id, title=title, column_id=int(column["id"]),
                      owner_id=admin_id)
        if not task_id:
            sys.exit(f"falha ao criar a tarefa {title}")
        tasks[title] = task_id

    properties = {
        "kanboard.url": BASE_URL,
        "kanboard.user": USER,
        "kanboard.password": PASSWORD,
        "k3.project.id": project_id,
        "k3.project.name": "k3",
        "k3.column.wip.id": wip["id"],
        "k3.column.wip.limit": TASK_LIMIT,
        "k3.column.backlog.id": backlog["id"],
    }
    with open(os.path.join(HERE, "kanboard.properties"), "w", encoding="utf-8") as f:
        for key, value in properties.items():
            f.write(f"{key}={value}\n")
    print(f"Kanboard {rpc('getVersion')} pronto em {BASE_URL}; dados do K3 criados:")
    for key, value in properties.items():
        print(f"  {key}={value}")
    for title, task_id in tasks.items():
        print(f"  tarefa {task_id}: {title}")


if __name__ == "__main__":
    main()
