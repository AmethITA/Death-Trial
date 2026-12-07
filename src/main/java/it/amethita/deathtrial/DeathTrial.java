package it.amethita.deathtrial;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(DeathTrial.MOD_ID)
public final class DeathTrial {
    public static final String MOD_ID = "deathtrial";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> LAST_TRIAL_TAB =
            CREATIVE_TABS.register("last_trial", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.deathtrial.last_trial"))
                    .icon(() -> ModItems.RETURN_TOTEM.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.RETURN_TOTEM.get());
                        output.accept(ModItems.RUBIN.get());
                    })
                    .build());

    public DeathTrial(IEventBus modEventBus) {
        ModItems.ITEMS.register(modEventBus);
        ModLootModifiers.LOOT_MODIFIERS.register(modEventBus);
        ReturnTotemNetwork.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);
        NeoForge.EVENT_BUS.register(new DeathTrialEvents());
    }
}
