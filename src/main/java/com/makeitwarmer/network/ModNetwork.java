package com.makeitwarmer.network;

import com.makeitwarmer.MakeItWarmerMod;
import com.makeitwarmer.client.ClientTemperatureData;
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
                .encoder(SetDamperPacket::encode)
                .consumerMainThread(SetDamperPacket::handle)
                .add();
    }

    public static void sendToPlayer(ServerPlayer player, float tempValue, int levelId) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncTemperaturePacket(tempValue, levelId));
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
}
