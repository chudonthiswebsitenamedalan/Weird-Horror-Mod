package com.weirdhorror.block;

import com.weirdhorror.StoryEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Destroying this is the only way to kill Mr.Rabbit. */
public class HeartBlock extends Block {
    public HeartBlock(Properties p) { super(p); }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (level instanceof ServerLevel server && !newState.is(this)) StoryEvents.defeat(server.getServer());
        super.onRemove(state, level, pos, newState, moving);
    }
}
