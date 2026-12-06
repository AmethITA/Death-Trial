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
import net.neoforged.neoforge.event.entity.living.LivingUseTotemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class DeathTrialEvents {
    static final ResourceKey<Level> LAST_TRIAL = ResourceKey.create(
            Registries.DIMENSION, Identifier.fromNamespaceAndPath(DeathTrial.MOD_ID, "last_trial"));
    private static final String IN_TRIAL = "deathtrial_in_trial";
    private static final String FAILED = "deathtrial_failed";
    private static final String DEATH_COUNT = "deathtrial_death_count";
    private static final String STAGE = "deathtrial_stage";
    private static final String RETURN_DIMENSION = "deathtrial_return_dimension";
    private static final String RETURN_X = "deathtrial_return_x";
    private static final String RETURN_Y = "deathtrial_return_y";
    private static final String RETURN_Z = "deathtrial_return_z";
    private static final String RETURN_YAW = "deathtrial_return_yaw";
    private static final String RETURN_PITCH = "deathtrial_return_pitch";
    private static final String TOTEM_PENDING = "deathtrial_totem_pending";
    private static final String RETURN_TO_SPAWN_PENDING = "deathtrial_return_to_spawn_pending";
    private static final String RETURN_TOTEM_ANIMATION = "deathtrial_return_totem_animation";

    @SubscribeEvent
    public void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        var data = player.getPersistentData();
        if (data.getBoolean(FAILED).orElse(false)) {
            event.setCanceled(true);
            player.connection.disconnect(Component.translatable("deathtrial.message.world_locked"));
            return;
        }

        // Il mondo concede quattro occasioni: la quinta morte lo rende perduto.
        int deaths = data.getInt(DEATH_COUNT).orElse(0) + 1;
        data.putInt(DEATH_COUNT, deaths);
        if (deaths > 4) {
            event.setCanceled(true);
            failTrial(player);
            return;
        }

        boolean alreadyInTrial = player.level().dimension().equals(LAST_TRIAL);
        ServerLevel trial = player.level().getServer().getLevel(LAST_TRIAL);
        if (trial == null) {
            DeathTrial.LOGGER.error("Dimensione deathtrial:last_trial non caricata. Controlla i file datapack della mod.");
            return;
        }

        event.setCanceled(true);
        // Se muori durante il parkour, mantieni il punto di ritorno originale.
        if (!alreadyInTrial) {
            saveReturnPosition(player);
        }
        startTrial(player, trial, deaths);
    }

    @SubscribeEvent
    public void onTotemUse(LivingUseTotemEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        var data = player.getPersistentData();
        // Nella prova il Totem non può salvare il giocatore: la morte fa fallire la prova.
        if (player.level().dimension().equals(LAST_TRIAL) || data.getBoolean(IN_TRIAL).orElse(false)
                || data.getBoolean(FAILED).orElse(false)) {
            event.setCanceled(true);
            return;
        }

        // Il nostro Totem personalizzato salva il giocatore e lo riporta al suo
        // punto di respawn. Il Totem vanilla continua invece ad avviare l'Ultima Prova.
        if (event.getTotem().is(ModItems.RETURN_TOTEM.get())) {
            data.putBoolean(RETURN_TO_SPAWN_PENDING, true);
            return;
        }

        saveReturnPosition(player);
        data.putBoolean(RETURN_TOTEM_ANIMATION, true);
        data.putBoolean(TOTEM_PENDING, true);
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var data = player.getPersistentData();

        if (data.getBoolean(RETURN_TO_SPAWN_PENDING).orElse(false)) {
            data.putBoolean(RETURN_TO_SPAWN_PENDING, false);
            ReturnTotemItem.returnToSpawn(player);
            player.sendSystemMessage(Component.translatable("deathtrial.return_totem.used"));
            return;
        }

        if (data.getBoolean(TOTEM_PENDING).orElse(false)) {
            ServerLevel trial = player.level().getServer().getLevel(LAST_TRIAL);
            data.putBoolean(TOTEM_PENDING, false);
            if (trial != null) {
                startTrial(player, trial, data.getInt(DEATH_COUNT).orElse(1));
            } else {
                DeathTrial.LOGGER.error("Dimensione deathtrial:last_trial non caricata. Impossibile avviare la prova dopo il Totem.");
            }
            return;
        }

        if (data.getBoolean(FAILED).orElse(false)) {
            player.connection.disconnect(Component.translatable("deathtrial.message.world_locked"));
            return;
        }
        if (!data.getBoolean(IN_TRIAL).orElse(false)) return;

        if (!player.level().dimension().equals(LAST_TRIAL)) {
            ServerLevel trial = player.level().getServer().getLevel(LAST_TRIAL);
            if (trial != null) {
                player.teleportTo(trial, 0.5D, 65.0D, 0.5D, Set.of(), 0.0F, 0.0F, true);
                data.putInt(STAGE, 0);
                player.sendSystemMessage(Component.translatable("deathtrial.message.cannot_leave"));
            }
            return;
        }

        int currentStage = data.getInt(STAGE).orElse(1);
        int nextStage = currentStage + 1;
        if (nextStage <= 10) {
            int[] checkpoint = getPlatformPosition(nextStage * 12 - 1);
            if (isStandingOnPlatform(player, checkpoint)) {
                data.putInt(STAGE, nextStage);
                player.sendSystemMessage(Component.translatable("deathtrial.message.stage_progress", nextStage).withStyle(ChatFormatting.GOLD));
                if (nextStage == 10) completeTrial(player);
            }
        }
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

        // Riproduce l'evento visivo vanilla del Totem soltanto se la prova era iniziata
        // perché un Totem aveva appena salvato il giocatore dalla morte.
        if (data.getBoolean(RETURN_TOTEM_ANIMATION).orElse(false)) {
            destination.broadcastEntityEvent(player, (byte) 35);
            data.putBoolean(RETURN_TOTEM_ANIMATION, false);
        }

        player.sendSystemMessage(Component.translatable("deathtrial.message.victory").withStyle(ChatFormatting.DARK_RED));
    }

    private static void saveReturnPosition(ServerPlayer player) {
        var data = player.getPersistentData();
        data.putString(RETURN_DIMENSION, player.level().dimension().identifier().toString());
        data.putDouble(RETURN_X, player.getX());
        data.putDouble(RETURN_Y, player.getY());
        data.putDouble(RETURN_Z, player.getZ());
        data.putFloat(RETURN_YAW, player.getYRot());
        data.putFloat(RETURN_PITCH, player.getXRot());
    }

    private static void startTrial(ServerPlayer player, ServerLevel trial, int deathCount) {
        var data = player.getPersistentData();
        data.putBoolean(IN_TRIAL, true);
        data.putInt(STAGE, 0);

        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(5.0F);
        buildCourse(trial);
        player.teleportTo(trial, 0.5D, 65.0D, 0.5D, Set.of(), 0.0F, 0.0F, true);
        player.setDeltaMovement(Vec3.ZERO);
        player.sendSystemMessage(Component.translatable("deathtrial.message.opportunity_" + deathCount)
                .withStyle(ChatFormatting.YELLOW));
        player.sendSystemMessage(Component.translatable("deathtrial.message.stage_progress", 1).withStyle(ChatFormatting.GOLD));
    }

    private static void buildCourse(ServerLevel level) {
        // Marker versione 3: il nuovo percorso viene generato una sola volta
        // nella dimensione deathtrial:last_trial.
        BlockPos marker = new BlockPos(0, 60, 0);
        if (level.getBlockState(marker).is(Blocks.BEDROCK)) return;

        // Rimuove soltanto la vecchia corsia rettilinea della versione precedente.
        for (int x = 0; x <= 247; x++) {
            for (int y = 63; y <= 70; y++) {
                for (int z = -2; z <= 3; z++) {
                    level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }

        BlockState[] themes = {
                Blocks.STONE_BRICKS.defaultBlockState(),
                Blocks.MOSSY_STONE_BRICKS.defaultBlockState(),
                Blocks.DEEPSLATE_BRICKS.defaultBlockState(),
                Blocks.PRISMARINE_BRICKS.defaultBlockState(),
                Blocks.END_STONE_BRICKS.defaultBlockState(),
                Blocks.NETHER_BRICKS.defaultBlockState(),
                Blocks.QUARTZ_BLOCK.defaultBlockState(),
                Blocks.PURPUR_BLOCK.defaultBlockState(),
                Blocks.RED_NETHER_BRICKS.defaultBlockState(),
                Blocks.AMETHYST_BLOCK.defaultBlockState()
        };
        BlockState stageMarker = Blocks.GOLD_BLOCK.defaultBlockState();

        // 10 livelli da 12 salti ciascuno: 120 piattaforme 2x2.
        // Il percorso sale lentamente e gira attorno a un asse, come una torre a spirale.
        for (int index = 0; index < 120; index++) {
            int[] position = getPlatformPosition(index);
            int stage = index / 12;
            BlockState block = (index + 1) % 12 == 0 ? stageMarker : themes[stage];
            placePlatform(level, block, position[0], position[1], position[2], 2, 2);
        }

        level.setBlock(marker, Blocks.BEDROCK.defaultBlockState(), 3);
    }

    // Restituisce la posizione della piattaforma in una spirale quadrata.
    // Ogni piattaforma successiva è distante 3 blocchi: con piattaforme 2x2
    // rimane un solo blocco vuoto tra un salto e il successivo.
    private static int[] getPlatformPosition(int targetIndex) {
        int x = 0;
        int z = 0;
        int direction = 0;
        int runLength = 1;
        int stepsInRun = 0;
        int runsAtLength = 0;
        int[][] directions = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};

        for (int index = 0; index < targetIndex; index++) {
            x += directions[direction][0] * 3;
            z += directions[direction][1] * 3;
            stepsInRun++;
            if (stepsInRun == runLength) {
                direction = (direction + 1) % 4;
                stepsInRun = 0;
                runsAtLength++;
                if (runsAtLength == 2) {
                    runLength++;
                    runsAtLength = 0;
                }
            }
        }

        return new int[] {x, 64 + targetIndex / 3, z};
    }

    private static boolean isStandingOnPlatform(ServerPlayer player, int[] platform) {
        BlockPos feet = player.blockPosition();
        return feet.getX() >= platform[0] && feet.getX() < platform[0] + 2
                && feet.getZ() >= platform[2] && feet.getZ() < platform[2] + 2
                && feet.getY() >= platform[1] + 1 && feet.getY() <= platform[1] + 2;
    }

    private static void placePlatform(ServerLevel level, BlockState state, int x, int y, int z, int width, int depth) {
        for (int dx = 0; dx < width; dx++) {
            for (int dz = 0; dz < depth; dz++) {
                level.setBlock(new BlockPos(x + dx, y, z + dz), state, 3);
            }
        }
    }
}
