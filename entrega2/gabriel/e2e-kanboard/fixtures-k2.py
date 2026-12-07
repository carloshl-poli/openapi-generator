#!/usr/bin/env python3
"""Preparação do caso K2 (busca avançada de tarefas) do Plano de Teste E2E do Kanboard.

1. Sobe uma instância limpa do Kanboard v1.2.58 em Docker (container descartável, SQLite interno, sem volume).
2. Cria, pela API JSON-RPC, os dados do teste:
   - projeto "k2" com as tarefas
       K2 open mine     aberta,  responsável admin
       K2 open nobody   aberta,  sem responsável
       K2 closed mine   fechada, responsável admin
   - projeto "k2 outro" com a tarefa
       K2 other project aberta,  responsável admin  (não pode aparecer nas buscas restritas a project:k2)
3. Grava kanboard.properties, lido pelo teste Selenium.

Uso: python3 fixtures-k2.py        (limpeza: docker stop cos482-kanboard)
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

    project_id = rpc("createProject", name="k2", owner_id=admin_id)
    other_id = rpc("createProject", name="k2 outro", owner_id=admin_id)

    open_mine = rpc("createTask", project_id=project_id, title="K2 open mine", owner_id=admin_id)
    open_nobody = rpc("createTask", project_id=project_id, title="K2 open nobody")
    closed_mine = rpc("createTask", project_id=project_id, title="K2 closed mine", owner_id=admin_id)
    other = rpc("createTask", project_id=other_id, title="K2 other project", owner_id=admin_id)
    if not all([project_id, other_id, open_mine, open_nobody, closed_mine, other]):
        sys.exit("falha ao criar os dados do teste")
    if not rpc("closeTask", task_id=closed_mine):
        sys.exit("falha ao fechar a tarefa K2 closed mine")

    properties = {
        "kanboard.url": BASE_URL,
        "kanboard.user": USER,
        "kanboard.password": PASSWORD,
        "k2.project.id": project_id,
        "k2.project.name": "k2",
        "k2.task.openMine": open_mine,
        "k2.task.openNobody": open_nobody,
        "k2.task.closedMine": closed_mine,
        "k2.task.otherProject": other,
    }
    with open(os.path.join(HERE, "kanboard.properties"), "w", encoding="utf-8") as f:
        for key, value in properties.items():
            f.write(f"{key}={value}\n")
    print(f"Kanboard {rpc('getVersion')} pronto em {BASE_URL}; dados do K2 criados:")
    for key, value in properties.items():
        print(f"  {key}={value}")


if __name__ == "__main__":
    main()
