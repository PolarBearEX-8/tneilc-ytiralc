import difflib
import re
from pathlib import Path

root = Path(__file__).resolve().parents[1]
sources = root / 'src/main/java'
changes = {}


def source(name):
    matches = list(sources.rglob(name))
    if not matches:
        matches = list((root / 'src/vendor/java').rglob(name))
    assert len(matches) == 1, (name, matches)
    return matches[0]


def update(name, operation):
    path = source(name)
    original, current = changes.get(path, (path.read_text(encoding='utf-8'), path.read_text(encoding='utf-8')))
    changes[path] = original, operation(current)


def replace(name, before, after):
    def operation(text):
        assert before in text, (name, before)
        return text.replace(before, after)
    update(name, operation)


def typed(name, old, new):
    replace(name, old, new)


for path in (sources / 'dev/clarity/mixin').rglob('*.java'):
    update(path.name, lambda text: text.replace('this instanceof ', '(Object) this instanceof '))

typed('SpatialAudioEngine.java', 'Map INJECTED', 'Map<Object, SourceState> INJECTED')
typed('ScriptCloud.java', 'Consumer consumer)', 'Consumer<String> consumer)')
for name in ['ClickGui.java', 'FriendSettings.java']:
    typed(name, 'var arrayList = new ArrayList<>(List.of(string, string1));', 'ArrayList<Object> arrayList = new ArrayList<>(List.of(string, string1));')
typed('Theme.java', 'java.util.Map<java.lang.Object, java.lang.String>', 'java.util.Map<java.lang.String, java.lang.String>')
replace('ClickGui.java', 'map = this.scroll;\n            String string8', 'var columnScroll = this.scroll;\n            String string8')
replace('ClickGui.java', 'float[] o = map.computeIfAbsent(', 'float[] o = columnScroll.computeIfAbsent(')
replace('ClickGui.java', 'java.util.Map<java.lang.String, java.util.List<java.lang.String>> map = "select"', 'var map = "select"')
replace('ClickGui.java', '        label144:', '        boolean avatarDrawn;\n        label144:')
replace('ClickGui.java', 'bl5 = true;', 'avatarDrawn = true;')
replace('ClickGui.java', 'bl5 = false;', 'avatarDrawn = false;')
replace('ClickGui.java', 'boolean bl2 = bl5;', 'boolean bl2 = avatarDrawn;')
replace('ClickGui.java', ': ("Click GUI".equals(string) ? GUI_SETTINGS : List.of()))', ': ("Click GUI".equals(string) ? GUI_SETTINGS : List.<GuiData.Setting>of()))')
for name in ['ClickGui.java', 'HudEditorPanel.java']:
    replace(name, 'return object instanceof Boolean boolean_x\n                    ? boolean_x == boolean_x', 'return object instanceof Boolean actualBoolean\n                    ? actualBoolean.booleanValue() == boolean_x.booleanValue()')
