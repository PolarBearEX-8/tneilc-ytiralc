import difflib
import json
from collections import defaultdict
from pathlib import Path
import sys

root = Path(__file__).resolve().parents[1]
grouped = defaultdict(list)
edits_file = 'logs/import-edits.json' if '--imports' in sys.argv else 'logs/type-edits.json'
edits = json.loads((root / edits_file).read_text(encoding='utf-8'))
if '--names' in sys.argv:
    diagnostics = json.loads((root / 'logs/diagnostics.json').read_text(encoding='utf-8'))
    by_path = defaultdict(list)
    for error in diagnostics:
        by_path[Path(error['file']).resolve()].append(error)
    edits = []
    for item in json.loads((root / 'logs/name-edits.json').read_text(encoding='utf-8'))['matches']:
        path = root / 'src' / item['source']
        errors = by_path[path.resolve()]
        if any(error['start'] <= item['start'] < error['end']
               and error['code'] in ('compiler.err.cant.resolve.location', 'compiler.err.doesnt.exist')
               for error in errors):
            edits.append(dict(file=str(path), start=item['start'], end=item['end'], text=item['replacement']))
for edit in edits:
    grouped[Path(edit['file'])].append(edit)
print('*** Begin Patch')
for path, edits in sorted(grouped.items()):
    original = path.read_text(encoding='utf-8')
    encoded = original.encode('utf-16-le')
    previous = len(encoded) // 2
    for edit in sorted(edits, key=lambda item: item['start'], reverse=True):
        assert 0 <= edit['start'] < edit['end'] <= previous, edit
        encoded = encoded[:edit['start'] * 2] + edit['text'].encode('utf-16-le') + encoded[edit['end'] * 2:]
        previous = edit['start']
    changed = encoded.decode('utf-16-le')
    if changed == original:
        continue
    print('*** Update File: ' + path.as_posix())
    difference = list(difflib.unified_diff(original.splitlines(), changed.splitlines(), n=3))
    for line in difference[2:]:
        print('@@' if line.startswith('@@') else line)
print('*** End Patch')
