"""Build CloudSimDS (Shaden M. Alismail) against pristine CloudSim."""
import hashlib
import os
from pathlib import Path
import shutil
import subprocess
import sys
from urllib.request import urlopen
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parent
CACHE = ROOT / ".cache"
BUILD = ROOT / "build"
MODULES = "cloudsim-cloudsim-3.0.3/modules/"
JAVA = MODULES + "cloudsim/src/main/java/"
TRACES = MODULES + "cloudsim-examples/src/main/resources/workload/planetlab/"


def dependency(name, url, expected):
    path = CACHE / name
    if not path.exists():
        with urlopen(url, timeout=90) as response:
            data = response.read()
        if hashlib.sha256(data).hexdigest() != expected:
            sys.exit("Download checksum mismatch for " + name)
        path.write_bytes(data)
    if hashlib.sha256(path.read_bytes()).hexdigest() != expected:
        sys.exit("Unexpected checksum. Remove " + str(path) + " and retry.")
    return path


def build():
    CACHE.mkdir(exist_ok=True)
    archive = dependency("cloudsim.zip",
        "https://codeload.github.com/Cloudslab/cloudsim/zip/refs/tags/cloudsim-3.0.3",
        "30bf6cdab5253fd35a48dc8b81b2333dd7031c4bc8c19a02167cf7a29f78c7bf")
    math = dependency("math.jar",
        "https://repo.maven.apache.org/maven2/org/apache/commons/commons-math3/"
        "3.4.1/commons-math3-3.4.1.jar",
        "d1075b14a71087038b0bfd198f0f7dd8e49b5b3529d8e2eba99e7d9eb8565e4b")
    classes = BUILD / "classes"
    if classes.exists():
        shutil.rmtree(classes)
    classes.mkdir(parents=True)
    sources = []
    with ZipFile(archive) as upstream:
        for name in upstream.namelist():
            if name.startswith(JAVA) and name.endswith(".java"):
                upstream.extract(name, CACHE)
                sources.append((CACHE / name).relative_to(ROOT))
    for folder in ("src", "test"):
        sources.extend(Path(folder).rglob("*.java"))
    args = BUILD / "sources.txt"
    args.write_text("\n".join(p.as_posix() for p in sorted(sources)), encoding="utf8")
    subprocess.run(["java", "-m", "jdk.compiler/com.sun.tools.javac.Main",
                    "-encoding", "ISO-8859-1", "-nowarn", "-proc:none",
                    "-cp", str(math), "-d", str(classes), "@build/sources.txt"], check=True)
    return ["java", "-ea", "-cp", os.pathsep.join(map(str, [classes, math]))]


if __name__ == "__main__":
    os.chdir(ROOT)
    command = build()
    args = sys.argv[1:]
    test = args == ["test"]
    if test:
        command.append("cloudsimds.tests.DistributedSchedulingTest")
    else:
        if args and args[0] == "planetlab":
            with ZipFile(CACHE / "cloudsim.zip") as upstream:
                for name in upstream.namelist():
                    if name.startswith(TRACES) and not name.endswith("/"):
                        upstream.extract(name, CACHE)
            args.insert(1, str(CACHE / TRACES))
        command.extend(["cloudsimds.examples.LaceExperiment", *args])
    # CloudSim prints the clock even with logging disabled and can exit with
    # code zero on failure. Require the final summary and hide clock-only lines.
    result = subprocess.run(command, stdout=subprocess.PIPE, text=True)
    lines = result.stdout.splitlines()
    if result.returncode or not lines or not (
        lines[-1].startswith("PASS ") if test else
        len(lines) >= 2 and lines[-2].startswith("requested,admitted,")
    ):
        print(result.stdout, file=sys.stderr)
        sys.exit("No verified completion. Review the simulation diagnostics.")
    for line in lines:
        if line and not all(ch in "0123456789. " for ch in line):
            print(line)