typed('Api.java', 'java.util.Map<java.lang.String, java.util.List> FNS', 'java.util.Map<java.lang.String, java.util.List<Api.Entry>> FNS')
typed('Script.java', 'java.util.Map<java.lang.String, java.util.List> handlers', 'java.util.Map<java.lang.String, java.util.List<Script.Handler>> handlers')
replace('Script.java', 'java.util.ArrayList<dev.clarity.script.Script.Handler> arrayList = (List) this.handlers.get(handler.event);', 'java.util.List<Script.Handler> arrayList = this.handlers.get(handler.event);')
replace('Script.java', 'List list = (List) this.handlers.get(string);', 'List<Script.Handler> list = this.handlers.get(string);')
replace('ScriptManager.java', 'for (Path path : stream.sorted()::iterator)', 'for (Path path : (Iterable<Path>) stream.sorted()::iterator)')
typed('Gfx.java', 'java.util.Map<java.lang.Integer, java.util.Map> WHERE', 'java.util.Map<java.lang.Integer, java.util.Map<java.lang.String, java.lang.Integer>> WHERE')
typed('Friend.java', 'java.util.Map<java.lang.String, java.io.Serializable>', 'java.util.Map<java.lang.String, java.lang.Object>')
typed('ConfigSchema.java', 'java.util.Map<java.lang.String, java.util.Set>', 'java.util.Map<java.lang.String, java.util.Set<java.lang.String>>')
typed('ConfigSchema.java', 'java.util.HashMap<java.lang.String, java.util.Set>', 'java.util.HashMap<java.lang.String, java.util.Set<java.lang.String>>')
replace('ConfigFiles.java', 'public static List list() {\n        ArrayList arrayList', 'public static List<Path> list() {\n        ArrayList<Path> arrayList')
replace('ConfigFiles.java', '(java.lang.Iterable<List>) arrayList', 'arrayList')
typed('ConfigMigrate.java', 'UnaryOperator unaryOperator', 'UnaryOperator<String> unaryOperator')
replace('Schematic.java', 'HashMap hashMap = new HashMap<>();', 'HashMap<Block, Integer> hashMap = new HashMap<>();')
replace('Prices.java', 'ArrayList arrayList =\n                new ArrayList<>(((ItemLore)', 'var arrayList =\n                new ArrayList<>(((ItemLore)')
replace('Rules.java', 'Object object =\n                        itemStack.is(Items.ITEM_FRAME)', 'ItemFrame object =\n                        itemStack.is(Items.ITEM_FRAME)')
replace('FakeSurroundings.java', 'Object object =\n                            entity instanceof GlowItemFrame', 'ItemFrame object =\n                            entity instanceof GlowItemFrame')
typed('BuildFx.java', 'Function function)', 'Function<BlockState, net.minecraft.client.renderer.texture.TextureAtlasSprite> function)')
replace('FriendManager.java', 'Comparator.comparing(friend -> friend.displayName()', 'Comparator.comparing((Friend friend) -> friend.displayName()')
replace('Overtick.java', 'ints(List list)', 'ints(List<Integer> list)')
typed('Overtick.java', 'Map heldChunks', 'Map<Long, Integer> heldChunks')
typed('Overtick.java', 'java.util.ArrayList<net.minecraft.network.syncher.SynchedEntityData.DataValue>', 'java.util.ArrayList<net.minecraft.network.syncher.SynchedEntityData.DataValue<?>>')
typed('OvertickGhosts.java', 'DataValue<java.lang.Object>', 'DataValue<?>')
for name in ['AnchorAura.java', 'AutoElytraMace.java', 'StunWeb.java']:
    typed(name, 'java.util.ArrayList<net.minecraft.world.entity.Entity>', 'java.util.ArrayList<net.minecraft.world.entity.LivingEntity>')
replace('Targets.java', 'java.util.List<net.minecraft.world.entity.Entity> list) {', 'java.util.List<? super LivingEntity> list) {')
replace('Targets.java', 'for (LivingEntity livingEntity : (java.lang.Iterable<LivingEntity>) list) {\n                if (isTypeAllowed(livingEntity)', 'for (Entity candidate : list) {\n                if (candidate instanceof LivingEntity livingEntity && isTypeAllowed(livingEntity)')
replace('CrystalAura.java', 'for (Map map : this.blacklist)', 'for (Map<?, Long> map : this.blacklist)')
replace('CrystalAura.java', 'java.util.List<net.minecraft.world.entity.Entity> foes', 'java.util.List<net.minecraft.world.entity.LivingEntity> foes')
replace('CrystalAura.java', 'java.util.List<net.minecraft.world.entity.Entity> list = this.pickTargets', 'java.util.List<net.minecraft.world.entity.LivingEntity> list = this.pickTargets')
replace('CrystalAura.java', 'static void noteFoes(java.util.List<net.minecraft.world.entity.Entity>', 'static void noteFoes(java.util.List<net.minecraft.world.entity.LivingEntity>')
update('CrystalAura.java', lambda text: re.sub(r'private java\.util\.List<net\.minecraft\.world\.entity\.Entity> pickTargets.*?(?=\n    private )', lambda match: match.group().replace('net.minecraft.world.entity.Entity>', 'net.minecraft.world.entity.LivingEntity>'), text, flags=re.S))
replace('GhostLink.java', 'packet.handle(clientPacketListener);', '((Packet) packet).handle(clientPacketListener);')
replace('GrimFullNoSlow.java', '(java.lang.Iterable<Holder>) STATS', 'STATS')
replace('GrimFullNoSlow.java', '(java.lang.Iterable<Holder>) EFFECTS', 'EFFECTS')
replace('VClip.java', 'Object object =', 'Entity object =')
for field in ['chatScores', 'confidenceMap']:
    update('AntiCheatDetector.java', lambda text, field=field: re.sub(r'Map\s+' + field + r'\b', 'Map<String, Float> ' + field, text))
