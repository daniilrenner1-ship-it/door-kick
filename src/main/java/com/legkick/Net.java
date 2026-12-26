package com.legkick;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class Net {
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(LegKick.ID, "main"), () -> "1", "1"::equals, "1"::equals);

    /** клиент -> сервер: я ударил */
    public record Kick() {}
    /** сервер -> клиенты: этот игрок ударил */
    public record Anim(int entityId) {}

    public static void register() {
        CHANNEL.registerMessage(0, Kick.class,
                (Kick m, FriendlyByteBuf buf) -> {},
                buf -> new Kick(),
                (m, ctx) -> {
                    ServerPlayer p = ctx.get().getSender();
                    ctx.get().enqueueWork(() -> { if (p != null) ServerKick.start(p); });
                    ctx.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(1, Anim.class,
                (Anim m, FriendlyByteBuf buf) -> buf.writeInt(m.entityId()),
                buf -> new Anim(buf.readInt()),
                (m, ctx) -> {
                    ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> ClientKick.start(m.entityId())));
                    ctx.get().setPacketHandled(true);
                });
    }

    public static void showKick(ServerPlayer p) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> p), new Anim(p.getId()));
    }
}
