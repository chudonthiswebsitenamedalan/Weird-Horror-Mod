package com.weirdhorror.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.weirdhorror.WeirdHorror;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public class ClientEffects {
    /** Replace this image to change what the hallucinations look like. */
    private static final ResourceLocation IMAGE = new ResourceLocation(WeirdHorror.ID, "textures/gui/hallucination.png");
    private static long until;
    private static float px, py;

    public static void hallucinate(int ticks) {
        until = System.currentTimeMillis() + ticks * 50L;
        px = (float) Math.random();
        py = (float) Math.random();
    }

    public static final IGuiOverlay OVERLAY = (gui, graphics, partial, width, height) -> {
        if (System.currentTimeMillis() > until) return;
        int size = (int) (height * 0.8F);
        int x = (int) (px * (width - size)), y = (int) (py * (height - size));
        x += (int) (Math.random() * 6) - 3;   // jitter
        RenderSystem.enableBlend();
        graphics.setColor(1.0F, 1.0F, 1.0F, 0.6F);
        graphics.blit(IMAGE, x, y, size, size, 0, 0, 512, 512, 512, 512);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    };

    public static void openNote(int number) {
        Minecraft.getInstance().setScreen(new BookViewScreen(new BookViewScreen.BookAccess() {
            @Override
            public int getPageCount() { return 1; }

            @Override
            public FormattedText getPageRaw(int page) { return Component.translatable("note.weirdhorror." + number); }
        }));
    }
}
