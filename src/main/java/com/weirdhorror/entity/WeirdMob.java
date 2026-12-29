package com.weirdhorror.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;

/** Shared animation handling and footprints. */
public abstract class WeirdMob extends PathfinderMob {
    /** "sequence:clipName", or empty when only idle / movement should play. */
    private static final EntityDataAccessor<String> ACTION = SynchedEntityData.defineId(WeirdMob.class, EntityDataSerializers.STRING);
    private int actionLeft;
    private int sequence;
    private BlockPos lastPrint = BlockPos.ZERO;

    // client only
    public String clientClip = "";
    public int clientClipStart;

    protected WeirdMob(EntityType<? extends PathfinderMob> type, Level level) { super(type, level); }

    public static <T extends Mob> boolean canSpawnHere(EntityType<T> type, ServerLevelAccessor level, MobSpawnType reason,
                                                       BlockPos pos, RandomSource random) {
        return level.getDifficulty() != Difficulty.PEACEFUL && Mob.checkMobSpawnRules(type, level, reason, pos, random);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ACTION, "");
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACTION.equals(key) && level().isClientSide) {
            String v = entityData.get(ACTION);
            clientClip = v.isEmpty() ? "" : v.substring(v.indexOf(':') + 1);
            clientClipStart = tickCount;
        }
    }

    public void playAction(String clip, int ticks) {
        entityData.set(ACTION, (++sequence) + ":" + clip);
        actionLeft = ticks;
    }

    public boolean busy() { return actionLeft > 0; }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && actionLeft > 0 && --actionLeft == 0) entityData.set(ACTION, "");
    }

    /** True once every time the mob has moved far enough for a new print. */
    protected boolean newPrintSpot(double spacing) {
        if (!onGround() || getDeltaMovement().horizontalDistanceSqr() < 0.001) return false;
        if (blockPosition().distSqr(lastPrint) < spacing * spacing) return false;
        lastPrint = blockPosition();
        return true;
    }

    public abstract String loopClip(boolean moving);

    public abstract String deathClip();

    @Override
    public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(2.0); }
}
