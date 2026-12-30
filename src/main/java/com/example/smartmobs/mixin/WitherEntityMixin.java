package com.example.smartmobs.mixin;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentLevelEntry;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.WitherSkeletonEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.EnchantedBookItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WitherEntity.class)
public abstract class WitherEntityMixin extends HostileEntity {
    @Unique private int smartmobs$quartersTriggered = 0;
    @Unique private int smartmobs$dashSeriesCooldown = 120;
    @Unique private int smartmobs$dashesRemaining = 0;
    @Unique private int smartmobs$dashStepTimer = 0;
    @Unique private int smartmobs$contactHitCooldown = 0;

    protected WitherEntityMixin(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
    }

    @Inject(method = "tickMovement", at = @At("TAIL"))
    private void smartmobs$witherBossBehavior(CallbackInfo ci) {
        if (this.getWorld().isClient || !this.isAlive()) return;

        if (this.smartmobs$contactHitCooldown > 0) {
            this.smartmobs$contactHitCooldown--;
        }

        PlayerEntity player = this.getWorld().getClosestPlayer(this, 65.0);
        if (player == null || player.isCreative() || player.isSpectator()) return;

        float maxHp = this.getMaxHealth();
        float hp = this.getHealth();

        // 1. Призыв 3 скелетов-иссушителей (по 2 сердца) за каждую потерянную 1/4 HP (75%, 50%, 25%)
        while (this.smartmobs$quartersTriggered < 3 && hp > 0 && hp <= maxHp * (1.0f - (this.smartmobs$quartersTriggered + 1) * 0.25f)) {
            this.smartmobs$quartersTriggered++;
            this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 1.4f, 1.3f);

            for (int i = 0; i < 3; i++) {
                WitherSkeletonEntity minion = EntityType.WITHER_SKELETON.create(this.getWorld());
                if (minion != null) {
                    EntityAttributeInstance minionHp = minion.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
                    if (minionHp != null) {
                        minionHp.setBaseValue(4.0);
                    }
                    minion.setHealth(4.0f);
                    minion.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
                    minion.refreshPositionAndAngles(
                        this.getX() + (this.getRandom().nextDouble() - 0.5) * 6.0,
                        player.getY() + 0.5,
                        this.getZ() + (this.getRandom().nextDouble() - 0.5) * 6.0,
                        this.getRandom().nextFloat() * 360.0f,
                        0.0f
                    );
                    minion.setTarget(player);
                    this.getWorld().spawnEntity(minion);
                }
            }
        }

        // 2. Серия быстрых рывков (как у Глаза Ктулху) после потери 50% HP
        if (hp <= maxHp * 0.5f) {
            if (this.smartmobs$dashesRemaining > 0) {
                this.smartmobs$dashStepTimer--;
                if (this.smartmobs$dashStepTimer <= 0) {
                    Vec3d dashDir = player.getPos().add(0.0, 1.0, 0.0).subtract(this.getPos()).normalize().multiply(1.85);
                    this.setVelocity(dashDir);
                    this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENTITY_WITHER_SHOOT, SoundCategory.HOSTILE, 2.0f, 0.55f);
                    this.smartmobs$dashesRemaining--;
                    this.smartmobs$dashStepTimer = 14;
                }

                if (this.smartmobs$contactHitCooldown == 0 && this.distanceTo(player) < 3.4f) {
                    player.damage(this.getDamageSources().mobAttack(this), 7.0f);
                    this.smartmobs$contactHitCooldown = 12;
                }
                return;
            } else {
                this.smartmobs$dashSeriesCooldown--;
                if (this.smartmobs$dashSeriesCooldown <= 0) {
                    this.smartmobs$dashesRemaining = 4;
                    this.smartmobs$dashStepTimer = 1;
                    this.smartmobs$dashSeriesCooldown = 140 + this.getRandom().nextInt(60);
                }
            }
        }

        // 3. Не даём Визеру тупо зависать высоко в небе — активно сближаем с игроком
        if (this.age % 10 == 0 && this.distanceTo(player) > 6.5f) {
            Vec3d chase = player.getPos().add(0.0, 2.2, 0.0).subtract(this.getPos()).normalize().multiply(0.55);
            this.setVelocity(this.getVelocity().multiply(0.5).add(chase));
        }
    }

    @Inject(method = "dropEquipment", at = @At("TAIL"))
    private void smartmobs$dropBonusEnchantedBook(DamageSource source, int lootingMultiplier, boolean allowDrops, CallbackInfo ci) {
        if (this.getWorld().isClient) return;

        int roll = this.getRandom().nextInt(4);
        Enchantment enchant;
        int level;

        if (roll == 0) {
            enchant = Enchantments.SHARPNESS;
            level = 6;
        } else if (roll == 1) {
            enchant = Enchantments.EFFICIENCY;
            level = 6;
        } else if (roll == 2) {
            enchant = Enchantments.UNBREAKING;
            level = 4;
        } else {
            enchant = Enchantments.PROTECTION;
            level = 5;
        }

        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        EnchantedBookItem.addEnchantment(book, new EnchantmentLevelEntry(enchant, level));
        this.dropStack(book);
    }
}
