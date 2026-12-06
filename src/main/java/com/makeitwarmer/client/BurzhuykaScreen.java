package com.makeitwarmer.client;

import com.makeitwarmer.MakeItWarmerMod;
import com.makeitwarmer.menu.BurzhuykaMenu;
import com.makeitwarmer.network.ModNetwork;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

public class BurzhuykaScreen extends AbstractContainerScreen<BurzhuykaMenu> {
    private static final ResourceLocation GUI_UNLIT = new ResourceLocation(MakeItWarmerMod.MODID, "textures/gui/burzhuyka_gui_unlit.png");
    private static final ResourceLocation GUI_LIT = new ResourceLocation(MakeItWarmerMod.MODID, "textures/gui/burzhuyka_gui_lit.png");

    private static final int DAMPER_X = 17;
    private static final int DAMPER_Y = 26;
    private static final int DAMPER_W = 22;
    private static final int DAMPER_H = 35;

    private static final int HEAT_X = 132;
    private static final int HEAT_Y = 20;
    private static final int HEAT_W = 8;
    private static final int HEAT_H = 43;

    public BurzhuykaScreen(BurzhuykaMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);

        if (isHovering(DAMPER_X, DAMPER_Y, DAMPER_W, DAMPER_H, mouseX, mouseY)) {
            int damper = this.menu.getDamperState();
            guiGraphics.renderComponentTooltip(this.font, List.of(
                    Component.translatable("gui.makeitwarmer.damper." + damper),
                    Component.translatable("gui.makeitwarmer.damper.hint").withStyle(ChatFormatting.GRAY)
            ), mouseX, mouseY);
        }

        if (isHovering(HEAT_X, HEAT_Y, HEAT_W, HEAT_H, mouseX, mouseY)) {
            guiGraphics.renderTooltip(this.font,
                    Component.translatable("gui.makeitwarmer.heat", this.menu.getHeatPercent()),
                    mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        ResourceLocation bg = this.menu.isLit() ? GUI_LIT : GUI_UNLIT;
        guiGraphics.blit(bg, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        // Тонкая цветная полоска-индикатор поддувала: низ (0), середина (1), верх (2)
        int damper = Math.max(0, Math.min(2, this.menu.getDamperState()));
        int sliderY = switch (damper) {
            case 0 -> this.topPos + DAMPER_Y + DAMPER_H - 7;
            case 1 -> this.topPos + DAMPER_Y + (DAMPER_H / 2) - 1;
            default -> this.topPos + DAMPER_Y + 4;
        };
        int sliderColor = switch (damper) {
            case 0 -> 0xFF8B1A1A;
            case 1 -> 0xFFFF8C00;
            default -> 0xFFFFEA00;
        };
        guiGraphics.fill(
                this.leftPos + DAMPER_X + 5,
                sliderY,
                this.leftPos + DAMPER_X + DAMPER_W - 5,
                sliderY + 3,
                sliderColor
        );

        // Белая обводка при наведении курсора на регулятор поддувала
        if (isHovering(DAMPER_X, DAMPER_Y, DAMPER_W, DAMPER_H, mouseX, mouseY)) {
            int x1 = this.leftPos + DAMPER_X;
            int y1 = this.topPos + DAMPER_Y;
            int x2 = x1 + DAMPER_W;
            int y2 = y1 + DAMPER_H;
            int white = 0xFFFFFFFF;
            guiGraphics.fill(x1, y1, x2, y1 + 1, white);
            guiGraphics.fill(x1, y2 - 1, x2, y2, white);
            guiGraphics.fill(x1, y1, x1 + 1, y2, white);
            guiGraphics.fill(x2 - 1, y1, x2, y2, white);
        }

        // Термометр прогрева: градиент от оранжевого (#FFA500) к раскалённо-красному (#FF0000) снизу вверх
        int heat = Math.max(0, Math.min(100, this.menu.getHeatPercent()));
        int fillH = Math.round(HEAT_H * (heat / 100.0F));
        if (fillH > 0) {
            int baseX = this.leftPos + HEAT_X;
            int baseY = this.topPos + HEAT_Y + HEAT_H;
            for (int row = 0; row < fillH; row++) {
                float progress = (float) row / (float) HEAT_H;
                int r = 255;
                int g = Math.round(165 * (1.0F - progress));
                int color = 0xFF000000 | (r << 16) | (g << 8);
                guiGraphics.fill(baseX, baseY - row - 1, baseX + HEAT_W, baseY - row, color);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isHovering(DAMPER_X, DAMPER_Y, DAMPER_W, DAMPER_H, mouseX, mouseY)) {
            if (this.minecraft != null) {
                this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            }
            int nextDamper = (this.menu.getDamperState() + 1) % 3;
            ModNetwork.sendSetDamper(this.menu.getBlockPos(), nextDamper);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
