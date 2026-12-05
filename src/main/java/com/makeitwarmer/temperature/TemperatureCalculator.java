package com.makeitwarmer.temperature;

import com.makeitwarmer.block.BurzhuykaBlock;
import com.makeitwarmer.block.BurzhuykaBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class TemperatureCalculator {

    public static float calculateTargetTemperature(Player player) {
        Level level = player.level();
        BlockPos pos = player.blockPosition();

        if (level.dimension() == Level.NETHER) return 1.1F;
        if (level.dimension() == Level.END) return -0.75F;

        Holder<Biome> biomeHolder = level.getBiome(pos);
        Biome biome = biomeHolder.value();
        float baseBiomeTemp = biome.getBaseTemperature();

        float temp = (baseBiomeTemp - 0.75F) * 0.85F;

        long dayTime = level.getDayTime() % 24000L;
        boolean isNight = dayTime >= 13000L && dayTime <= 23000L;
        if (isNight) {
            if (baseBiomeTemp >= 1.5F) {
                temp -= 1.35F;
            } else {
                temp -= 0.28F;
            }
        }

        // Проверка: не суперплоский ли мир (чтобы Y=-60 на суперплоскости не считался глубокой пещерой)
        boolean isFlatWorld = (level instanceof ServerLevel serverLevel) && serverLevel.isFlat();
        int y = pos.getY();

        if (!isFlatWorld) {
            if (y > 95) {
                temp -= (y - 95) * 0.008F;
            } else if (y < 45 && !level.canSeeSky(pos)) {
                if (y < 0) {
                    temp = Math.max(temp, 0.45F + Math.abs(y) * 0.006F);
                } else {
                    temp = Math.min(temp, -0.35F);
                }
            }
        }

        if (player.isInWaterRainOrBubble()) {
            temp -= player.isInWater() ? 0.55F : 0.25F;
        }
        if (level.isRainingAt(pos) && biome.coldEnoughToSnow(pos)) {
            temp -= 0.35F;
        }

        temp += scanHeatSources(level, pos);

        return Math.max(-1.5F, Math.min(1.5F, temp));
    }

    private static float scanHeatSources(Level level, BlockPos center) {
        float heatBonus = 0.0F;
        int radius = 9;

        for (BlockPos checkPos : BlockPos.betweenClosed(
                center.offset(-radius, -3, -radius),
                center.offset(radius, 4, radius))) {

            double distSq = center.distSqr(checkPos);
            if (distSq > radius * radius) continue;

            BlockState state = level.getBlockState(checkPos);
            double dist = Math.sqrt(distSq);

            if (state.getBlock() instanceof BurzhuykaBlock) {
                BlockEntity be = level.getBlockEntity(checkPos);
                if (be instanceof BurzhuykaBlockEntity burzhuyka && burzhuyka.getHeatLevel() > 1.0F) {
                    float heatFactor = burzhuyka.getHeatLevel() / 100.0F;
                    float tierMult = burzhuyka.isWelded() ? 1.35F : 1.0F;
                    float damperMult = (state.getValue(BurzhuykaBlock.DAMPER) == 2) ? 1.4F : 1.0F;
                    float maxRange = (burzhuyka.isWelded() ? 9.0F : 6.5F) * damperMult;

                    if (dist <= maxRange) {
                        float falloff = (float) (1.0 - (dist / maxRange));
                        heatBonus += 0.95F * heatFactor * tierMult * damperMult * falloff;
                    }
                }
            } else if (state.is(Blocks.LAVA) && dist <= 5.0) {
                heatBonus += (float) (0.85F * (1.0 - dist / 5.0));
            } else if (state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT) && dist <= 5.0) {
                heatBonus += (float) (0.45F * (1.0 - dist / 5.0));
            }
        }
        return heatBonus;
    }
}
