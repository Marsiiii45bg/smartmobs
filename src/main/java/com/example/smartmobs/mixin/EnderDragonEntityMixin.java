package com.example.smartmobs.mixin;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.boss.dragon.phase.ChargingPlayerPhase;
import net.minecraft.entity.boss.dragon.phase.PhaseManager;
import net.minecraft.entity.boss.dragon.phase.PhaseType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.mob.EndermiteEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.DragonFireballEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EnderDragonEntity.class)
public abstract class EnderDragonEntityMixin extends MobEntity {
    @Shadow public abstract PhaseManager getPhaseManager();

    @Unique private int smartmobs$crystalsBroken = 0;
    @Unique private int smartmobs$chargeCooldown = 600;
    @Unique private int smartmobs$bonusHitCooldown = 0;

    protected EnderDragonEntityMixin(EntityType<? extends MobEntity> entityType, World world) {
        super(entityType, world);
    }

    @Inject(method = "crystalDestroyed", at = @At("TAIL"))
    private void smartmobs$onCrystalDestroyed(EndCrystalEntity crystal, BlockPos pos, DamageSource source, CallbackInfo ci) {
        if (this.getWorld().isClient) return;

        this.smartmobs$crystalsBroken++;

        // Удар молнии в разрушенный кристалл
        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(this.getWorld());
        if (bolt != null) {
            bolt.refreshPositionAfterTeleport(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            this.getWorld().spawnEntity(bolt);
        }

        // Мини-бафф: +15 HP к максимальному здоровью за каждый сломанный кристалл
        EntityAttributeInstance maxHealth = this.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(maxHealth.getBaseValue() + 15.0);
            this.heal(15.0f);
        }

        // Грозный рык и внеочередной таран
        this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.HOSTILE, 2.0f, 0.75f + (this.smartmobs$crystalsBroken * 0.03f));
        this.getPhaseManager().setPhase(PhaseType.CHARGING_PLAYER);

        PlayerEntity target = (source.getAttacker() instanceof PlayerEntity attacker)
            ? attacker
            : this.getWorld().getClosestPlayer(this, 85.0);

        if (target != null && !target.isCreative() && !target.isSpectator()) {
            if (this.getPhaseManager().getCurrent() instanceof ChargingPlayerPhase chargingPhase) {
                chargingPhase.setPathTarget(target.getPos().add(0.0, 1.0, 0.0));
            }

            // Призыв 3 эндермитов рядом с игроком только при разрушении кристалла
            this.getWorld().playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.HOSTILE, 1.3f, 0.8f);
            for (int i = 0; i < 3; i++) {
                EndermiteEntity mite = EntityType.ENDERMITE.create(this.getWorld());
                if (mite != null) {
                    mite.refreshPositionAfterTeleport(
                        target.getX() + (this.getRandom().nextDouble() - 0.5) * 5.0,
                        target.getY() + 1.0,
                        target.getZ() + (this.getRandom().nextDouble() - 0.5) * 5.0
                    );
                    this.getWorld().spawnEntity(mite);
                }
            }
        }
    }

    @Inject(method = "tickMovement", at = @At("TAIL"))
    private void smartmobs$aggressiveDragon(CallbackInfo ci) {
        if (this.getWorld().isClient) return;

        if (this.smartmobs$bonusHitCooldown > 0) {
            this.smartmobs$bonusHitCooldown--;
        }

        var currentPhase = this.getPhaseManager().getCurrent();
        var currentType = currentPhase.getType();

        // Меньше зависает по центру портала
        if ((currentType == PhaseType.SITTING_FLAMING || currentType == PhaseType.SITTING_SCANNING) && this.age % 30 == 0) {
            this.getPhaseManager().setPhase(PhaseType.CHARGING_PLAYER);
        }

        PlayerEntity player = this.getWorld().getClosestPlayer(this, 80.0);
        if (player == null || player.isCreative() || player.isSpectator()) return;

        // Ждём выхода с обсидиановой платформы на главный остров
        if (player.getPos().horizontalLength() > 70.0) return;

        // 1. Редкий таран каждые 25–50 секунд (500–1000 тиков)
        this.smartmobs$chargeCooldown--;
        if (this.smartmobs$chargeCooldown <= 0) {
            this.getPhaseManager().setPhase(PhaseType.CHARGING_PLAYER);
            currentPhase = this.getPhaseManager().getCurrent();
            this.smartmobs$chargeCooldown = 500 + this.getRandom().nextInt(501);
        }

        // Умеренное ускорение и ограниченный бонус к урону тарана (чтобы по дракону легко попадать)
        if (currentPhase instanceof ChargingPlayerPhase chargingPhase) {
            chargingPhase.setPathTarget(player.getPos().add(0.0, 1.0, 0.0));
            if (this.age % 10 == 0 && this.distanceTo(player) > 7.0f) {
                double speed = Math.min(1.45, 1.15 + (this.smartmobs$crystalsBroken * 0.035));
                Vec3d dash = player.getPos().subtract(this.getPos()).normalize().multiply(speed);
                this.setVelocity(dash);
            }
            if (this.smartmobs$crystalsBroken > 0 && this.smartmobs$bonusHitCooldown == 0 && this.distanceTo(player) < 4.5f) {
                float extraDamage = Math.min(4.0f, this.smartmobs$crystalsBroken * 0.4f);
                player.damage(this.getDamageSources().mobAttack(this), extraDamage);
                this.smartmobs$bonusHitCooldown = 30;
            }
        }

        // 2. Быстрый взрывной метеорит (шар гаста) раз в 9 секунд
        if (this.age % 180 == 0) {
            Vec3d dir = player.getEyePos().subtract(this.getPos()).normalize().multiply(2.5);
            FireballEntity meteor = new FireballEntity(this.getWorld(), this, dir.x, dir.y, dir.z, 2);
            meteor.refreshPositionAndAngles(this.getX(), this.getY() + 1.0, this.getZ(), 0, 0);
            this.getWorld().spawnEntity(meteor);
            this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENTITY_GHAST_SHOOT, SoundCategory.HOSTILE, 2.0f, 0.7f);
        }

        // 3. Кислотный залп раз в 12 секунд (количество шаров растёт от сломанных кристаллов)
        if (this.age % 240 == 0) {
            int volley = this.smartmobs$crystalsBroken >= 8 ? 3 : (this.smartmobs$crystalsBroken >= 4 ? 2 : 1);
            for (int i = 0; i < volley; i++) {
                float angle = (i - (volley - 1) / 2.0f) * 0.16f;
                Vec3d dir = player.getEyePos().subtract(this.getPos()).normalize().rotateY(angle);
                DragonFireballEntity ball = new DragonFireballEntity(this.getWorld(), this, dir.x, dir.y, dir.z);
                ball.refreshPositionAndAngles(this.getX(), this.getY() + 1.0, this.getZ(), 0, 0);
                this.getWorld().spawnEntity(ball);
            }
        }
    }
}
