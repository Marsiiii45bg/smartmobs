package com.example.smartmobs.mixin;

import net.minecraft.entity.CrossbowUser;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.AbstractPiglinEntity;
import net.minecraft.entity.mob.PiglinEntity;
import net.minecraft.entity.projectile.thrown.PotionEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.PotionUtil;
import net.minecraft.potion.Potions;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collections;

@Mixin(PiglinEntity.class)
public abstract class PiglinEntityMixin extends AbstractPiglinEntity {

    @Unique
    private int smartmobs$strafeTimer = 15;
    @Unique
    private int smartmobs$strafeDir = 1;

    protected PiglinEntityMixin(EntityType<? extends AbstractPiglinEntity> entityType, World world) {
        super(entityType, world);
    }

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void smartmobs$throwDebuffPotion(LivingEntity target, float pullProgress, CallbackInfo ci) {
        if (this.getWorld().isClient) return;

        if (this.random.nextFloat() < 0.05f) {
            PotionEntity potionEntity = new PotionEntity(this.getWorld(), this);
            ItemStack potionStack = new ItemStack(Items.SPLASH_POTION);

            if (this.random.nextBoolean()) {
                PotionUtil.setPotion(potionStack, Potions.WEAKNESS);
            } else {
                PotionUtil.setCustomPotionEffects(
                        potionStack,
                        Collections.singletonList(new StatusEffectInstance(StatusEffects.NAUSEA, 160, 0))
                );
            }

            potionEntity.setItem(potionStack);
            double dx = target.getX() - this.getX();
            double dy = target.getBodyY(0.3333333333333333) - potionEntity.getY();
            double dz = target.getZ() - this.getZ();
            double dist = Math.sqrt(dx * dx + dz * dz);

            potionEntity.setVelocity(dx, dy + dist * 0.2, dz, 0.85f, 8.0f);
            this.playSound(SoundEvents.ENTITY_SPLASH_POTION_THROW, 1.0f, 1.0f);
            this.getWorld().spawnEntity(potionEntity);

            if ((Object) this instanceof CrossbowUser crossbowUser) {
                crossbowUser.setCharging(false);
            }
            ci.cancel();
        }
    }

    @Inject(method = "mobTick", at = @At("TAIL"))
    private void smartmobs$meleeStrafe(CallbackInfo ci) {
        if (this.getWorld().isClient || !this.isAdult()) return;
        if (this.isHolding(Items.CROSSBOW)) return;

        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive() || !this.isOnGround()) return;

        double dx = target.getX() - this.getX();
        double dz = target.getZ() - this.getZ();
        double distSq = dx * dx + dz * dz;

        if (distSq > 4.0 && distSq < 121.0) {
            this.smartmobs$strafeTimer--;
            if (this.smartmobs$strafeTimer <= 0) {
                this.smartmobs$strafeTimer = 14 + this.random.nextInt(16);
                this.smartmobs$strafeDir = this.random.nextBoolean() ? 1 : -1;
            }

            double dist = Math.sqrt(distSq);
            double perpX = -dz / dist;
            double perpZ = dx / dist;

            this.addVelocity(perpX * 0.065 * this.smartmobs$strafeDir, 0.0, perpZ * 0.065 * this.smartmobs$strafeDir);
            this.velocityModified = true;
        }
    }
}
