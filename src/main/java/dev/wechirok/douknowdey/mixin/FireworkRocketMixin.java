package dev.wechirok.douknowdey.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.wechirok.douknowdey.FlightMovement;
import dev.wechirok.douknowdey.FlightRocket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(FireworkRocketEntity.class)
abstract class FireworkRocketMixin extends Projectile implements FlightRocket {
    @Shadow private LivingEntity attachedToEntity;

    protected FireworkRocketMixin(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
    }

    @Override
    public ServerPlayer douknowdey$pilot() {
        return attachedToEntity instanceof ServerPlayer player ? player : null;
    }

    @Override
    public boolean isAlwaysTicking() {
        return douknowdey$pilot() != null || super.isAlwaysTicking();
    }

    @WrapMethod(method = "tick")
    private void tickWithPilot(Operation<Void> original) {
        ServerPlayer pilot = douknowdey$pilot();
        if (pilot == null) {
            original.call();
        } else if (!FlightRocket.followsPilot(this)) {
            discard();
        } else {
            FlightMovement.run(pilot, () -> original.call());
        }
    }
}
