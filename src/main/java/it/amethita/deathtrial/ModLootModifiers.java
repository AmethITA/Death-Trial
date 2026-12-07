package it.amethita.deathtrial;

import com.mojang.serialization.MapCodec;
import it.amethita.deathtrial.loot.RubinLootModifier;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModLootModifiers {
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, DeathTrial.MOD_ID);

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<RubinLootModifier>> RUBIN =
            LOOT_MODIFIERS.register("rubin", () -> RubinLootModifier.CODEC);

    private ModLootModifiers() {
    }
}
