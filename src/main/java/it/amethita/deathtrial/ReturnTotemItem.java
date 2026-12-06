package it.amethita.deathtrial;

import java.util.Set;

import org.joml.Vector3f;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.Vec3;

public final class ReturnTotemItem extends Item {
    public ReturnTotemItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }

        // L'Ultima Prova non può essere aggirata usando questo oggetto.
        if (serverPlayer.level().dimension().equals(DeathTrialEvents.LAST_TRIAL)
                || serverPlayer.getPersistentData().getBoolean("deathtrial_in_trial").orElse(false)
                || serverPlayer.getPersistentData().getBoolean("deathtrial_failed").orElse(false)) {
            serverPlayer.sendSystemMessage(Component.translatable("deathtrial.return_totem.blocked"));
            return InteractionResult.FAIL;
        }

        var respawnConfig = serverPlayer.getRespawnConfig();
        ServerLevel destination;
        BlockPos spawnPos;
        float yaw;
        float pitch;

        if (respawnConfig != null) {
            LevelData.RespawnData respawnData = respawnConfig.respawnData();
            destination = serverPlayer.getServer().getLevel(respawnData.dimension());
            spawnPos = respawnData.pos();
            yaw = respawnData.yaw();
            pitch = respawnData.pitch();
            if (destination == null) {
                destination = serverPlayer.getServer().overworld();
                LevelData.RespawnData worldSpawn = destination.getRespawnData();
                spawnPos = worldSpawn.pos();
                yaw = worldSpawn.yaw();
                pitch = worldSpawn.pitch();
            }
        } else {
            destination = serverPlayer.getServer().overworld();
            LevelData.RespawnData worldSpawn = destination.getRespawnData();
            spawnPos = worldSpawn.pos();
            yaw = worldSpawn.yaw();
            pitch = worldSpawn.pitch();
        }

        // Teletrasporta appena sopra il blocco di spawn (letto o spawn del mondo).
        double x = spawnPos.getX() + 0.5D;
        double y = spawnPos.getY() + 1.0D;
        double z = spawnPos.getZ() + 0.5D;
        serverPlayer.teleportTo(destination, x, y, z, Set.of(), yaw, pitch, true);
        serverPlayer.setDeltaMovement(Vec3.ZERO);
        serverPlayer.fallDistance = 0.0F;

        // Animazione vanilla del Totem della Non-Morte e relativo suono.
        destination.broadcastEntityEvent(serverPlayer, (byte) 35);
        serverPlayer.playSound(SoundEvents.TOTEM_USE, 1.0F, 1.0F);

        // Esplosione di particelle rosse e nere attorno al punto di arrivo.
        DustParticleOptions redDust = new DustParticleOptions(new Vector3f(0.95F, 0.015F, 0.025F), 1.25F);
        DustParticleOptions blackDust = new DustParticleOptions(new Vector3f(0.015F, 0.015F, 0.02F), 1.35F);
        destination.sendParticles(redDust, x, y + 0.7D, z, 42, 0.65D, 0.9D, 0.65D, 0.08D);
        destination.sendParticles(blackDust, x, y + 0.7D, z, 34, 0.7D, 0.85D, 0.7D, 0.06D);

        if (!serverPlayer.getAbilities().instabuild) {
            stack.shrink(1);
        }
        serverPlayer.getCooldowns().addCooldown(this, 30);
        serverPlayer.sendSystemMessage(Component.translatable("deathtrial.return_totem.used"));
        return InteractionResult.SUCCESS;
    }
}
