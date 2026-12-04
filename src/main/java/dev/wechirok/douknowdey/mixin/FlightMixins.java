package dev.wechirok.douknowdey.mixin;

import java.util.List;
import java.util.Set;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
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
        if (target.startsWith("dev.ryanhcode.sable.")) return mods.getModFileById("sable") != null;
        if (target.startsWith("xaero.map.")) return mods.getModFileById("xaeroworldmap") != null;
        if (target.startsWith("net.caffeinemc.mods.lithium.")) return mods.getModFileById("lithium") != null;
        return true;
    }
    @Override public void acceptTargets(Set<String> targets, Set<String> others) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String name, ClassNode type, String mixin, IMixinInfo info) {}

    @Override
    public void postApply(String name, ClassNode type, String mixin, IMixinInfo info) {
        if (!mixin.endsWith(".SableTicketManagerMixin")) return;
        int handlers = 0;
        for (var method : type.methods) {
            if (!method.name.endsWith("$sablefarandwide$sfw$injectUpdate")) continue;
            handlers++;
            int matching = 0;
            for (var instruction : method.instructions.toArray()) {
                if (instruction instanceof MethodInsnNode call && call.owner.equals(SHIP)
                    && call.name.equals("isRemoved") && call.desc.equals("()Z")) {
                    method.instructions.set(call, new MethodInsnNode(
                        Opcodes.INVOKESTATIC, BRIDGE, "removedForExternalTickets", "(L" + SHIP + ";)Z", false));
                    matching++;
                }
            }
            if (matching != 1) throw new IllegalStateException("Unexpected Sable Far and Wide ticket handler");
        }
        var mods = LoadingModList.get();
        if (mods != null && mods.getModFileById("sablefarandwide") != null && handlers != 1) {
            throw new IllegalStateException("Sable Far and Wide ticket handler is missing");
        }
    }
}
