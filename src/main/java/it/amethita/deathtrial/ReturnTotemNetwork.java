package it.amethita.deathtrial;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class ReturnTotemNetwork {
    private ReturnTotemNetwork() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(ReturnTotemNetwork::registerPayloads);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(
                ReturnTotemActivationPayload.TYPE,
                ReturnTotemActivationPayload.STREAM_CODEC
        );
    }

    public static void sendActivation(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new ReturnTotemActivationPayload());
    }
}
