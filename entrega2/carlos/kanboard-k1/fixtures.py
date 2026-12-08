"""Prepara e confere as precondições do CT-K1 pela API local do Kanboard."""

import base64
import json
import time
from urllib.error import URLError
from urllib.request import ProxyHandler, Request, build_opener


VERSION = "1.2.58"
AUTHORIZATION = base64.b64encode(b"jsonrpc:cos482-fixture-token").decode("ascii")
HTTP = build_opener(ProxyHandler({}))


def rpc(port, method, **params):
    request = Request(
        f"http://127.0.0.1:{port}/jsonrpc.php",
        data=json.dumps({"jsonrpc": "2.0", "id": 1, "method": method, "params": params}).encode(),
        headers={"Authorization": f"Basic {AUTHORIZATION}", "Content-Type": "application/json"},
    )
    with HTTP.open(request, timeout=5) as response:
        payload = json.load(response)
    if "error" in payload or "result" not in payload:
        raise RuntimeError(f"{method}: {payload}")
    return payload["result"]


def wait_for_kanboard(port):
    deadline = time.monotonic() + 90
    last_error = "sem resposta"
    while time.monotonic() < deadline:
        try:
            version = str(rpc(port, "getVersion"))
        except (URLError, OSError, ValueError, RuntimeError) as error:
            last_error = str(error)
            time.sleep(1)
            continue
        version = version[1:] if version.startswith("v") else version
        if version != VERSION:
            raise RuntimeError(f"Versão inesperada do Kanboard: {version!r}; esperada: {VERSION}.")
        return version
    raise RuntimeError(f"Kanboard indisponível após a inicialização: {last_error}")


def create_id(port, method, **params):
    value = rpc(port, method, **params)
    if type(value) is not int or value <= 0:
        raise RuntimeError(f"{method}: identificador inválido: {value!r}")
    return value


def prepare_data(port, evidence):
    project = create_id(port, "createProject", name="k1")
    task = create_id(port, "createTask", project_id=project, title="K1 parent")
    todo = create_id(port, "createSubtask", task_id=task, title="K1 todo", status=0)
    started = create_id(port, "createSubtask", task_id=task, title="K1 started", status=1)

    parent = rpc(port, "getTask", task_id=task)
    subtasks = rpc(port, "getAllSubtasks", task_id=task)
    if not isinstance(parent, dict) or str(parent.get("is_active")) not in ("1", "True", "true"):
        raise RuntimeError("A tarefa pai não está aberta.")
    if not isinstance(subtasks, list):
        raise RuntimeError(f"Não foi possível consultar as subtarefas: {subtasks!r}")
    actual = {int(subtask["id"]): (subtask["title"], int(subtask["status"])) for subtask in subtasks}
    if len(subtasks) != 2 or actual != {todo: ("K1 todo", 0), started: ("K1 started", 1)}:
        raise RuntimeError(f"Estados iniciais inesperados: {actual!r}")

    data = {
        "project": {"name": "k1", "id": project},
        "task": {"title": parent["title"], "id": task, "is_active": parent["is_active"]},
        "subtasks": [
            {"id": subtask_id, "title": title, "status": status}
            for subtask_id, (title, status) in actual.items()
        ],
    }
    (evidence / "fixture-k1.json").write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")
    (evidence / "kanboard.properties").write_text(
        f"k1.port={port}\nk1.project={project}\nk1.task={task}\n", encoding="ascii"
    )
