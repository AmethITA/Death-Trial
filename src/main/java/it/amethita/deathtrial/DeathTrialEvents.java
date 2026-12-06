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
    private static final String STAGE = "deathtrial_stage";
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
            player.connection.disconnect(Component.translatable("deathtrial.message.world_locked"));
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
        data.putInt(STAGE, 0);

        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(5.0F);
        buildCourse(trial);
        player.teleportTo(trial, 1.5D, 65.0D, 0.5D, Set.of(), 0.0F, 0.0F, true);
        player.setDeltaMovement(Vec3.ZERO);
        player.sendSystemMessage(Component.translatable("deathtrial.message.entered"));
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var data = player.getPersistentData();

        if (data.getBoolean(FAILED).orElse(false)) {
            player.connection.disconnect(Component.translatable("deathtrial.message.world_locked"));
            return;
        }
        if (!data.getBoolean(IN_TRIAL).orElse(false)) return;

        if (!player.level().dimension().equals(LAST_TRIAL)) {
            ServerLevel trial = player.level().getServer().getLevel(LAST_TRIAL);
            if (trial != null) {
                player.teleportTo(trial, 1.5D, 65.0D, 0.5D, Set.of(), 0.0F, 0.0F, true);
                data.putInt(STAGE, 0);
                player.sendSystemMessage(Component.translatable("deathtrial.message.cannot_leave"));
            }
            return;
        }

        int stage = Math.min(10, Math.max(1, (int) (player.getX() / 24.0D) + 1));
        int previousStage = data.getInt(STAGE).orElse(0);
        if (stage != previousStage) {
            data.putInt(STAGE, stage);
            player.sendSystemMessage(Component.literal("Livello " + stage + "/10").withStyle(ChatFormatting.GOLD));
        }

        if (player.getX() >= 240.0D && player.getY() >= 66.0D) completeTrial(player);
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getPersistentData().getBoolean(FAILED).orElse(false)) {
            player.connection.disconnect(Component.translatable("deathtrial.message.world_locked"));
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
        player.connection.disconnect(Component.translatable("deathtrial.message.failed").withStyle(ChatFormatting.DARK_RED));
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
        player.sendSystemMessage(Component.translatable("deathtrial.message.victory").withStyle(ChatFormatting.DARK_RED));
    }

    private static void buildCourse(ServerLevel level) {
        // Nuovo marker versione 2: ricostruisce il percorso lungo senza creare altre dimensioni.
        BlockPos marker = new BlockPos(0, 62, 0);
        if (level.getBlockState(marker).is(Blocks.BEDROCK)) return;

        BlockState[] levelBlocks = {
                Blocks.WHITE_CONCRETE.defaultBlockState(),
                Blocks.ORANGE_CONCRETE.defaultBlockState(),
                Blocks.YELLOW_CONCRETE.defaultBlockState(),
                Blocks.LIME_CONCRETE.defaultBlockState(),
                Blocks.CYAN_CONCRETE.defaultBlockState(),
                Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState(),
                Blocks.BLUE_CONCRETE.defaultBlockState(),
                Blocks.PURPLE_CONCRETE.defaultBlockState(),
                Blocks.MAGENTA_CONCRETE.defaultBlockState(),
                Blocks.RED_CONCRETE.defaultBlockState()
        };
        int[] baseHeights = {64, 64, 65, 64, 65, 65, 66, 65, 66, 65};
        int[] heightPattern = {0, 0, 1, 0};

        // Dieci livelli nella stessa dimensione: piattaforme ampie e salti di soli due blocchi.
        for (int stage = 0; stage < 10; stage++) {
            int startX = stage * 24;
            for (int platform = 0; platform < 4; platform++) {
                int x = startX + platform * 6;
                int y = baseHeights[stage] + heightPattern[platform];
                placePlatform(level, levelBlocks[stage], x, y, -1, 4, 4);
            }
        }

        placePlatform(level, Blocks.GOLD_BLOCK.defaultBlockState(), 240, 65, -1, 6, 4);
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
