package it.amethita.deathtrial;

import com.mojang.logging.LogUtils;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(DeathTrial.MOD_ID)
public final class DeathTrial {
    public static final String MOD_ID = "deathtrial";
    public static final Logger LOGGER = LogUtils.getLogger();

    public DeathTrial(IEventBus modEventBus) {
        ModItems.ITEMS.register(modEventBus);
        modEventBus.addListener(DeathTrial::addCreative);
        NeoForge.EVENT_BUS.register(new DeathTrialEvents());
    }

    private static void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CreativeModeTabs.TOOLS_AND_UTILITIES)) {
            event.accept(ModItems.RETURN_TOTEM);
        }
    }
}
