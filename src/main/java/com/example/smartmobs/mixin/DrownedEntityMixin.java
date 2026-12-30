package com.example.smartmobs.mixin;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.DrownedEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DrownedEntity.class)
public abstract class DrownedEntityMixin extends ZombieEntity {

    @Unique
    private int smartmobs$dashCooldown = 100;
    @Unique
    private int smartmobs$pullCooldown = 0;

    public DrownedEntityMixin(EntityType<? extends ZombieEntity> entityType, World world) {
        super(entityType, world);
    }

    @Inject(method = "travel", at = @At("TAIL"))
    private void smartmobs$waterDashAndPull(Vec3d movementInput, CallbackInfo ci) {
        if (this.getWorld().isClient) return;

        if (this.smartmobs$dashCooldown > 0) {
            this.smartmobs$dashCooldown--;
        }
        if (this.smartmobs$pullCooldown > 0) {
            this.smartmobs$pullCooldown--;
        }

        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) return;

        if (this.isTouchingWater() && this.smartmobs$dashCooldown <= 0 && this.canSee(target)) {
            double distSq = this.squaredDistanceTo(target);
            if (distSq >= 9.0 && distSq <= 256.0) {
                Vec3d dir = target.getEyePos().subtract(this.getPos()).normalize();
                this.setVelocity(dir.multiply(1.35));
                this.velocityModified = true;
                this.playSound(SoundEvents.ITEM_TRIDENT_RIPTIDE_1, 1.0f, 1.1f);
                this.smartmobs$dashCooldown = 100 + this.random.nextInt(201);
            }
        }

        if (target instanceof PlayerEntity player
                && player.isTouchingWater()
                && player.hurtTime == 9
                && player.getAttacker() == (Object) this
                && this.smartmobs$pullCooldown <= 0) {
            this.smartmobs$pullCooldown = 15;
            if (this.random.nextFloat() < 0.15f) {
                player.addVelocity(0.0, -1.35, 0.0);
                player.velocityModified = true;
                player.playSound(SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 1.0f, 0.8f);
            }
        }
    }
}
