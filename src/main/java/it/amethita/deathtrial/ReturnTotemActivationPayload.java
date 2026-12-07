package it.amethita.deathtrial;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record ReturnTotemActivationPayload() implements CustomPacketPayload {
    public static final Type<ReturnTotemActivationPayload> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(DeathTrial.MOD_ID, "return_totem_activation"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ReturnTotemActivationPayload> STREAM_CODEC =
            StreamCodec.unit(new ReturnTotemActivationPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
