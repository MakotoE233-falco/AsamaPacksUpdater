"""Offline builds for Asama Packs. Python 3.9+, JDK 17+, local Minecraft libraries."""
import argparse
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import time
from contextlib import contextmanager
import zipfile

ROOT = Path(__file__).resolve().parent
VERSION = json.loads((ROOT / 'fabric.mod.json').read_text(encoding='utf-8'))['version']


def tool(name):
    filename = name + ('.exe' if os.name == 'nt' else '')
    if os.getenv('JAVA_HOME'):
        path = Path(os.environ['JAVA_HOME']) / 'bin' / filename
        if path.is_file():
            return str(path)
    return shutil.which(name) or name


def run(*args):
    subprocess.run([str(a) for a in args], check=True, cwd=ROOT)


@contextmanager
def workspace():
    # Windows can keep a newly scanned JAR locked briefly after the JVM exits.
    directory = tempfile.TemporaryDirectory(prefix='asama-')
    try:
        yield Path(directory.name)
    finally:
        for attempt in range(6):
            try:
                directory.cleanup()
                break
            except PermissionError:
                if attempt == 5:
                    raise
                time.sleep(0.2 * (attempt + 1))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--minecraft', type=Path, required=True,
                        help='Path to .minecraft containing libraries')
    parser.add_argument('--network', action='store_true', help='Also test public GitHub downloads')
    parser.add_argument('--ui', action='store_true', help='Run Swing tests on a desktop')
    args = parser.parse_args()
    lib = args.minecraft.resolve() / 'libraries'
    gson = lib / 'com/google/code/gson/gson/2.10/gson-2.10.jar'
    loader = lib / 'net/fabricmc/fabric-loader/0.18.4/fabric-loader-0.18.4.jar'
    for jar in (gson, loader):
        if not jar.is_file():
            parser.error('Missing library: ' + str(jar))

    output = ROOT / 'build'
    output.mkdir(exist_ok=True)
    with workspace() as work:
        classes = work / 'classes'
        classes.mkdir()
        javac = [tool('javac'), '--release', '17', '-encoding', 'UTF-8']
        run(*javac, '-cp', os.pathsep.join(map(str, (gson, loader))), '-d',
            classes, *sorted((ROOT / 'src/asama').glob('*.java')))
        binary = work / f'AsamaPacks-{VERSION}.jar'
        with zipfile.ZipFile(binary, 'w', zipfile.ZIP_DEFLATED) as app:
            app.writestr('META-INF/MANIFEST.MF',
                         'Manifest-Version: 1.0\r\nMain-Class: asama.Start\r\n\r\n')
            for path in sorted(classes.rglob('*.class')):
                app.write(path, path.relative_to(classes).as_posix())
            for name in ('fabric.mod.json', 'LICENSE'):
                app.write(ROOT / name, name)
        cp = os.pathsep.join(map(str, (binary, gson, work)))
        run(*javac, '-cp', cp, '-d', work, 'tests/Check.java', 'tests/ReleaseCheck.java', 'tests/UploadCheck.java')
        run(tool('java'), '-cp', cp, 'asama.Check', work / 'offline',
            'network' if args.network else 'local')
        run(tool('java'), '-cp', cp, 'asama.ReleaseCheck', work / 'simulation',
            *(['--network'] if args.network else []))
        run(tool('java'), '-cp', cp, 'asama.UploadCheck', work / 'upload')
        if args.ui:
            run(*javac, '-cp', cp, '-d', work, 'tests/KanbunCheck.java')
            run(tool('java'), '-cp', cp, 'asama.KanbunCheck', work / 'ui')
        shutil.copyfile(binary, output / binary.name)
        with zipfile.ZipFile(output / 'AsamaPacks-Fabric-1.20.1.zip', 'w',
                             zipfile.ZIP_DEFLATED) as dist:
            dist.write(binary, binary.name)
            for name in ('AsamaPacks.cmd', 'README.md', 'LICENSE'):
                dist.write(ROOT / 'distribution' / name if name != 'LICENSE' else ROOT / name, name)
    print('Build complete:', output)


if __name__ == '__main__':
    main()
