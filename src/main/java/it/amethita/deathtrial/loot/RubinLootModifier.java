package it.amethita.deathtrial.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.amethita.deathtrial.ModItems;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

public final class RubinLootModifier extends LootModifier {
    public static final MapCodec<RubinLootModifier> CODEC = RecordCodecBuilder.mapCodec(instance ->
            codecStart(instance).apply(instance, RubinLootModifier::new));

    public RubinLootModifier(Optional<Holder<LootItemCondition>> conditions, int priority) {
        super(conditions, priority);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        // Structure chest loot tables use the "chests/" path, including modded structures.
        if (context.getQueriedLootTableId() == null
                || !context.getQueriedLootTableId().getPath().startsWith("chests/")) {
            return generatedLoot;
        }

        // Per chest: 1/200 chance of two Rubins, or 1/100 chance of one Rubin.
        int roll = context.getRandom().nextInt(200);
        if (roll == 0) {
            generatedLoot.add(new ItemStack(ModItems.RUBIN.get(), 2));
        } else if (roll == 1 || roll == 2) {
            generatedLoot.add(new ItemStack(ModItems.RUBIN.get()));
        }
        return generatedLoot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
