package com.weirdhorror.entity;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.EnumSet;

/** A roaming creature that hunts, attacks with an animation and then lands the hit. */
public abstract class MonsterMob extends WeirdMob implements Enemy {
    private int hitDelay = -1;
    private int attackCooldown;

    protected MonsterMob(EntityType<? extends PathfinderMob> type, Level level) { super(type, level); }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new ChaseGoal());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** Starts an attack animation and returns how many ticks until it connects. */
    protected abstract int startAttack(LivingEntity target);

    protected abstract void landAttack(LivingEntity target);

    protected double chaseSpeed() { return 1.0; }

    protected boolean canMove() { return true; }

    /** Called while chasing, for extra behaviour. */
    protected void onChase(LivingEntity target) {}

    protected double reach(LivingEntity target) {
        return getBbWidth() / 2 + target.getBbWidth() / 2 + 1.3;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        if (attackCooldown > 0) attackCooldown--;
        if (hitDelay >= 0 && hitDelay-- == 0) {
            LivingEntity t = getTarget();
            if (t != null && t.isAlive() && isAlive() && distanceTo(t) <= reach(t) + 1.0) landAttack(t);
        }
    }

    @Override
    protected boolean shouldDespawnInPeaceful() { return true; }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.RAVAGER_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.RAVAGER_DEATH; }

    private class ChaseGoal extends Goal {
        private int repath;

        ChaseGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override
        public boolean canUse() { return getTarget() != null && getTarget().isAlive(); }

        @Override
        public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void stop() { getNavigation().stop(); }

        @Override
        public void tick() {
            LivingEntity t = getTarget();
            if (t == null) return;
            if (!canMove()) { getNavigation().stop(); return; }
            getLookControl().setLookAt(t, 30, 30);
            onChase(t);
            if (distanceTo(t) <= reach(t)) {
                getNavigation().stop();
                if (attackCooldown <= 0) {
                    hitDelay = startAttack(t);
                    attackCooldown = 35;
                }
            } else if (--repath <= 0) {
                repath = 10;
                boolean found = getNavigation().moveTo(t, chaseSpeed());
                // walls in the way: push straight at the target
                if (!found || horizontalCollision) getMoveControl().setWantedPosition(t.getX(), t.getY(), t.getZ(), chaseSpeed());
            }
        }
    }
}
