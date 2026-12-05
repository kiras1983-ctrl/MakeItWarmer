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

        if ((level == TemperatureLevel.COOL || level == TemperatureLevel.COLD) && player.tickCount % 50 == 0) {
            Vec3 look = player.getLookAngle();
            double px = player.getX() + look.x * 0.35;
            double py = player.getEyeY() - 0.14;
            double pz = player.getZ() + look.z * 0.35;

            double vx = look.x * 0.045 + (player.getRandom().nextDouble() - 0.5) * 0.008;
            double vy = 0.012;
            double vz = look.z * 0.045 + (player.getRandom().nextDouble() - 0.5) * 0.008;

            Particle breath = mc.particleEngine.createParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, px, py, pz, vx, vy, vz);
            if (breath != null) {
                breath.scale(0.28F);
                breath.setAlpha(0.22F);
                breath.setLifetime(24);
            }
        }

        if ((level == TemperatureLevel.HOT || level == TemperatureLevel.VERY_HOT) && player.tickCount % 30 == 0) {
            double angle = player.getRandom().nextDouble() * Math.PI * 2;
            double px = player.getX() + Math.cos(angle) * 0.32;
            double py = player.getEyeY() + 0.05;
            double pz = player.getZ() + Math.sin(angle) * 0.32;

            Particle sweat = mc.particleEngine.createParticle(ParticleTypes.DRIPPING_WATER, px, py, pz, 0.0, -0.02, 0.0);
            if (sweat != null) {
                sweat.scale(0.55F);
                sweat.setAlpha(0.45F);
            }
        }
    }
}
