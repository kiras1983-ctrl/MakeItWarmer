package com.makeitwarmer.network;

import com.makeitwarmer.MakeItWarmerMod;
import com.makeitwarmer.block.BurzhuykaBlockEntity;
import com.makeitwarmer.client.ClientTemperatureData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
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

        CHANNEL.messageBuilder(SetDamperPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .decoder(SetDamperPacket::new)
                .encoder(SetDamperPacket::toBytes)
                .consumerMainThread(SetDamperPacket::handle)
                .add();
    }

    public static void sendToPlayer(ServerPlayer player, float tempValue, int levelId) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncTemperaturePacket(tempValue, levelId));
    }

    public static void sendSetDamper(BlockPos pos, int damper) {
        CHANNEL.sendToServer(new SetDamperPacket(pos, damper));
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

    public static class SetDamperPacket {
        private final BlockPos pos;
        private final int damper;

        public SetDamperPacket(BlockPos pos, int damper) {
            this.pos = pos;
            this.damper = Math.max(0, Math.min(2, damper));
        }

        public SetDamperPacket(FriendlyByteBuf buf) {
            this.pos = buf.readBlockPos();
            this.damper = buf.readByte() & 0xFF;
        }

        public void toBytes(FriendlyByteBuf buf) {
            buf.writeBlockPos(pos);
            buf.writeByte(damper);
        }

        public void handle(Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player != null && player.level().isLoaded(pos)) {
                    if (player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= 64.0D) {
                        if (player.level().getBlockEntity(pos) instanceof BurzhuykaBlockEntity be) {
                            be.setDamper(damper);
                        }
                    }
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }
}
