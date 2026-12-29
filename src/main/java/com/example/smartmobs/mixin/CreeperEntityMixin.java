package com.example.smartmobs.mixin;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CreeperEntity.class)
public abstract class CreeperEntityMixin extends HostileEntity {
    protected CreeperEntityMixin(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void smartmobs$hideWhenLookedAt(CallbackInfo ci) {
        if (this.getWorld().isClient || !(this.getTarget() instanceof PlayerEntity player)) return;
        if (this.distanceTo(player) < 4.5f) return;

        Vec3d playerLook = player.getRotationVec(1.0F).normalize();
        Vec3d toCreeper = this.getPos().subtract(player.getPos()).normalize();
        if (playerLook.dotProduct(toCreeper) > 0.78 && this.age % 10 == 0) {
            Vec3d side = new Vec3d(-toCreeper.z, 0, toCreeper.x).multiply(this.getRandom().nextBoolean() ? 5.0 : -5.0);
            BlockPos hidePos = BlockPos.ofFloored(this.getPos().add(side).add(toCreeper.multiply(3.0)));
            this.getNavigation().startMovingTo(hidePos.getX(), hidePos.getY(), hidePos.getZ(), 1.25);
        }
    }
}