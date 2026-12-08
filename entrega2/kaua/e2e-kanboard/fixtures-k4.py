#!/usr/bin/env python3
"""Preparação do caso K4 (validação do formulário de nova tarefa) do Plano de Teste E2E do Kanboard.

1. Sobe uma instância limpa do Kanboard v1.2.58 em Docker (container descartável, SQLite interno, sem volume).
2. Cria, pela API JSON-RPC, o projeto "k4" vazio (colunas padrão, nenhuma tarefa).
3. Grava kanboard.properties, lido pelo teste Selenium.

Uso: python3 fixtures-k4.py        (limpeza: docker stop cos482-kanboard)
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

    project_id = rpc("createProject", name="k4")
    if not project_id:
        sys.exit("falha ao criar o projeto k4")
    if rpc("getAllTasks", project_id=project_id, status_id=1):
        sys.exit("o projeto k4 deveria começar sem tarefas")

    properties = {
        "kanboard.url": BASE_URL,
        "kanboard.user": USER,
        "kanboard.password": PASSWORD,
        "k4.project.id": project_id,
        "k4.project.name": "k4",
    }
    with open(os.path.join(HERE, "kanboard.properties"), "w", encoding="utf-8") as f:
        for key, value in properties.items():
            f.write(f"{key}={value}\n")
    print(f"Kanboard {rpc('getVersion')} pronto em {BASE_URL}; dados do K4 criados:")
    for key, value in properties.items():
        print(f"  {key}={value}")


if __name__ == "__main__":
    main()
