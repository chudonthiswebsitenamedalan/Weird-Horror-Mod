package com.weirdhorror;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.weirdhorror.entity.MrRabbit;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Spawns Mr.Rabbit, the notes and the heart, and provides the /weirdhorror command. */
public class StoryEvents {
    private final Map<UUID, Integer> rabbitCooldown = new HashMap<>();
    private int noteCooldown = 20 * 60;

    @SubscribeEvent
    public void serverTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        MinecraftServer server = e.getServer();
        if (server.getTickCount() % 20 != 0) return;
        StoryData data = StoryData.get(server);
        ServerLevel level = server.overworld();
        placeHeart(level, data);
        if (noteCooldown > 0) noteCooldown -= 20;

        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) continue;
            heartbeat(level, player, data);
            if (noteCooldown <= 0 && data.notesSpawned < NoteItem.COUNT && trySpawnNote(level, player, data)) {
                noteCooldown = 20 * 60 * 5;
            }
            if (!data.enabled || data.defeated) continue;
            // the first visit comes after 2 minutes, then every 2 to 5 minutes
            int left = rabbitCooldown.getOrDefault(player.getUUID(), 20 * 120) - 20;
            if (left <= 0) {
                boolean near = !level.getEntitiesOfClass(MrRabbit.class, player.getBoundingBox().inflate(80)).isEmpty();
                left = !near && spawnRabbit(level, player, data.stage()) ? 20 * (120 + level.random.nextInt(180)) : 20 * 10;
            }
            rabbitCooldown.put(player.getUUID(), left);
            if (data.stage() == 3 && level.random.nextInt(45) == 0) {
                Network.hallucinate(player, 8 + level.random.nextInt(20));
                player.playNotifySound(SoundEvents.ENDERMAN_STARE, SoundSource.HOSTILE, 0.5F, 0.6F);
            }
        }
    }

    /** Finds solid ground at this column near the given height, or null. */
    private static BlockPos ground(ServerLevel level, int x, int z) {
        if (!level.hasChunkAt(new BlockPos(x, 64, z))) return null;
        BlockPos p = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        return level.getFluidState(p.below()).isEmpty() && level.getBlockState(p).getCollisionShape(level, p).isEmpty() ? p : null;
    }

    public static boolean spawnRabbit(ServerLevel level, ServerPlayer player, int stage) {
        RandomSource r = level.random;
        for (int attempt = 0; attempt < 30; attempt++) {
            double min = stage == 1 ? 30 : 18;
            double dist = min + r.nextDouble() * 14;
            // stage 1 appears somewhere the player can see him, later stages from anywhere
            float yaw = stage == 1 ? player.getYRot() + (r.nextFloat() - 0.5F) * 90F : r.nextFloat() * 360F;
            int x = Mth.floor(player.getX() - Mth.sin(yaw * Mth.DEG_TO_RAD) * dist);
            int z = Mth.floor(player.getZ() + Mth.cos(yaw * Mth.DEG_TO_RAD) * dist);
            BlockPos p = ground(level, x, z);
            if (p == null || Math.abs(p.getY() - player.getY()) > 12) continue;
            MrRabbit rabbit = WeirdHorror.MR_RABBIT.get().create(level);
            if (rabbit == null) return false;
            Vec3 to = player.position();
            float face = (float) (Mth.atan2(to.z - z, to.x - x) * Mth.RAD_TO_DEG) - 90F;
            rabbit.moveTo(x + 0.5, p.getY(), z + 0.5, face, 0);
            rabbit.yBodyRot = rabbit.yHeadRot = face;
            if (!level.noCollision(rabbit)) continue;
            rabbit.finalizeSpawn(level, level.getCurrentDifficultyAt(p), MobSpawnType.EVENT, null, null);
            level.addFreshEntity(rabbit);
            return true;
        }
        return false;
    }

    private static boolean trySpawnNote(ServerLevel level, ServerPlayer player, StoryData data) {
        RandomSource r = level.random;
        boolean village = level.isVillage(player.blockPosition());
        if (!village && !level.getBiome(player.blockPosition()).is(BiomeTags.IS_FOREST)) return false;
        for (int i = 0; i < 10; i++) {
            int x = player.getBlockX() + r.nextInt(33) - 16, z = player.getBlockZ() + r.nextInt(33) - 16;
            BlockPos p = ground(level, x, z);
            if (p == null || p.distSqr(player.blockPosition()) < 64) continue;
            ItemEntity item = new ItemEntity(level, x + 0.5, p.getY() + 0.2, z + 0.5, NoteItem.create(data.notesSpawned + 1));
            item.setUnlimitedLifetime();
            item.setGlowingTag(true);
            level.addFreshEntity(item);
            data.notesSpawned++;
            data.setDirty();
            return true;
        }
        return false;
    }

    private static void placeHeart(ServerLevel level, StoryData data) {
        if (data.defeated) return;
        if (data.heartPos == null) {
            float a = level.random.nextFloat() * Mth.TWO_PI;
            int dist = 150 + level.random.nextInt(200);
            BlockPos spawn = level.getSharedSpawnPos();
            int y = Math.max(level.getMinBuildHeight() + 6, -20 + level.random.nextInt(30));
            data.heartPos = new BlockPos(spawn.getX() + (int) (Mth.cos(a) * dist), y, spawn.getZ() + (int) (Mth.sin(a) * dist));
            data.setDirty();
        }
        if (!data.heartPlaced && level.hasChunkAt(data.heartPos)) {
            // a small flesh-lined chamber with the heart in the middle
            for (BlockPos p : BlockPos.betweenClosed(data.heartPos.offset(-2, -1, -2), data.heartPos.offset(2, 2, 2))) {
                boolean shell = p.getY() == data.heartPos.getY() - 1;
                level.setBlock(p, shell ? Blocks.NETHER_WART_BLOCK.defaultBlockState() : Blocks.CAVE_AIR.defaultBlockState(), 2);
            }
            level.setBlock(data.heartPos, WeirdHorror.HEART.get().defaultBlockState(), 3);
            data.heartPlaced = true;
            data.setDirty();
        }
    }

    private static void heartbeat(ServerLevel level, ServerPlayer player, StoryData data) {
        if (data.defeated || data.heartPos == null) return;
        if (player.blockPosition().distSqr(data.heartPos) < 48 * 48) {
            player.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.0F, 1.0F);
        }
    }

    public static void defeat(MinecraftServer server) {
        StoryData data = StoryData.get(server);
        if (data.defeated) return;
        data.defeated = true;
        data.setDirty();
        server.getPlayerList().broadcastSystemMessage(Component.translatable("message.weirdhorror.defeated"), false);
    }

    @SubscribeEvent
    public void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("weirdhorror").requires(s -> s.hasPermission(2))
            .then(Commands.literal("stage")
                .then(Commands.literal("auto").executes(c -> setStage(c.getSource(), 0)))
                .then(Commands.argument("stage", IntegerArgumentType.integer(1, 3))
                        .executes(c -> setStage(c.getSource(), IntegerArgumentType.getInteger(c, "stage")))))
            .then(Commands.literal("rabbit")
                .then(Commands.literal("on").executes(c -> setEnabled(c.getSource(), true)))
                .then(Commands.literal("off").executes(c -> setEnabled(c.getSource(), false)))
                .then(Commands.literal("spawn").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    StoryData d = StoryData.get(p.server);
                    boolean ok = d.enabled && !d.defeated && spawnRabbit(p.serverLevel(), p, d.stage());
                    return reply(c.getSource(), ok ? "Mr.Rabbit is here." : "He could not appear (off, defeated or no room).");
                }))
                .then(Commands.literal("status").executes(c -> {
                    StoryData d = StoryData.get(c.getSource().getServer());
                    return reply(c.getSource(), "enabled=" + d.enabled + " defeated=" + d.defeated + " stage=" + d.stage()
                            + (d.forcedStage > 0 ? " (forced)" : "") + " sightings=" + d.sightings);
                }))
                .then(Commands.literal("reset").executes(c -> {
                    StoryData d = StoryData.get(c.getSource().getServer());
                    d.defeated = false; d.enabled = true; d.forcedStage = 0; d.sightings = 0;
                    d.notesSpawned = 0; d.heartPos = null; d.heartPlaced = false; d.setDirty();
                    return reply(c.getSource(), "Story reset.");
                })))
            .then(Commands.literal("heart").then(Commands.literal("locate").executes(c -> {
                StoryData d = StoryData.get(c.getSource().getServer());
                return reply(c.getSource(), d.heartPos == null ? "No heart yet." : "Heart: " + d.heartPos.toShortString());
            })))
            .then(Commands.literal("note").then(Commands.argument("number", IntegerArgumentType.integer(1, NoteItem.COUNT)).executes(c -> {
                c.getSource().getPlayerOrException().addItem(NoteItem.create(IntegerArgumentType.getInteger(c, "number")));
                return 1;
            }))));
    }

    private static int setStage(CommandSourceStack src, int stage) {
        StoryData d = StoryData.get(src.getServer());
        d.forcedStage = stage;
        d.setDirty();
        return reply(src, stage == 0 ? "Stage is automatic." : "Stage forced to " + stage + ".");
    }

    private static int setEnabled(CommandSourceStack src, boolean on) {
        StoryData d = StoryData.get(src.getServer());
        d.enabled = on;
        d.setDirty();
        if (!on) {
            for (ServerLevel level : src.getServer().getAllLevels()) {
                for (Entity en : level.getAllEntities()) if (en instanceof MrRabbit) en.discard();
            }
        }
        return reply(src, on ? "Mr.Rabbit can spawn." : "Mr.Rabbit will not spawn.");
    }

    private static int reply(CommandSourceStack src, String text) {
        src.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }
}
