package com.weirdhorror.client;

import com.weirdhorror.WeirdHorror;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = WeirdHorror.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(WeirdHorror.MR_RABBIT.get(), c -> new MeshRenderer<>(c, "mr_rabbit", 0.5F));
        e.registerEntityRenderer(WeirdHorror.KILLER_MUSHROOM.get(), c -> new MeshRenderer<>(c, "killer_mushroom", 0.8F));
        e.registerEntityRenderer(WeirdHorror.SNOW_WORM.get(), c -> new MeshRenderer<>(c, "snow_worm", 1.2F));
    }

    @SubscribeEvent
    public static void overlays(RegisterGuiOverlaysEvent e) {
        e.registerAboveAll("hallucination", ClientEffects.OVERLAY);
    }
}
