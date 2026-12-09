package dev.wechirok.douknowdey.mixin;

import java.util.List;
import java.util.Set;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class FlightMixins implements IMixinConfigPlugin {
    private static final String SHIP = "dev/ryanhcode/sable/sublevel/ServerSubLevel";
    private static final String BRIDGE = "dev/wechirok/douknowdey/ShipFlight";

    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override
    public boolean shouldApplyMixin(String target, String mixin) {
        var mods = LoadingModList.get();
        if (mods == null) return true;
        if (target.startsWith("dev.ryanhcode.sable.") || mixin.endsWith(".ShipBlockTickMixin"))
            return mods.getModFileById("sable") != null;
        if (target.startsWith("xaero.map.")) return mods.getModFileById("xaeroworldmap") != null;
        if (target.startsWith("net.caffeinemc.mods.lithium.")) return mods.getModFileById("lithium") != null;
        return true;
    }
    @Override public void acceptTargets(Set<String> targets, Set<String> others) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String name, ClassNode type, String mixin, IMixinInfo info) {}

    private static AbstractInsnNode nextOpcode(AbstractInsnNode node) {
        do { node = node.getNext(); } while (node != null && node.getOpcode() < 0);
        return node;
    }

    @Override
    public void postApply(String name, ClassNode type, String mixin, IMixinInfo info) {
        if (!mixin.endsWith(".SableTicketManagerMixin")) return;
        int handlers = 0;
        for (var method : type.methods) {
            if (!method.name.endsWith("$sablefarandwide$sfw$injectUpdate")) continue;
            handlers++;
            int matching = 0;
            LabelNode nextShip = null;
            int unloads = 0;
            for (var instruction : method.instructions.toArray()) {
                if (instruction instanceof MethodInsnNode call && call.owner.equals(SHIP)
                    && call.name.equals("isRemoved") && call.desc.equals("()Z")) {
                    if (!(nextOpcode(call) instanceof JumpInsnNode test) || test.getOpcode() != Opcodes.IFEQ
                        || !(nextOpcode(test) instanceof JumpInsnNode skip) || skip.getOpcode() != Opcodes.GOTO)
                        throw new IllegalStateException("Unexpected Sable Far and Wide ship iteration");
                    nextShip = skip.label;
                    method.instructions.set(call, new MethodInsnNode(
                        Opcodes.INVOKESTATIC, BRIDGE, "removedForExternalTickets", "(L" + SHIP + ";)Z", false));
                    matching++;
                } else if (instruction instanceof MethodInsnNode call && call.owner.equals(
                    "dev/ryanhcode/sable/sublevel/storage/holding/SubLevelHoldingChunkMap") && call.name.equals("moveToUnloaded")
                    && call.desc.equals("(L" + SHIP + ";Lnet/minecraft/world/level/ChunkPos;)V")) {
                    if (nextShip == null || !(nextOpcode(call) instanceof IincInsnNode retry) || retry.incr != -1)
                        throw new IllegalStateException("Unexpected Sable Far and Wide unload retry");
                    var move = new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, "unloadForExternalTickets",
                        "(L" + call.owner + ";L" + SHIP + ";Lnet/minecraft/world/level/ChunkPos;)Z", false);
                    method.instructions.set(call, move);
                    method.instructions.insert(move, new JumpInsnNode(Opcodes.IFEQ, nextShip));
                    unloads++;
                }
            }
            if (matching != 1 || unloads != 1) throw new IllegalStateException("Unexpected Sable Far and Wide ticket handler");
        }
        var mods = LoadingModList.get();
        if (mods != null && mods.getModFileById("sablefarandwide") != null && handlers != 1) {
            throw new IllegalStateException("Sable Far and Wide ticket handler is missing");
        }
    }
}
