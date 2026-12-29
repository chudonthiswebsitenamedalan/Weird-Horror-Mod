package com.weirdhorror;

import com.weirdhorror.client.ClientEffects;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public class Network {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(WeirdHorror.ID, "main"), () -> "1", "1"::equals, "1"::equals);

    public record Hallucinate(int ticks) {}
    public record OpenNote(int number) {}

    public static void register() {
        CHANNEL.registerMessage(0, Hallucinate.class,
                (m, b) -> b.writeVarInt(m.ticks()), (FriendlyByteBuf b) -> new Hallucinate(b.readVarInt()),
                (m, ctx) -> {
                    ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientEffects.hallucinate(m.ticks())));
                    ctx.get().setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(1, OpenNote.class,
                (m, b) -> b.writeVarInt(m.number()), (FriendlyByteBuf b) -> new OpenNote(b.readVarInt()),
                (m, ctx) -> {
                    ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientEffects.openNote(m.number())));
                    ctx.get().setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void hallucinate(ServerPlayer p, int ticks) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Hallucinate(ticks));
    }

    public static void openNote(ServerPlayer p, int number) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new OpenNote(number));
    }
}
