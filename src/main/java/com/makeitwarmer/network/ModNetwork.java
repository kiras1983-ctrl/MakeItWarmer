package com.makeitwarmer.network;

import com.makeitwarmer.MakeItWarmerMod;
import com.makeitwarmer.block.BurzhuykaBlockEntity;
import com.makeitwarmer.client.ClientTemperatureData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

public class ModNetwork {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MakeItWarmerMod.MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int packetId = 0;

    public static void register() {
        CHANNEL.messageBuilder(SyncTemperaturePacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SyncTemperaturePacket::new)
                .encoder(SyncTemperaturePacket::toBytes)
                .consumerMainThread(SyncTemperaturePacket::handle)
                .add();

        CHANNEL.messageBuilder(CycleDamperPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .decoder(CycleDamperPacket::new)
                .encoder(CycleDamperPacket::toBytes)
                .consumerMainThread(CycleDamperPacket::handle)
                .add();
    }

    public static void sendToPlayer(ServerPlayer player, float tempValue, int levelId) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncTemperaturePacket(tempValue, levelId));
    }

    public static void sendCycleDamper(BlockPos pos) {
        CHANNEL.sendToServer(new CycleDamperPacket(pos));
    }

    public static class SyncTemperaturePacket {
        private final float temperature;
        private final int levelId;

        public SyncTemperaturePacket(float temperature, int levelId) {
            this.temperature = temperature;
            this.levelId = levelId;
        }

        public SyncTemperaturePacket(FriendlyByteBuf buf) {
            this.temperature = buf.readFloat();
            this.levelId = buf.readInt();
        }

        public void toBytes(FriendlyByteBuf buf) {
            buf.writeFloat(temperature);
            buf.writeInt(levelId);
        }

        public void handle(Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> ClientTemperatureData.set(temperature, levelId));
            ctx.get().setPacketHandled(true);
        }
    }

    public static class CycleDamperPacket {
        private final BlockPos pos;

        public CycleDamperPacket(BlockPos pos) {
            this.pos = pos;
        }

        public CycleDamperPacket(FriendlyByteBuf buf) {
            this.pos = buf.readBlockPos();
        }

        public void toBytes(FriendlyByteBuf buf) {
            buf.writeBlockPos(pos);
        }

        public void handle(Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player != null && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0) {
                    BlockEntity be = player.level().getBlockEntity(pos);
                    if (be instanceof BurzhuykaBlockEntity burzhuyka) {
                        burzhuyka.cycleDamper();
                    }
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }
}
