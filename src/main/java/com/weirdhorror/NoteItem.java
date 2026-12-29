package com.weirdhorror;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class NoteItem extends Item {
    /** Change this if you add more note.weirdhorror.N lines to en_us.json. */
    public static final int COUNT = 5;

    public NoteItem(Properties p) { super(p); }

    public static ItemStack create(int number) {
        ItemStack stack = new ItemStack(WeirdHorror.NOTE.get());
        stack.getOrCreateTag().putInt("note", number);
        return stack;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            int n = stack.hasTag() ? stack.getTag().getInt("note") : 1;
            Network.openNote(sp, Math.max(1, n));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
