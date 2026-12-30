package com.example.smartmobs.mixin;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlazeEntity.class)
public abstract class BlazeEntityMixin extends HostileEntity {

    @Unique
    private int smartmobs$moveTimer = 15;
    @Unique
    private int smartmobs$strafeDir = 1;
    @Unique
    private int smartmobs$dodgeCooldown = 0;

    protected BlazeEntityMixin(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
    }

    @Inject(method = "mobTick", at = @At("TAIL"))
    private void smartmobs$unpredictableFlight(CallbackInfo ci) {
        if (this.getWorld().isClient) return;

        if (this.smartmobs$dodgeCooldown > 0) {
            this.smartmobs$dodgeCooldown--;
        }

        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) return;

        double dx = target.getX() - this.getX();
        double dz = target.getZ() - this.getZ();
        double horizDist = Math.sqrt(dx * dx + dz * dz);
        if (horizDist < 0.01) return;

        double perpX = -dz / horizDist;
        double perpZ = dx / horizDist;

        if (this.hurtTime == 9 && this.smartmobs$dodgeCooldown <= 0) {
            int dodgeSide = this.random.nextBoolean() ? 1 : -1;
            double verticalJump = this.random.nextBoolean() ? 0.35 : -0.15;
            this.addVelocity(perpX * 0.65 * dodgeSide, verticalJump, perpZ * 0.65 * dodgeSide);
            this.velocityModified = true;
            this.smartmobs$dodgeCooldown = 25;
            return;
        }

        this.smartmobs$moveTimer--;
        if (this.smartmobs$moveTimer <= 0) {
            this.smartmobs$moveTimer = 12 + this.random.nextInt(22);
            this.smartmobs$strafeDir = this.random.nextBoolean() ? 1 : -1;

            double sideImpulse = (0.22 + this.random.nextDouble() * 0.25) * this.smartmobs$strafeDir;
            double vertImpulse = (this.random.nextDouble() - 0.45) * 0.28;
            this.addVelocity(perpX * sideImpulse, vertImpulse, perpZ * sideImpulse);
            this.velocityModified = true;
        }
    }
}
