package it.amethita.deathtrial.client;

import it.amethita.deathtrial.DeathTrial;
import it.amethita.deathtrial.ModItems;
import it.amethita.deathtrial.ReturnTotemActivationPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

@EventBusSubscriber(modid = DeathTrial.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ReturnTotemClient {
    private ReturnTotemClient() {
    }

    @SubscribeEvent
    public static void registerPayloadHandler(RegisterClientPayloadHandlersEvent event) {
        event.register(ReturnTotemActivationPayload.TYPE, (payload, context) ->
                Minecraft.getInstance().gameRenderer.displayItemActivation(
                        ModItems.RETURN_TOTEM.get().getDefaultInstance()
                )
        );
    }
}
