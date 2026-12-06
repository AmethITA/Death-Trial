package it.amethita.deathtrial;

import java.util.Set;

import net.minecraft.ChatFormatting;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class DeathTrialEvents {
    private static final ResourceKey<Level> LAST_TRIAL = ResourceKey.create(
            Registries.DIMENSION, Identifier.fromNamespaceAndPath(DeathTrial.MOD_ID, "last_trial"));
    private static final String IN_TRIAL = "deathtrial_in_trial";
    private static final String FAILED = "deathtrial_failed";
    private static final String RETURN_DIMENSION = "deathtrial_return_dimension";
    private static final String RETURN_X = "deathtrial_return_x";
    private static final String RETURN_Y = "deathtrial_return_y";
    private static final String RETURN_Z = "deathtrial_return_z";
    private static final String RETURN_YAW = "deathtrial_return_yaw";
    private static final String RETURN_PITCH = "deathtrial_return_pitch";

    @SubscribeEvent
    public void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        if (player.level().dimension().equals(LAST_TRIAL)) {
            event.setCanceled(true);
            failTrial(player);
            return;
        }

        if (player.getPersistentData().getBoolean(FAILED).orElse(false)) {
            event.setCanceled(true);
            player.connection.disconnect(Component.literal("Questo mondo è bloccato: hai fallito l'Ultima Prova."));
            return;
        }

        ServerLevel trial = player.level().getServer().getLevel(LAST_TRIAL);
        if (trial == null) {
            DeathTrial.LOGGER.error("Dimensione deathtrial:last_trial non caricata. Controlla i file datapack della mod.");
            return;
        }

        event.setCanceled(true);
        var data = player.getPersistentData();
        data.putString(RETURN_DIMENSION, player.level().dimension().identifier().toString());
        data.putDouble(RETURN_X, player.getX());
        data.putDouble(RETURN_Y, player.getY());
        data.putDouble(RETURN_Z, player.getZ());
        data.putFloat(RETURN_YAW, player.getYRot());
        data.putFloat(RETURN_PITCH, player.getXRot());
        data.putBoolean(IN_TRIAL, true);

        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(5.0F);
        buildCourse(trial);
        player.teleportTo(trial, 1.5D, 65.0D, 0.5D, Set.of(), 0.0F, 0.0F, true);
        player.setDeltaMovement(Vec3.ZERO);
        player.sendSystemMessage(Component.literal("La tua prima morte ti ha condotto a The Last Trial. Completa il parkour per ottenere una seconda possibilità."));
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var data = player.getPersistentData();

        if (data.getBoolean(FAILED).orElse(false)) {
            player.connection.disconnect(Component.literal("Questo mondo è bloccato: hai fallito l'Ultima Prova."));
            return;
        }
        if (!data.getBoolean(IN_TRIAL).orElse(false)) return;

        if (!player.level().dimension().equals(LAST_TRIAL)) {
            ServerLevel trial = player.level().getServer().getLevel(LAST_TRIAL);
            if (trial != null) {
                player.teleportTo(trial, 1.5D, 65.0D, 0.5D, Set.of(), 0.0F, 0.0F, true);
                player.sendSystemMessage(Component.literal("Non puoi lasciare The Last Trial prima di averla completata."));
            }
            return;
        }

        if (player.getX() >= 53.0D && player.getY() >= 75.0D) completeTrial(player);
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getPersistentData().getBoolean(FAILED).orElse(false)) {
            player.connection.disconnect(Component.literal("Questo mondo è bloccato: hai fallito l'Ultima Prova."));
        }
    }

    @SubscribeEvent
    public void onBreak(BreakBlockEvent event) {
        if (event.getPlayer().level().dimension().equals(LAST_TRIAL)) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.level().dimension().equals(LAST_TRIAL)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && player.level().dimension().equals(LAST_TRIAL)) {
            event.setCanceled(true);
        }
    }

    private static void failTrial(ServerPlayer player) {
        player.getPersistentData().putBoolean(FAILED, true);
        player.getPersistentData().putBoolean(IN_TRIAL, false);
        player.connection.disconnect(Component.literal("Hai fallito l'Ultima Prova.").withStyle(ChatFormatting.DARK_RED));
    }

    private static void completeTrial(ServerPlayer player) {
        var data = player.getPersistentData();
        data.putBoolean(IN_TRIAL, false);
        Identifier dimensionId = Identifier.tryParse(data.getString(RETURN_DIMENSION).orElse(""));
        ServerLevel destination = dimensionId == null ? player.level().getServer().overworld()
                : player.level().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, dimensionId));
        if (destination == null) destination = player.level().getServer().overworld();

        double x = data.getDouble(RETURN_X).orElse(0.0D);
        double y = data.getDouble(RETURN_Y).orElse(0.0D);
        double z = data.getDouble(RETURN_Z).orElse(0.0D);
        float yaw = data.getFloat(RETURN_YAW).orElse(0.0F);
        float pitch = data.getFloat(RETURN_PITCH).orElse(0.0F);
        player.teleportTo(destination, x, y, z, Set.of(), yaw, pitch, true);
        player.setHealth(player.getMaxHealth());
        player.setDeltaMovement(Vec3.ZERO);
        player.sendSystemMessage(Component.literal("Hai superato l'Ultima Prova. Ti è stata concessa una seconda possibilità.").withStyle(ChatFormatting.DARK_RED));
    }

    private static void buildCourse(ServerLevel level) {
        // Marker persistente: evita di riscrivere tutte le piattaforme a ogni ingresso.
        BlockPos marker = new BlockPos(0, 63, 0);
        if (level.getBlockState(marker).is(Blocks.BEDROCK)) return;

        BlockState platform = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        BlockState goal = Blocks.GOLD_BLOCK.defaultBlockState();
        placePlatform(level, platform, 0, 64, 0, 3, 3);
        int[][] jumps = {
                {5, 65, 0, 2}, {10, 66, 2, 2}, {15, 67, -1, 2},
                {20, 69, 2, 1}, {25, 70, -2, 2}, {30, 72, 1, 1},
                {35, 73, -2, 1}, {40, 75, 1, 1}, {45, 77, -1, 1}
        };
        for (int[] jump : jumps) placePlatform(level, platform, jump[0], jump[1], jump[2], jump[3], jump[3]);
        placePlatform(level, goal, 52, 77, 0, 3, 3);
        level.setBlock(marker, Blocks.BEDROCK.defaultBlockState(), 3);
    }

    private static void placePlatform(ServerLevel level, BlockState state, int x, int y, int z, int width, int depth) {
        for (int dx = 0; dx < width; dx++) {
            for (int dz = 0; dz < depth; dz++) {
                level.setBlock(new BlockPos(x + dx, y, z + dz), state, 3);
            }
        }
    }
}