replace('AutoTool.java', 'Optional optional = registry.get', 'var optional = registry.get')
for kind in ['Challenge', 'ChallengeResponse', 'OptOut', 'OptOutAck', 'Version']:
    def codec(text, kind=kind):
        start = text.index('public record ' + kind + '(') if 'public record ' + kind + '(' in text else text.index('public static final class ' + kind + ' ')
        end = text.find('\n    public ', start + 10)
        if end < 0:
            end = len(text)
        section = text[start:end]
        section = re.sub(r'\bType(\s+(?:/\*.*?\*/\s*)?TYPE)', r'Type<' + kind + r'>\1', section)
        section = re.sub(r'\bStreamCodec(\s+(?:/\*.*?\*/\s*)?STREAM_CODEC)', r'StreamCodec<FriendlyByteBuf, ' + kind + r'>\1', section)
        section = section.replace('new StreamCodec()', 'new StreamCodec<FriendlyByteBuf, ' + kind + '>()')
        return text[:start] + section + text[end:]
    update('OptimizerPackets.java', codec)
update('modules/visual/ArrayList.java', lambda text: text.replace('int bx =\n                                            moduleBase4', 'int categoryOrder =\n                                            moduleBase4').replace('return bx != 0\n                                            ? bx', 'return categoryOrder != 0\n                                            ? categoryOrder'))
replace('BlockOutline.java', 'Object object = j[0]++;', 'int object = j[0]++;')
typed('BoatSkins.java', 'java.util.Map<net.minecraft.client.renderer.entity.state.AvatarRenderState, dev.clarity.modules.visual.BoatSkins.Rider> RIDERS', 'java.util.Map<java.lang.Object, dev.clarity.modules.visual.BoatSkins.Rider> RIDERS')
replace('CustomChat.java', 'List list1)', 'List<net.minecraft.client.multiplayer.chat.GuiMessage.Line> list1)')
typed('FlagTrace.java', 'Function FIND', 'Function<java.util.stream.Stream<StackFrame>, Short> FIND')
typed('GothicStage.java', 'java.util.Map<java.lang.Object, dev.clarity.render.gothic.GothicAnimation>', 'java.util.Map<GothicStage.Weapon, dev.clarity.render.gothic.GothicAnimation>')
typed('GothicStage.java', 'java.util.List<java.util.List> tracers', 'java.util.List<java.util.List<double[]>> tracers')
replace('GothicGpu.java', 'pending.finishCompile();', '((Pending) pending).finishCompile();')
typed('RbxmLoader.java', 'java.util.Map<java.lang.Object, dev.clarity.modules.visual.playermodel.RbxmLoader.Inst>', 'java.util.Map<java.lang.Integer, dev.clarity.modules.visual.playermodel.RbxmLoader.Inst>')
replace('TrailFx.java', 'double do_x = this.rnd() * Math.PI * 2.0;\n                    double do_x = (0.45 + 0.4 * this.rnd()) * i;\n                    double ba = Math.cos(do_x);\n                    double bb = Math.sin(do_x);', 'double strandAngle = this.rnd() * Math.PI * 2.0;\n                    double do_x = (0.45 + 0.4 * this.rnd()) * i;\n                    double ba = Math.cos(strandAngle);\n                    double bb = Math.sin(strandAngle);')
update('TrailFx.java', lambda text: re.sub(r'float do_xxxxxxxxxxxx = mix.*?(?=\n                        })', lambda match: re.sub(r'\bdo_xxxxxxxxxxxx\b', 'redChannel', match.group()), text, count=1, flags=re.S))
replace('SkyShaders.java', 'private static Object get(String string, Object object)', 'private static <Value> Value get(String string, Value object)')
replace('SkyShaders.java', 'return number.floatValue();', 'return (Value) Float.valueOf(number.floatValue());')
replace('SkyShaders.java', ': object1;', ': (Value) object1;')
replace('ChatHud.java', '                    java.util.ArrayList<Block> arrayList = new ArrayList<>();\n', '')
replace('ChatHud.java', 'long time) {}\n\n                    for', 'long time) {}\n\n                    java.util.ArrayList<Block> arrayList = new ArrayList<>();\n                    for')
for name in ['ChatHud.java', 'McText.java']:
    typed(name, 'java.util.List<java.util.List>', 'java.util.List<java.util.List<McText.Run>>')
