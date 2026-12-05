package com.makeitwarmer.client;

import com.makeitwarmer.MakeItWarmerMod;
import com.makeitwarmer.menu.BurzhuykaMenu;
import com.makeitwarmer.network.ModNetwork;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

public class BurzhuykaScreen extends AbstractContainerScreen<BurzhuykaMenu> {
    private static final ResourceLocation GUI_UNLIT = new ResourceLocation(MakeItWarmerMod.MODID, "textures/gui/burzhuyka_gui_unlit.png");
    private static final ResourceLocation GUI_LIT = new ResourceLocation(MakeItWarmerMod.MODID, "textures/gui/burzhuyka_gui_lit.png");
    private static final ResourceLocation SPRITES = new ResourceLocation(MakeItWarmerMod.MODID, "textures/gui/burzhuyka_gui_sprites.png");

    // Координаты области кнопки заслонки на фоне GUI
    private static final int DAMPER_X = 18;
    private static final int DAMPER_Y = 27;
    private static final int DAMPER_W = 22;
    private static final int DAMPER_H = 34;

    // Координаты шкалы термометра на фоне GUI
    private static final int THERM_X = 136;
    private static final int THERM_Y = 22;
    private static final int THERM_W = 8;
    private static final int THERM_H = 43;

    public BurzhuykaScreen(BurzhuykaMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 72;
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        int x = this.leftPos;
        int y = this.topPos;

        // 1. Фон GUI (горящий или потухший)
        ResourceLocation bg = this.menu.isLit() ? GUI_LIT : GUI_UNLIT;
        guiGraphics.blit(bg, x, y, 0, 0, this.imageWidth, this.imageHeight, 256, 256);

        // 2. Спрайт заслонки поддувала (damper 0, 1, 2 расположены на 0, 24, 48 в атласе 128x128)
        int damper = this.menu.getDamperState();
        int spriteU = damper * 24;
        guiGraphics.blit(SPRITES, x + DAMPER_X, y + DAMPER_Y, spriteU, 0, DAMPER_W, DAMPER_H, 128, 128);

        // 3. Вертикальная шкала прогрева корпуса (спрайт столбика на U=76, V=0 в атласе 128x128)
        int heatPercent = this.menu.getHeatPercent();
        if (heatPercent > 0) {
            int filledHeight = Math.round((heatPercent / 100.0F) * THERM_H);
            int offsetY = THERM_H - filledHeight;
            guiGraphics.blit(SPRITES,
                    x + THERM_X, y + THERM_Y + offsetY,
                    76, offsetY,
                    THERM_W, filledHeight,
                    128, 128);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isHovering(DAMPER_X, DAMPER_Y, DAMPER_W, DAMPER_H, mouseX, mouseY)) {
            ModNetwork.sendCycleDamper(this.menu.blockEntity.getBlockPos());
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);

        // Тултип при наведении на заслонку поддувала
        if (isHovering(DAMPER_X, DAMPER_Y, DAMPER_W, DAMPER_H, mouseX, mouseY)) {
            int damper = this.menu.getDamperState();
            Component damperName = Component.translatable("gui.makeitwarmer.damper." + damper);
            Component hint = Component.translatable("gui.makeitwarmer.damper.hint");
            guiGraphics.renderComponentTooltip(this.font, List.of(damperName, hint), mouseX, mouseY);
        }

        // Тултип при наведении на шкалу прогрева корпуса
        if (isHovering(THERM_X - 3, THERM_Y - 2, THERM_W + 6, THERM_H + 6, mouseX, mouseY)) {
            int heatPercent = this.menu.getHeatPercent();
            guiGraphics.renderTooltip(this.font, Component.translatable("gui.makeitwarmer.heat", heatPercent), mouseX, mouseY);
        }
    }
}
