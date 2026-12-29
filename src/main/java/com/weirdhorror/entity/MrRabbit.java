package com.weirdhorror.entity;

import com.weirdhorror.Network;
import com.weirdhorror.StoryData;
import com.weirdhorror.WeirdHorror;
import com.weirdhorror.block.FootprintBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/** Cannot be hurt. Only the heart under the ground can end him. */
public class MrRabbit extends WeirdMob {
    private boolean fromStory;   // spawned by the story, not by an egg or command
    private boolean armed;       // stage 1: has the player been far enough away yet?
    private int age;
    private int dying;

    public MrRabbit(EntityType<? extends MrRabbit> type, Level level) {
        super(type, level);
        setMaxUpStep(1.1F);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 64).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance d, MobSpawnType reason,
                                        SpawnGroupData data, CompoundTag tag) {
        fromStory = reason == MobSpawnType.EVENT;
        armed = fromStory;
        return super.finalizeSpawn(level, d, reason, data, tag);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // only /kill and the void get through
        return source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount);
    }

    @Override
    public boolean isPushable() { return false; }

    @Override
    public boolean shouldBeSaved() { return !fromStory && super.shouldBeSaved(); }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        ServerLevel level = (ServerLevel) level();
        StoryData data = StoryData.get(level.getServer());

        if (data.defeated) {
            getNavigation().stop();
            if (dying == 0) playAction("dead", 120);
            if (++dying > 100) vanish(false);
            return;
        }
        age++;
        Player near = level.getNearestPlayer(this, 96);
        if (!(near instanceof ServerPlayer player) || player.isSpectator()) {
            if (fromStory && age > 200) discard();
            return;
        }
        getLookControl().setLookAt(player, 60, 40);
        double dist = distanceTo(player);
        int stage = data.stage();

        if (stage == 1) {
            getNavigation().stop();
            faceTowards(player);
            if (dist > 20) armed = true;
            if (armed && dist < 16) vanish(true);
            else if (fromStory && age > 20 * 60) vanish(true);
            return;
        }

        if (stage == 2 && touchingDoor()) { vanish(true); return; }
        if (tickCount % 10 == 0) getNavigation().moveTo(player, stage == 2 ? 0.55 : 1.35);
        if (newPrintSpot(1.5)) {
            FootprintBlock.stamp(level, blockPosition(), WeirdHorror.RABBIT_FOOTPRINT.get(), getDirection());
        }
        if (age > 40 && dist < 1.8 && !player.isCreative()) catchPlayer(player, stage);
        else if (age > 20 * 90 || (stage == 2 && age > 200 && getNavigation().isDone() && indoors(player))) vanish(true);
    }

    private void faceTowards(Player p) {
        float yaw = (float) (Math.atan2(p.getZ() - getZ(), p.getX() - getX()) * 180 / Math.PI) - 90F;
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    private boolean touchingDoor() {
        for (BlockPos p : BlockPos.betweenClosed(blockPosition().offset(-1, 0, -1), blockPosition().offset(1, 1, 1))) {
            if (level().getBlockState(p).is(BlockTags.DOORS)) return true;
        }
        return false;
    }

    /** A roof overhead and a door close by counts as being in a house. */
    private boolean indoors(Player player) {
        if (level().canSeeSky(player.blockPosition().above())) return false;
        for (BlockPos p : BlockPos.betweenClosed(player.blockPosition().offset(-8, -3, -8), player.blockPosition().offset(8, 3, 8))) {
            if (level().getBlockState(p).is(BlockTags.DOORS)) return true;
        }
        return false;
    }

    private void catchPlayer(ServerPlayer player, int stage) {
        if (stage == 2) {
            player.connection.send(new ClientboundSetTitlesAnimationPacket(5, 70, 20));
            player.connection.send(new ClientboundSetSubtitleTextPacket(
                    Component.translatable("message.weirdhorror.caught").withStyle(net.minecraft.ChatFormatting.DARK_RED)));
            player.connection.send(new ClientboundSetTitleTextPacket(Component.empty()));
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
        } else {
            Network.hallucinate(player, 30);
            player.hurt(damageSources().mobAttack(this), 10.0F);
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0));
        }
        player.playNotifySound(SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 1.0F, 0.7F);
        vanish(true);
    }

    private void vanish(boolean counts) {
        ServerLevel level = (ServerLevel) level();
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 30, 0.3, 0.6, 0.3, 0.01);
        if (counts) {
            FootprintBlock.stamp(level, blockPosition(), WeirdHorror.RABBIT_FOOTPRINT.get(), getDirection());
            if (fromStory) {
                StoryData data = StoryData.get(level.getServer());
                data.sightings++;
                data.setDirty();
            }
        }
        discard();
    }

    @Override
    public String loopClip(boolean moving) { return moving ? "walk" : "idle"; }

    @Override
    public String deathClip() { return "dead"; }

    @Override
    protected void tickDeath() {
        if (++deathTime >= 70 && !level().isClientSide) remove(RemovalReason.KILLED);
    }
}
