"""Executa o CT-K1 em uma instância Docker descartável e preserva as evidências."""

import argparse
import platform
import shutil
import subprocess
import sys
import tempfile
import uuid
from datetime import datetime, timezone
from pathlib import Path

from fixtures import prepare_data, wait_for_kanboard


ROOT = Path(__file__).resolve().parent
IMAGE = "docker.io/kanboard/kanboard@sha256:51a912ecd3b6df0cca2cfb521edb2cb92462c59fff427a4938465178b1f54d19"
TEST = "KanboardTest#k1CloseCompletesSubtasks"


def capture(command, timeout=45, merge_stderr=False):
    result = subprocess.run(
        command, cwd=ROOT, stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT if merge_stderr else subprocess.PIPE,
        encoding="utf-8", errors="replace", timeout=timeout,
    )
    if result.returncode:
        detail = (result.stderr or result.stdout).strip()
        raise RuntimeError(f"{command[0]} {command[1]} retornou {result.returncode}: {detail}")
    return result.stdout.strip()


def discard_container(name, evidence):
    try:
        container = capture([
            "docker", "ps", "-aq", "--filter", f"name=^/{name}$", "--filter", f"label=org.cos482.run={name}",
        ])
        if not container:
            return True
        try:
            server_log = capture(["docker", "logs", container], merge_stderr=True)
        except (OSError, RuntimeError, subprocess.SubprocessError) as error:
            server_log = str(error)
        capture(["docker", "rm", "-f", "-v", container])
        (evidence / "servidor.log").write_text(server_log + "\n", encoding="utf-8")
        cleanup = f"Contêiner {name} e volumes anônimos removidos."
    except (OSError, RuntimeError, subprocess.SubprocessError) as error:
        cleanup = f"Falha no descarte de {name}: {error}"
        print(cleanup, file=sys.stderr)
        (evidence / "limpeza.log").write_text(cleanup + "\n", encoding="utf-8")
        return False
    (evidence / "limpeza.log").write_text(cleanup + "\n", encoding="utf-8")
    return True


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--port", type=int, help="porta em loopback, escolhida pelo Docker se omitida")
    args = parser.parse_args()
    if args.port is not None and not 1 <= args.port <= 65535:
        parser.error("A porta deve estar entre 1 e 65535.")

    evidence_root = ROOT / "evidencias"
    evidence_root.mkdir(exist_ok=True)
    started = datetime.now(timezone.utc)
    evidence = Path(tempfile.mkdtemp(prefix=started.strftime("%Y%m%dT%H%M%SZ-"), dir=evidence_root))
    print(f"Evidências em {evidence}", flush=True)
    environment = evidence / "ambiente.log"
    environment.write_text(
        f"Início UTC: {started.isoformat()}\nHost: {platform.platform()}\n"
        f"Python: {platform.python_version()}\nImagem: {IMAGE}\n", encoding="utf-8",
    )

    name = None
    status = 1
    try:
        maven = shutil.which("mvn")
        if not maven:
            raise RuntimeError("Maven (mvn) não encontrado no PATH.")
        if not shutil.which("docker"):
            raise RuntimeError("Docker não encontrado no PATH.")
        engine = capture(["docker", "version", "--format", "{{.Server.Version}}"])
        maven_version = capture([maven, "--version"])
        with environment.open("a", encoding="utf-8") as log:
            log.write(f"Docker Engine: {engine}\n{maven_version}\n")

        binding = f"127.0.0.1:{args.port or ''}:80"
        print("Iniciando o Kanboard no Docker.", flush=True)
        name = f"cos482-ct-k1-{uuid.uuid4().hex}"
        with environment.open("a", encoding="utf-8") as log:
            log.write(f"Contêiner Docker: {name}\n")
        container = capture([
            "docker", "create", "--name", name, "--label", f"org.cos482.run={name}", "--publish", binding,
            "--mount", "type=volume,destination=/var/www/app/data,volume-nocopy", IMAGE,
        ], timeout=600)
        with environment.open("a", encoding="utf-8") as log:
            log.write(f"ID do contêiner: {container}\n")
        capture(["docker", "cp", "config.php", f"{name}:/var/www/app/config.php"])
        capture(["docker", "start", name])
        address = capture(["docker", "port", name, "80/tcp"])
        port = int(address.rsplit(":", 1)[1])
        image_id = capture(["docker", "inspect", "--format", "{{.Image}}", name])
        with environment.open("a", encoding="utf-8") as log:
            log.write(f"ID da imagem: {image_id}\nURL: http://{address}/\n")
        version = wait_for_kanboard(port)
        prepare_data(port, evidence)

        command = [maven, "-B", "-ntp", "-Dstyle.color=never",
                   f"-Dcos482.evidenceDir={evidence.relative_to(ROOT).as_posix()}",
                   f"-Dcos482.buildDir=target/{evidence.name}", f"-Dtest={TEST}", "test"]
        with environment.open("a", encoding="utf-8") as log:
            log.write(f"Versão confirmada pela API: {version}\nComando Maven: {subprocess.list2cmdline(command)}\n")
        maven_log = evidence / "maven.log"
        print(f"Executando {TEST}. Saída em {maven_log}", flush=True)
        with maven_log.open("wb") as log:
            status = subprocess.run(command, cwd=ROOT, stdout=log, stderr=subprocess.STDOUT).returncode
        print(maven_log.read_text(encoding="utf-8", errors="replace"), end="")
    except KeyboardInterrupt:
        print("Execução interrompida.", file=sys.stderr)
        status = 130
    except (OSError, RuntimeError, ValueError, KeyError, TypeError, subprocess.SubprocessError) as error:
        (evidence / "erro.log").write_text(f"{error}\n", encoding="utf-8")
        print(f"Falha na execução: {error}", file=sys.stderr)
    finally:
        if name and not discard_container(name, evidence):
            status = status or 1
    return status


if __name__ == "__main__":
    sys.exit(main())
