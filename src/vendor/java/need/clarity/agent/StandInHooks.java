package need.clarity.agent;

import java.util.List;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

final class StandInHooks {
    private static final String OWNER = "net/fabricmc/fabric/clarity/StandIn";
    private static final String GRAPHICS = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;";
    private static final String BAR = "net/minecraft/client/gui/contextualbar/ContextualBar";
    private static final Map<String, String> GATES =
            Map.of(
                    "extractHearts",
                    "hearts",
                    "extractArmor",
                    "armor",
                    "extractFood",
                    "food",
                    "extractAirBubbles",
                    "air",
                    "extractVehicleHealth",
                    "mount");
    static final Set<String> CLASSES =
            Set.of("net/minecraft/client/Minecraft", "net/minecraft/client/gui/Hud", "net/minecraft/client/gui/screens/Screen", "net/minecraft/client/multiplayer/ClientPacketListener", "net/minecraft/client/multiplayer/ClientCommonPacketListenerImpl", "net/minecraft/network/protocol/common/custom/CustomPacketPayload$1");

    private StandInHooks() {}

    static boolean handles(String string) {
        return CLASSES.contains(string);
    }

    static boolean active(ClassLoader classLoader) {
        try {
            Class.forName("net/fabricmc/fabric/clarity/StandIn".replace('/', '.'), false, classLoader);
            return true;
        } catch (Throwable throwable) {
            return false;
        }
    }

    static void apply(ClassNode classNode) {
        switch (classNode.name) {
            case "net/minecraft/client/Minecraft":
                minecraft(classNode);
                break;
            case "net/minecraft/client/gui/Hud":
                gui(classNode);
                break;
            case "net/minecraft/client/gui/screens/Screen":
                screen(classNode);
                break;
            case "net/minecraft/client/multiplayer/ClientPacketListener":
                join(classNode);
                break;
            case "net/minecraft/client/multiplayer/ClientCommonPacketListenerImpl":
                receive(classNode);
                break;
            case "net/minecraft/network/protocol/common/custom/CustomPacketPayload$1":
                codec(classNode);

            default:
                break;
        }
    }

    private static MethodInsnNode call(String string, String string1) {
        return new MethodInsnNode(184, "net/fabricmc/fabric/clarity/StandIn", string, string1, false);
    }

    private static InsnList thisCall(String string, String string1) {
        InsnList insnList = new InsnList();
        insnList.add(new VarInsnNode(25, 0));
        String string2 = String.valueOf(string1);
        insnList.add(call(string, "(L" + string2 + ";)V"));
        return insnList;
    }

    private static void atReturn(MethodNode methodNode, Supplier<InsnList> supplier) {
        for (AbstractInsnNode abstractInsnNode : methodNode.instructions.toArray()) {
            if (abstractInsnNode.getOpcode() == 177) {
                methodNode.instructions.insertBefore(abstractInsnNode, (InsnList) supplier.get());
            }
        }
    }

