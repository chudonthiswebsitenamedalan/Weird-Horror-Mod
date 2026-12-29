package com.weirdhorror.entity;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

public class KillerMushroom extends MonsterMob {
    public static final int EMERGE_TICKS = 60;
    private static final String[] ATTACKS = {"FungusAttackRightTentacle1", "FungusAttackLeftTentacle1",
            "FungusAttackFourTentacles", "FungusAttackRolling", "FungusAttackSpreadSpore"};
    private static final int[] LENGTHS = {20, 20, 20, 30, 33};
    private int attack;
    private int emergeLeft;
    private int chaseTicks;
    private int giveUpTicks;

    public KillerMushroom(EntityType<? extends KillerMushroom> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 26).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance d, MobSpawnType reason,
                                        SpawnGroupData data, CompoundTag tag) {
        emergeLeft = EMERGE_TICKS;   // every new mushroom grows out of the ground first
        playAction("FungusMimic", EMERGE_TICKS);
        return super.finalizeSpawn(level, d, reason, data, tag);
    }

    @Override
    protected boolean canMove() { return emergeLeft <= 0 && giveUpTicks <= 0; }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        if (emergeLeft > 0) {
            emergeLeft--;
            getNavigation().stop();
            if (emergeLeft % 4 == 0) {
                ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level().getBlockState(blockPosition().below())),
                        getX(), getY() + 0.1, getZ(), 12, 0.5, 0.1, 0.5, 0.05);
                playSound(SoundEvents.ROOTED_DIRT_BREAK, 1.0F, 0.7F);
            }
        }
        // loses the player after 25 seconds of chasing, then ignores them for a while
        if (giveUpTicks > 0) {
            giveUpTicks--;
            if (getTarget() instanceof Player) setTarget(null);
        } else if (getTarget() instanceof Player) {
            if (++chaseTicks > 500) { chaseTicks = 0; giveUpTicks = 300; setTarget(null); }
        } else {
            chaseTicks = 0;
        }
    }

    @Override
    protected int startAttack(LivingEntity target) {
        attack = random.nextInt(ATTACKS.length);
        playAction(ATTACKS[attack], LENGTHS[attack]);
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.6F);
        return LENGTHS[attack] / 2;
    }

    @Override
    protected void landAttack(LivingEntity target) {
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
        if (attack == 2) damage *= 1.6F;
        if (!target.hurt(damageSources().mobAttack(this), damage)) return;
        if (attack == 3) target.knockback(1.4, getX() - target.getX(), getZ() - target.getZ());
        if (attack == 4) {
            target.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
            ((ServerLevel) level()).sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, getX(), getY() + 1.5, getZ(), 80, 1.5, 0.8, 1.5, 0);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && !level().isClientSide && !busy()) playAction(random.nextBoolean() ? "FungusTakeDamage1" : "FungusTakeDamage2", 20);
        return hit;
    }

    @Override
    public String loopClip(boolean moving) { return moving ? "FungusWalk" : "FungusIdle"; }

    @Override
    public String deathClip() { return "FungusDown"; }

    @Override
    protected void tickDeath() {
        if (++deathTime >= 40 && !level().isClientSide) remove(RemovalReason.KILLED);
    }
}
