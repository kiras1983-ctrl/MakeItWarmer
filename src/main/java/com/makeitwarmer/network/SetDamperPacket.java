package com.makeitwarmer.network;

import com.makeitwarmer.block.BurzhuykaBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SetDamperPacket {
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

    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeByte(damper);
    }

    public void handle(Supplier<NetworkEvent.Context> ctxSup) {
        NetworkEvent.Context ctx = ctxSup.get();
        ctx.enqueueWork(() -> {
            ServerPlayer sender = ctx.getSender();
            if (sender == null) return;
            ServerLevel level = sender.serverLevel();
            if (!level.isLoaded(pos)) return;
            if (!(level.getBlockEntity(pos) instanceof BurzhuykaBlockEntity be)) return;
            if (sender.distanceToSqr(Vec3.atCenterOf(pos)) > 64.0D) return;

            be.setDamper(damper);
        });
        ctx.setPacketHandled(true);
    }
}
