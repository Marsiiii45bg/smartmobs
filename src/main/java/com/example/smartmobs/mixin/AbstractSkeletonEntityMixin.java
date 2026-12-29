package com.example.smartmobs.mixin;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.AbstractSkeletonEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSkeletonEntity.class)
public abstract class AbstractSkeletonEntityMixin extends HostileEntity {
    @Shadow public abstract void updateAttackType();

    protected AbstractSkeletonEntityMixin(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
    }

    @Inject(method = "tickMovement", at = @At("TAIL"))
    private void smartmobs$tacticalCombat(CallbackInfo ci) {
        if (this.getWorld().isClient || !(this.getTarget() instanceof PlayerEntity player)) return;

        float dist = this.distanceTo(player);
        if (dist < 3.5f) {
            if (this.getMainHandStack().isOf(Items.BOW)) {
                this.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
                this.updateAttackType();
            }
        } else {
            if (this.getMainHandStack().isOf(Items.STONE_SWORD) && dist > 5.0f) {
                this.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                this.updateAttackType();
            }
            if (dist < 9.0f) {
                this.getMoveControl().strafeTo(-0.55f, 0.0f);
            }
        }
    }
}