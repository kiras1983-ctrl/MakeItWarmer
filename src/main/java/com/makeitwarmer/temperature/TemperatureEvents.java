package com.makeitwarmer.temperature;

import com.makeitwarmer.MakeItWarmerMod;
import com.makeitwarmer.network.ModNetwork;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MakeItWarmerMod.MODID)
public class TemperatureEvents {
    private static final String NBT_TEMP_KEY = "makeitwarmer_body_temp";

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.isCreative() || player.isSpectator()) return;

        if (player.tickCount % 10 != 0) return;

        float target = TemperatureCalculator.calculateTargetTemperature(player);
        float current = player.getPersistentData().getFloat(NBT_TEMP_KEY);

        current += (target - current) * 0.08F;
        player.getPersistentData().putFloat(NBT_TEMP_KEY, current);

        TemperatureLevel level = TemperatureLevel.fromTemperatureValue(current);
        ModNetwork.sendToPlayer(player, current, level.getId());

        ServerLevel serverLevel = player.serverLevel();
        if (level == TemperatureLevel.COOL || level == TemperatureLevel.COLD) {
            if (player.tickCount % 60 == 0) {
                Vec3 look = player.getLookAngle();
                double px = player.getX() + look.x * 0.35;
                double py = player.getEyeY() - 0.12;
                double pz = player.getZ() + look.z * 0.35;
                serverLevel.sendParticles(ParticleTypes.CLOUD, px, py, pz, 1, look.x * 0.04, -0.01, look.z * 0.04, 0.01);
            }
            if (level == TemperatureLevel.COLD) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0, true, false));
                player.causeFoodExhaustion(0.03F);
                if (current < -1.1F && player.tickCount % 60 == 0 && player.getHealth() > 1.0F) {
                    player.hurt(player.damageSources().freeze(), 1.0F);
                }
            }
        } else if (level == TemperatureLevel.HOT || level == TemperatureLevel.VERY_HOT) {
            if (player.tickCount % 40 == 0) {
                serverLevel.sendParticles(ParticleTypes.FALLING_WATER, player.getX(), player.getEyeY(), player.getZ(), 2, 0.25, 0.1, 0.25, 0.0);
            }
            if (level == TemperatureLevel.VERY_HOT) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0, true, false));
                player.causeFoodExhaustion(0.04F);
                if (current > 1.15F && player.tickCount % 60 == 0) {
                    player.hurt(player.damageSources().onFire(), 1.0F);
                }
            }
        }
    }
}
