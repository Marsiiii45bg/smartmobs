package com.example.smartmobs.mixin;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.boss.dragon.phase.PhaseManager;
import net.minecraft.entity.boss.dragon.phase.PhaseType;
import net.minecraft.entity.mob.EndermiteEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.DragonFireballEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EnderDragonEntity.class)
public abstract class EnderDragonEntityMixin extends MobEntity {
    @Shadow public abstract PhaseManager getPhaseManager();

    protected EnderDragonEntityMixin(EntityType<? extends MobEntity> entityType, World world) {
        super(entityType, world);
    }

    @Inject(method = "tickMovement", at = @At("TAIL"))
    private void smartmobs$aggressiveDragon(CallbackInfo ci) {
        if (this.getWorld().isClient) return;

        var current = this.getPhaseManager().getCurrent().getType();
        if ((current == PhaseType.SITTING_FLAMING || current == PhaseType.SITTING_SCANNING) && this.age % 30 == 0) {
            this.getPhaseManager().setPhase(PhaseType.CHARGING_PLAYER);
        }

        PlayerEntity player = this.getWorld().getClosestPlayer(this, 85.0);
        if (player == null || player.isCreative() || player.isSpectator()) return;

        if (this.age % 90 == 0) {
            this.getPhaseManager().setPhase(PhaseType.CHARGING_PLAYER);
            Vec3d lunge = player.getPos().subtract(this.getPos()).normalize().multiply(1.9);
            this.setVelocity(lunge);
        }

        if (this.age % 110 == 0) {
            int attack = this.getRandom().nextInt(3);
            if (attack == 0) {
                for (int i : new int[]{-1, 0, 1}) {
                    Vec3d dir = player.getEyePos().subtract(this.getPos()).normalize().rotateY(i * 0.18f);
                    DragonFireballEntity ball = new DragonFireballEntity(this.getWorld(), this, dir.x, dir.y, dir.z);
                    ball.refreshPositionAndAngles(this.getX(), this.getY() + 1.0, this.getZ(), 0, 0);
                    this.getWorld().spawnEntity(ball);
                }
            } else if (attack == 1) {
                LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(this.getWorld());
                if (bolt != null) {
                    bolt.refreshPositionAfterTeleport(player.getX() + (this.getRandom().nextDouble() - 0.5) * 4.0, player.getY(), player.getZ() + (this.getRandom().nextDouble() - 0.5) * 4.0);
                    this.getWorld().spawnEntity(bolt);
                }
            } else {
                for (int i = 0; 3 > i; i++) {
                    EndermiteEntity mite = EntityType.ENDERMITE.create(this.getWorld());
                    if (mite != null) {
                        mite.refreshPositionAfterTeleport(player.getX() + (this.getRandom().nextDouble() - 0.5) * 5.0, player.getY() + 1.0, player.getZ() + (this.getRandom().nextDouble() - 0.5) * 5.0);
                        this.getWorld().spawnEntity(mite);
                    }
                }
            }
        }
    }
}