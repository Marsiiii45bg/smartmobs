package com.example.smartmobs.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EndermanEntity.class)
public abstract class EndermanEntityMixin extends HostileEntity {
    protected EndermanEntityMixin(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
    }

    @Inject(method = "mobTick", at = @At("TAIL"))
    private void smartmobs$terrifyPlayer(CallbackInfo ci) {
        if (this.getWorld().isClient || !(this.getTarget() instanceof PlayerEntity player)) return;

        if (this.age % 20 == 0 && 18.0f > this.distanceTo(player)) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 60, 0));
        }
        if (this.age % 70 == 0 && 0.5f > this.getRandom().nextFloat()) {
            Vec3d look = player.getRotationVec(1.0F);
            double tx = player.getX() - look.x * 2.5;
            double tz = player.getZ() - look.z * 2.5;
            if (this.teleport(tx, player.getY(), tz, true)) {
                this.getWorld().playSound(null, player.getBlockPos(), SoundEvents.ENTITY_ENDERMAN_SCREAM, SoundCategory.HOSTILE, 1.5f, 0.6f);
            }
        }
    }

    @Override
    public boolean tryAttack(Entity target) {
        boolean hit = super.tryAttack(target);
        if (hit && target instanceof LivingEntity living) {
            living.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 60, 0));
            living.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 100, 0));
        }
        return hit;
    }
}