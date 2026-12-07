package it.amethita.deathtrial;

import java.util.List;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.DeathProtection;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DeathTrial.MOD_ID);

    // La componente Death Protection fa attivare il totem automaticamente
    // quando il giocatore subisce un colpo che lo ucciderebbe.
    public static final DeferredItem<ReturnTotemItem> RETURN_TOTEM = ITEMS.registerItem(
            "return_totem",
            ReturnTotemItem::new,
            properties -> properties
                    .stacksTo(1)
                    .component(DataComponents.DEATH_PROTECTION, new DeathProtection(List.of()))
    );

    public static final DeferredItem<Item> RUBIN = ITEMS.registerItem("rubin", Item::new);

    private ModItems() {
    }
}
