package com.example.smartmobs.mixin;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.WitchEntity;
import net.minecraft.entity.raid.RaiderEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(WitchEntity.class)
public abstract class WitchEntityMixin extends RaiderEntity {
    protected WitchEntityMixin(EntityType<? extends RaiderEntity> entityType, World world) {
        super(entityType, world);
    }

    @Inject(method = "tickMovement", at = @At("TAIL"))
    private void smartmobs$buffNearbyMobs(CallbackInfo ci) {
        if (!this.getWorld().isClient && this.age % 80 == 0) {
            List<HostileEntity> allies = this.getWorld().getEntitiesByClass(
                HostileEntity.class,
                this.getBoundingBox().expand(10.0),
                mob -> mob != (Object) this && mob.isAlive()
            );
            if (!allies.isEmpty()) {
                for (HostileEntity ally : allies) {
                    ally.heal(4.0f);
                    ally.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 140, 0));
                    ally.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 140, 0));
                }
                this.getWorld().playSound(null, this.getBlockPos(), SoundEvents.ENTITY_WITCH_THROW, SoundCategory.HOSTILE, 1.0f, 1.1f);
            }
        }
    }
}