package it.amethita.deathtrial;

import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DeathTrial.MOD_ID);

    public static final DeferredItem<ReturnTotemItem> RETURN_TOTEM = ITEMS.register(
            "return_totem",
            () -> new ReturnTotemItem(new Item.Properties().stacksTo(1))
    );

    private ModItems() {
    }
}
