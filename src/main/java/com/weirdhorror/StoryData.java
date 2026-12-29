package com.weirdhorror;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** World-wide story progress, saved with the world. */
public class StoryData extends SavedData {
    public boolean enabled = true;
    public boolean defeated = false;
    public int forcedStage = 0;   // 0 = automatic
    public int sightings = 0;
    public int notesSpawned = 0;
    public BlockPos heartPos = null;
    public boolean heartPlaced = false;

    public static StoryData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(StoryData::load, StoryData::new, "weirdhorror_story");
    }

    public int stage() {
        if (forcedStage > 0) return forcedStage;
        return sightings >= 6 ? 3 : sightings >= 3 ? 2 : 1;
    }

    private static StoryData load(CompoundTag t) {
        StoryData d = new StoryData();
        d.enabled = t.getBoolean("enabled");
        d.defeated = t.getBoolean("defeated");
        d.forcedStage = t.getInt("forced");
        d.sightings = t.getInt("sightings");
        d.notesSpawned = t.getInt("notes");
        if (t.contains("heart")) d.heartPos = BlockPos.of(t.getLong("heart"));
        d.heartPlaced = t.getBoolean("heartPlaced");
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        t.putBoolean("enabled", enabled);
        t.putBoolean("defeated", defeated);
        t.putInt("forced", forcedStage);
        t.putInt("sightings", sightings);
        t.putInt("notes", notesSpawned);
        if (heartPos != null) t.putLong("heart", heartPos.asLong());
        t.putBoolean("heartPlaced", heartPlaced);
        return t;
    }
}
