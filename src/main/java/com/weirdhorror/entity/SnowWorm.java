package com.weirdhorror.entity;

import com.weirdhorror.WeirdHorror;
import com.weirdhorror.block.FootprintBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;

public class SnowWorm extends MonsterMob {
    private boolean roared;
    private int roarLeft;

    public SnowWorm(EntityType<? extends SnowWorm> type, Level level) {
        super(type, level);
        setMaxUpStep(1.1F);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 60).add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.ATTACK_DAMAGE, 7).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, false));
    }

    @Override
    protected double chaseSpeed() { return 1.45; }

    @Override
    protected boolean canMove() { return roarLeft <= 0; }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        if (getTarget() == null) {
            roared = false;
        } else if (!roared) {
            roared = true;
            roarLeft = 24;
            playAction("taunt", 24);
            playSound(SoundEvents.RAVAGER_ROAR, 2.0F, 0.7F);
        }
        if (roarLeft > 0) roarLeft--;
        if (newPrintSpot(1.5)) {
            FootprintBlock.stamp((ServerLevel) level(), blockPosition(), WeirdHorror.WORM_TRACK.get(), getDirection());
        }
    }

    @Override
    protected void onChase(LivingEntity target) {
        if (tickCount % 10 != 0) return;
        ServerLevel level = (ServerLevel) level();
        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return;
        // smash whatever parts of a house are between the worm and its prey
        Vec3 dir = new Vec3(target.getX() - getX(), 0, target.getZ() - getZ()).normalize();
        boolean broke = false;
        for (BlockPos p : BlockPos.betweenClosed(
                Mth.floor(getBoundingBox().minX + dir.x), Mth.floor(getY() + 0.1), Mth.floor(getBoundingBox().minZ + dir.z),
                Mth.floor(getBoundingBox().maxX + dir.x), Mth.floor(getBoundingBox().maxY), Mth.floor(getBoundingBox().maxZ + dir.z))) {
            if (isHouseBlock(level.getBlockState(p))) broke |= level.destroyBlock(p, true, this);
        }
        if (broke && !busy()) playAction("attack_02", 24);
    }

    private static boolean isHouseBlock(BlockState s) {
        return s.is(BlockTags.PLANKS) || s.is(BlockTags.LOGS) || s.is(BlockTags.DOORS) || s.is(BlockTags.WOODEN_STAIRS)
                || s.is(BlockTags.WOODEN_SLABS) || s.is(BlockTags.WOODEN_FENCES) || s.is(BlockTags.WOOL) || s.is(BlockTags.BEDS)
                || s.is(Tags.Blocks.GLASS) || s.is(Tags.Blocks.GLASS_PANES) || s.is(Tags.Blocks.COBBLESTONE)
                || s.is(Blocks.LADDER) || s.is(Blocks.TORCH) || s.is(Blocks.WALL_TORCH);
    }

    @Override
    protected int startAttack(LivingEntity target) {
        playAction(random.nextBoolean() ? "attack_01" : "attack_02", 24);
        playSound(SoundEvents.RAVAGER_ATTACK, 1.0F, 0.8F);
        return 12;
    }

    @Override
    protected void landAttack(LivingEntity target) {
        target.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && !level().isClientSide && !busy()) playAction(random.nextBoolean() ? "hit_01" : "hit_02", 14);
        return hit;
    }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.RAVAGER_AMBIENT; }

    @Override
    public String loopClip(boolean moving) {
        if (moving) return "crawl";
        return (tickCount / 100) % 3 == 2 ? "idle_01" : "idle";
    }

    @Override
    public String deathClip() { return "die"; }

    @Override
    protected void tickDeath() {
        if (++deathTime >= 50 && !level().isClientSide) remove(RemovalReason.KILLED);
    }
}