replace('McText.java', 'java.util.ArrayList<java.util.List>', 'java.util.ArrayList<java.util.List<McText.Run>>')
replace('ChatHud.java', '(java.lang.Iterable<List>) list1', 'list1')
for name in ['HudHistory.java', 'HudStyle.java']:
    update(name, lambda text: re.sub(r'java\.lang\.Comparable(?:<[^>]+>)?', 'java.lang.Object', text))
replace('PerMovementEvents.java', '(java.lang.Iterable<Consumer>) LISTENERS', 'LISTENERS')
for name in ['CapePhysics.java', 'ChamsCollector.java']:
    replace(name, 'for (Class class_x : class_x.getInterfaces()) {', 'for (Class<?> interfaceType : class_x.getInterfaces()) {')
    update(name, lambda text: re.sub(r'for \(Class<\?> interfaceType.*?(?=catch \(NoSuchMethodException)', lambda match: match.group().replace('class_x.getMethod', 'interfaceType.getMethod'), text, flags=re.S))
replace('ChamsHalo.java', '(java.lang.Iterable<Entry>) sorted', 'sorted')
update('HandShaderRenderer.java', lambda text: re.sub(r'\(pose, vertexConsumer\) ->\s*drawBoxEdges\(\s*vertexConsumer,\s*pose,', lambda match: match.group().replace('(pose,', '(renderPose,').replace('\n                                                pose,', '\n                                                renderPose,').replace('\n                                                    pose,', '\n                                                    renderPose,'), text))
typed('ImageParticles.java', 'Comparator BY_KEY', 'Comparator<P> BY_KEY')
replace('PoseCapture.java', 'java.util.Map<java.lang.Class<java.lang.Object>, java.lang.Object> SKIN_FIELD', 'java.util.Map<java.lang.Class<?>, java.util.Optional<java.lang.reflect.Field>> SKIN_FIELD')
replace('AccessorCompat.java', 'java.lang.Class<java.lang.Object>', 'java.lang.Class<?>')
replace('ClothStrips.java', 'this.lift = nx;', 'this.lift = n;')
for name in ['LibAct.java', 'LibGame.java', 'LibGfx.java', 'LibNet.java']:
    typed(name, 'java.util.Map<java.lang.String, java.lang.String>', 'java.util.Map<java.lang.String, java.lang.Object>')
typed('Modes.java', 'java.util.Map<java.lang.String, java.util.Set>', 'java.util.Map<java.lang.String, java.util.Set<java.lang.String>>')
typed('Modes.java', 'java.util.LinkedHashMap<java.lang.String, java.util.ArrayList<java.lang.String>> linkedHashMap =', 'java.util.LinkedHashMap<java.lang.String, java.lang.Object> linkedHashMap =')
replace('LoaderPanel.java', 'DirectoryStream directoryStream =', 'DirectoryStream<Path> directoryStream =')

print('*** Begin Patch')
for path, (original, current) in sorted(changes.items()):
    if original == current:
        continue
    print('*** Update File: ' + path.as_posix())
    for line in list(difflib.unified_diff(original.splitlines(), current.splitlines(), n=3))[2:]:
        print('@@' if line.startswith('@@') else line)
print('*** End Patch')
