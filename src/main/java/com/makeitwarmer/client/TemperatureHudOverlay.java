package com.makeitwarmer.client;

import com.makeitwarmer.MakeItWarmerMod;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MakeItWarmerMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class TemperatureHudOverlay {

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAbove(VanillaGuiOverlay.EXPERIENCE_BAR.id(), "temperature_indicator", (gui, guiGraphics, partialTick, screenWidth, screenHeight) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.options.hideGui || mc.player.isCreative() || mc.player.isSpectator()) {
                return;
            }

            ResourceLocation icon = ClientTemperatureData.getLevel().getTexture();
            int x = (screenWidth / 2) - 8;
            int y = screenHeight - 40;

            RenderSystem.enableBlend();
            guiGraphics.blit(icon, x, y, 0, 0, 16, 16, 16, 16);
            RenderSystem.disableBlend();
        });
    }
}