    private static void minecraft(ClassNode classNode) {
        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.desc.equals("()V")) {
                if (methodNode.name.equals("tick")) {
                    methodNode.instructions.insert(thisCall("tickStart", classNode.name));
                    atReturn(methodNode, () -> thisCall("tickEnd", classNode.name));
                } else if (methodNode.name.equals("exitWorldAndClose")) {
                    methodNode.instructions.insert(thisCall("stopping", classNode.name));
                }
            }
        }
    }

    private static void gui(ClassNode classNode) {
        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            String string = (String) GATES.get(methodNode.name);
            if (string != null && methodNode.desc.startsWith("(Lnet/minecraft/client/gui/GuiGraphicsExtractor;")) {
                InsnList insnList = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList.add(new VarInsnNode(25, (methodNode.access & 8) != 0 ? 0 : 1));
                insnList.add(call(string, "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)Z"));
                insnList.add(new JumpInsnNode(154, labelNode));
                insnList.add(new InsnNode(177));
                insnList.add(labelNode);
                methodNode.instructions.insert(insnList);
            }

            for (AbstractInsnNode abstractInsnNode : methodNode.instructions.toArray()) {
                if (abstractInsnNode instanceof MethodInsnNode methodInsnNode) {
                    if (methodInsnNode.owner.equals(classNode.name)
                            && methodInsnNode.name.equals("extractItemHotbar")) {
                        InsnList insnList1 = methodNode.instructions;
                        String string2 = "hotbar";
                        String string1 = String.valueOf(classNode.name);
                        insnList1.set(methodInsnNode, call(string2, "(L" + string1 + ";Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"));
                    } else if (methodInsnNode.owner.equals("net/minecraft/client/gui/contextualbar/ContextualBar")
                            && methodInsnNode.name.equals("extractBackground")) {
                        methodNode.instructions.set(methodInsnNode, call("infoBackground", "(Lnet/minecraft/client/gui/contextualbar/ContextualBar;Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"));
                    } else if (methodInsnNode.owner.equals("net/minecraft/client/gui/contextualbar/ContextualBar")
                            && methodInsnNode.name.equals("extractRenderState")) {
                        methodNode.instructions.set(methodInsnNode, call("infoState", "(Lnet/minecraft/client/gui/contextualbar/ContextualBar;Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"));
                    } else if (methodInsnNode.owner.equals("net/minecraft/client/gui/contextualbar/ContextualBar")
                            && methodInsnNode.name.equals("extractExperienceLevel")) {
                        methodNode.instructions.set(
                                methodInsnNode, call("experienceLevel", methodInsnNode.desc));
                    }
                }
            }
        }
    }

    private static void screen(ClassNode classNode) {
        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("init") && methodNode.desc.equals("(II)V")) {
                atReturn(
                        methodNode,
                        () -> {
                            InsnList insnList = new InsnList();
                            insnList.add(new VarInsnNode(25, 0));
                            insnList.add(new VarInsnNode(21, 1));
                            insnList.add(new VarInsnNode(21, 2));
                            String string1 = "screenInit";
                            String string = String.valueOf(classNode.name);
                            insnList.add(call(string1, "(L" + string + ";II)V"));
                            return insnList;
                        });
            }
        }
    }

    private static void join(ClassNode classNode) {
        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("handleLogin")) {
                atReturn(methodNode, () -> thisCall("joined", classNode.name));
            }
        }
    }

    private static void receive(ClassNode classNode) {
        String string = "net/minecraft/network/protocol/common/ClientboundCustomPayloadPacket";
        String string1 = "Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;";

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("handleCustomPayload")) {
                String string5 = methodNode.desc;
                String string2 = String.valueOf(string);
                if (string5.equals("(L" + string2 + ";)V")) {
                    InsnList insnList = new InsnList();
                    LabelNode labelNode = new LabelNode();
                    insnList.add(new VarInsnNode(25, 0));
                    insnList.add(new VarInsnNode(25, 1));
                    String string7 = "payload";
                    String string3 = String.valueOf(string1);
                    insnList.add(
                            new MethodInsnNode(182, string, string7, "()" + string3, false));
                    String string6 = "received";
                    String string4 = String.valueOf(string1);
                    insnList.add(call(string6, "(Ljava/lang/Object;" + string4 + ")Z"));
                    insnList.add(new JumpInsnNode(153, labelNode));
                    insnList.add(new InsnNode(177));
                    insnList.add(labelNode);
                    methodNode.instructions.insert(insnList);
                }
            }
        }
    }

    private static void codec(ClassNode classNode) {
        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("findCodec")) {
                String string = Type.getArgumentTypes(methodNode.desc)[0].getDescriptor();
                String string1 = Type.getReturnType(methodNode.desc).getDescriptor();
                InsnList insnList = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList.add(new VarInsnNode(25, 1));
                String string4 = "codec";
                String string3 = String.valueOf(string1);
                String string2 = String.valueOf(string);
                insnList.add(call(string4, "(" + string2 + ")" + string3));
                insnList.add(new InsnNode(89));
                insnList.add(new JumpInsnNode(198, labelNode));
                insnList.add(new InsnNode(176));
                insnList.add(labelNode);
                insnList.add(new InsnNode(87));
                methodNode.instructions.insert(insnList);
            }
        }
    }
}
