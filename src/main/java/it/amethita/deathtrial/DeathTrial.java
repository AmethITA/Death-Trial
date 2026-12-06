package it.amethita.deathtrial;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod(DeathTrial.MOD_ID)
public final class DeathTrial {
    public static final String MOD_ID = "deathtrial";
    public static final Logger LOGGER = LogUtils.getLogger();

    public DeathTrial(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.register(new DeathTrialEvents());
    }
}
