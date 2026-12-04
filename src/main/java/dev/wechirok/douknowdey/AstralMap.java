package dev.wechirok.douknowdey;

import io.netty.buffer.ByteBuf;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Tells clients that run this mod when they are in Astral, so client-side maps can stop
 * overwriting chunks they already know with the temporary empty chunks sent during flight.
 */
@EventBusSubscriber(modid = "douknowdey")
public final class AstralMap {
    private static final Map<ServerPlayer, Boolean> SENT = new WeakHashMap<>();
    private static volatile boolean active;

    private AstralMap() {}

    public static boolean active() {
        return active;
    }

    static void reset() {
        active = false;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(State.TYPE, State.CODEC, (state, context) -> active = state.active());
    }

    static void sync(ServerPlayer player) {
        boolean now = PlayerFlight.isActive(player);
        if (SENT.get(player) instanceof Boolean sent && sent == now) return;
        SENT.put(player, now);
        if (player.connection.hasChannel(State.TYPE)) player.connection.send(new State(now));
    }

    record State(boolean active) implements CustomPacketPayload {
        static final Type<State> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("douknowdey", "astral"));
        static final StreamCodec<ByteBuf, State> CODEC = ByteBufCodecs.BOOL.map(State::new, State::active);

        @Override
        public Type<State> type() {
            return TYPE;
        }
    }
}
