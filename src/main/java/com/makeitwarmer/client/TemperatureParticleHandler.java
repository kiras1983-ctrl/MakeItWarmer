package com.makeitwarmer.client;

import com.makeitwarmer.MakeItWarmerMod;
import com.makeitwarmer.temperature.TemperatureLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MakeItWarmerMod.MODID, value = Dist.CLIENT)
public class TemperatureParticleHandler {
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.isPaused() || player.isCreative() || player.isSpectator()) return;

        TemperatureLevel level = ClientTemperatureData.getLevel();
        if ((level == TemperatureLevel.COOL || level == TemperatureLevel.COLD) && player.tickCount % 45 == 0) {
            Vec3 look = player.getLookAngle();
            Particle breath = mc.particleEngine.createParticle(
                    ParticleTypes.CLOUD,
                    player.getX() + look.x * 0.35, player.getEyeY() - 0.14, player.getZ() + look.z * 0.35,
                    look.x * 0.055, 0.015, look.z * 0.055
            );
            if (breath != null) {
                breath.scale(0.14F);
                breath.setLifetime(18);
            }
        } else if ((level == TemperatureLevel.HOT || level == TemperatureLevel.VERY_HOT) && player.tickCount % 30 == 0) {
            double angle = player.getRandom().nextDouble() * Math.PI * 2;
            Particle sweat = mc.particleEngine.createParticle(
                    ParticleTypes.DRIPPING_WATER,
                    player.getX() + Math.cos(angle) * 0.34, player.getEyeY() + 0.04, player.getZ() + Math.sin(angle) * 0.34,
                    0.0, -0.02, 0.0
            );
            if (sweat != null) {
                sweat.scale(0.45F);
            }
        }
    }
}
