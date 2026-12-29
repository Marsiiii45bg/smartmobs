package com.example.smartmobs.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ZombieEntity.class)
public abstract class ZombieEntityMixin extends HostileEntity {
    @Unique private boolean smartmobs$miner = false;
    @Unique private boolean smartmobs$builder = false;

    protected ZombieEntityMixin(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
    }

    @Inject(method = "initialize", at = @At("RETURN"))
    private void smartmobs$setupSmartZombie(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason spawnReason, @Nullable EntityData entityData, @Nullable NbtCompound entityNbt, CallbackInfoReturnable<EntityData> cir) {
        this.setCanPickUpLoot(true);
        long days = world.toServerWorld().getTimeOfDay() / 24000L;

        if (10 >= days) {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                if (slot.getType() == EquipmentSlot.Type.ARMOR) this.equipStack(slot, ItemStack.EMPTY);
            }
        } else if (days >= 21 && 35 >= days) {
            smartmobs$equipTierArmor(Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS);
        } else if (days >= 36) {
            smartmobs$equipTierArmor(Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS);
        }

        float roll = world.getRandom().nextFloat();
        if (0.005f > roll) {
            this.smartmobs$builder = true;
            this.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.COBBLESTONE, 64));
        } else if (0.02f > roll) {
            this.smartmobs$miner = true;
            this.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_PICKAXE));
        } else if (this.getMainHandStack().isEmpty() && 0.35f > world.getRandom().nextFloat()) {
            Item weapon = 0.65f > world.getRandom().nextFloat() ? Items.IRON_AXE : Items.IRON_SWORD;
            this.equipStack(EquipmentSlot.MAINHAND, new ItemStack(weapon));
        }
    }

    @Unique
    private void smartmobs$equipTierArmor(Item head, Item chest, Item legs, Item feet) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        Item[] items = {head, chest, legs, feet};
        for (int i = 0; 4 > i; i++) {
            this.equipStack(slots[i], 0.35f > this.getRandom().nextFloat() ? new ItemStack(items[i]) : ItemStack.EMPTY);
        }
    }

    @Inject(method = "tickMovement", at = @At("TAIL"))
    private void smartmobs$smartActions(CallbackInfo ci) {
        if (this.getWorld().isClient) return;
        this.setCanPickUpLoot(true);

        if (!(this.getTarget() instanceof PlayerEntity player)) return;

        if (this.getMaxHealth() * 0.3f > this.getHealth()) {
            this.getMoveControl().strafeTo(-0.6f, 0.0f);
            return;
        }

        if (this.smartmobs$miner && this.age % 25 == 0 && 16.0f > this.distanceTo(player)) {
            Direction dir = this.getHorizontalFacing();
            BlockPos front = this.getBlockPos().offset(dir);
            smartmobs$tryMine(front.up());
            smartmobs$tryMine(front);
        }

        if (this.smartmobs$builder && this.age % 20 == 0 && 20.0f > this.distanceTo(player)) {
            if (player.getY() > this.getY() + 1.2 && this.isOnGround()) {
                BlockPos feet = this.getBlockPos();
                if (this.getWorld().getBlockState(feet).isReplaceable()) {
                    this.jump();
                    this.getWorld().setBlockState(feet, Blocks.COBBLESTONE.getDefaultState());
                }
            } else {
                BlockPos bridge = this.getBlockPos().offset(this.getHorizontalFacing()).down();
                if (this.getWorld().getBlockState(bridge).isAir()) {
                    this.getWorld().setBlockState(bridge, Blocks.COBBLESTONE.getDefaultState());
                }
            }
        }
    }

    @Unique
    private void smartmobs$tryMine(BlockPos pos) {
        BlockState state = this.getWorld().getBlockState(pos);
        float hardness = state.getHardness(this.getWorld(), pos);
        if (state.isAir() || 0 > hardness || hardness > 25.0f) return;
        String id = Registries.BLOCK.getId(state.getBlock()).getPath();
        if (id.contains("_ore") || state.isOf(Blocks.ANCIENT_DEBRIS)) return;
        this.getWorld().breakBlock(pos, true, this);
    }
}