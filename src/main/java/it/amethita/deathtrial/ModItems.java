package it.amethita.deathtrial;

import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DeathTrial.MOD_ID);

    // registerItem assegna automaticamente il ResourceKey nelle Item.Properties.
    // In Minecraft 26.3 ogni Item deve avere il proprio ID prima di essere costruito.
    public static final DeferredItem<ReturnTotemItem> RETURN_TOTEM = ITEMS.registerItem(
            "return_totem",
            ReturnTotemItem::new,
            properties -> properties.stacksTo(1)
    );

    private ModItems() {
    }
}
