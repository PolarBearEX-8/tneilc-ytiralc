import difflib
import re
from pathlib import Path

root = Path(__file__).resolve().parents[1]
changes = {}


def replace(relative, before, after):
    path = root / relative
    original, current = changes.get(path, (path.read_text(encoding='utf-8'), path.read_text(encoding='utf-8')))
    assert before in current, (relative, before)
    changes[path] = (original, current.replace(before, after))


def transform(path, operation):
    original, current = changes.get(path, (path.read_text(encoding='utf-8'), path.read_text(encoding='utf-8')))
    changes[path] = (original, operation(current))


for path in (root / 'src/main/java/dev/clarity/mixin').rglob('*.java'):
    transform(path, lambda text: re.sub(
        r'\(([A-Za-z_$][\w.$]*(?:<[^>]+>)?)\)\s+this\b',
        lambda match: match.group(0) if match.group(1) == 'Object' else '(' + match.group(1) + ') (Object) this', text))
    transform(path, lambda text: re.sub(r'\bthis\s*([!=]=)', r'(Object) this \1', text))
    transform(path, lambda text: re.sub(r'([!=]=)\s*this\b', r'\1 (Object) this', text))

main = 'src/main/java/dev/clarity/'
replace(main + 'script/Types.java', 'private static Function ent(java.util.function.Function<net.minecraft.world.entity.Entity, java.lang.Object> function)', 'private static Function<Object, Object> ent(Function<Entity, ?> function)')
replace(main + 'script/Types.java', 'private static Function live(java.util.function.Function<net.minecraft.world.entity.LivingEntity, java.lang.Object> function)', 'private static Function<Object, Object> live(Function<LivingEntity, ?> function)')
replace(main + 'script/Types.java', 'for (Holder holder : itemStack.getEnchantments().keySet())', 'for (var holder : itemStack.getEnchantments().keySet())')
replace(main + 'modules/visual/WeaponModels.java', 'java.util.function.Consumer<java.lang.Object>', 'java.util.function.Consumer<dev.clarity.render.Shader>')
replace(main + 'modules/visual/WeaponModels.java', 'Consumer consumer)', 'Consumer<dev.clarity.render.Shader> consumer)')
replace(main + 'render/worldfx/SkyFx.java', 'new ArrayList(events)', 'new ArrayList<>(events)')
replace(main + 'clickgui/ClickGui.java', 'final java.util.Map<java.lang.String, java.lang.Object> measured', 'final java.util.Map<java.lang.String, java.lang.Float> measured')
replace(main + 'clickgui/ClickGui.java', 'final java.util.Map<java.lang.String, java.lang.Object> scroll', 'final java.util.Map<java.lang.String, float[]> scroll')
replace(main + 'clickgui/ClickGui.java', 'private final java.util.Map<java.lang.String, java.lang.Object> pendingScroll', 'private final java.util.Map<java.lang.String, java.lang.Float> pendingScroll')
path = root / main / 'clickgui/ClickGui.java'
transform(path, lambda text: re.sub(r'java\.util\.Map<java\.lang\.String, java\.lang\.Object> (map\d*) = this\.(measured|scroll);',
    lambda match: 'var ' + match.group(1) + ' = this.' + match.group(2) + ';', text))
replace(main + 'clickgui/GuiData.java', 'java.util.LinkedHashMap<java.lang.String, java.util.List> categories', 'java.util.LinkedHashMap<java.lang.String, java.util.List<GuiData.Module>> categories')
replace('src/vendor/java/need/clarity/lib/luau/LuaState.java', 'checkOption(int i, @Nullable String string, List list)', 'checkOption(int i, @Nullable String string, List<String> list)')
replace(main + 'render/gothic/GothicWorld.java', 'new SpecialModelRenderer() {', 'new SpecialModelRenderer<GothicWorld.Item>() {')


def finish():
    print('*** Begin Patch')
    for path, (original, current) in sorted(changes.items()):
        if original == current:
            continue
        print('*** Update File: ' + path.as_posix())
        for line in list(difflib.unified_diff(original.splitlines(), current.splitlines(), n=3))[2:]:
            print('@@' if line.startswith('@@') else line)
    print('*** End Patch')


finish()
