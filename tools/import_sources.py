import json
import re
import shutil
from pathlib import Path


PROJECT = Path(__file__).resolve().parents[1]
RECOVERY = PROJECT.parent / 'clarity-recovery'
SOURCE = RECOVERY / 'deobfuscated'


def relocate(text):
    text = text.replace('need.clarity.agent.asm', 'org.objectweb.asm')
    text = text.replace('need/clarity/agent/asm', 'org/objectweb/asm')
    text = re.sub(r'need\.clarity(?!\.(?:agent|lib\.luau)(?:\.|\b))', 'dev.clarity', text)
    text = re.sub(r'need/clarity/(?!agent/|lib/luau/)', 'dev/clarity/', text)
    return text


def import_sources():
    copied_sources = 0
    copied_resources = 0
    for original in sorted(SOURCE.rglob('*')):
        if not original.is_file():
            continue
        relative = original.relative_to(SOURCE)
        relative_name = relative.as_posix()
        if original.suffix == '.java':
            if not relative_name.startswith('need/clarity/') or relative_name.startswith('need/clarity/agent/asm/'):
                continue
            text = relocate(original.read_text(encoding='utf-8'))
            package = re.search(r'^package ([^;]+);', text, re.MULTILINE).group(1)
            source_root = 'src/vendor/java' if package.startswith('need.clarity.') else 'src/main/java'
            target = PROJECT / source_root / package.replace('.', '/') / original.name
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_text(text, encoding='utf-8', newline='\n')
            copied_sources += 1
        elif relative_name not in ('fabric.stub.mod.json', 'META-INF/MANIFEST.MF'):
            target = PROJECT / 'src/main/resources' / relative
            target.parent.mkdir(parents=True, exist_ok=True)
            if original.suffix in ('.json', '.txt', '.html', '.glsl', '.fsh', '.vsh', '.sha1'):
                target.write_text(relocate(original.read_text(encoding='utf-8')), encoding='utf-8', newline='\n')
            else:
                shutil.copyfile(original, target)
            copied_resources += 1
    original_hwid = RECOVERY / 'decompiled/need/clarity/agent/loader/Hwid.java'
    target_hwid = PROJECT / 'src/vendor/java/need/clarity/agent/loader/Hwid.java'
    target_hwid.write_text(relocate(original_hwid.read_text(encoding='utf-8')), encoding='utf-8', newline='\n')
    metadata_path = PROJECT / 'src/main/resources/fabric.mod.json'
    metadata = json.loads(metadata_path.read_text(encoding='utf-8'))
    metadata['version'] = '26.4'
    metadata['name'] = 'Clarity Client'
    metadata['entrypoints']['client'] = ['dev.clarity.dev.ClientSmokeTest']
    metadata_path.write_text(json.dumps(metadata, indent=2) + '\n', encoding='utf-8', newline='\n')
    wrapper = PROJECT / 'gradle/wrapper'
    wrapper.mkdir(parents=True, exist_ok=True)
    for filename in ('gradle-wrapper.jar', 'gradle-wrapper.properties'):
        shutil.copyfile(RECOVERY / 'gradle/wrapper' / filename, wrapper / filename)
    for filename in ('gradlew', 'gradlew.bat'):
        shutil.copyfile(RECOVERY / filename, PROJECT / filename)
    print(json.dumps({'imported_java_files': copied_sources + 1, 'imported_resource_files': copied_resources}))


if __name__ == '__main__':
    import_sources()
