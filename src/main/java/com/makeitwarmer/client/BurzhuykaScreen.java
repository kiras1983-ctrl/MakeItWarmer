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
    private static final ResourceLocation GUI_SPRITES = new ResourceLocation(MakeItWarmerMod.MODID, "textures/gui/burzhuyka_gui_sprites.png");

    // Точные координаты рамки поддувала на фоне (x=17..39, y=26..61 -> 22x35)
    private static final int DAMPER_X = 17;
    private static final int DAMPER_Y = 26;
    private static final int DAMPER_W = 22;
    private static final int DAMPER_H = 35;

    // Точные координаты шкалы прогрева (x=130..142, y=18..65 -> 12x47)
    private static final int HEAT_X = 130;
    private static final int HEAT_Y = 18;
    private static final int HEAT_W = 12;
    private static final int HEAT_H = 47;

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

        int relX = mouseX - this.leftPos;
        int relY = mouseY - this.topPos;

        if (relX >= DAMPER_X && relX < DAMPER_X + DAMPER_W && relY >= DAMPER_Y && relY < DAMPER_Y + DAMPER_H) {
            int damper = this.menu.getDamperState();
            guiGraphics.renderComponentTooltip(this.font, List.of(
                    Component.translatable("gui.makeitwarmer.damper." + damper),
                    Component.translatable("gui.makeitwarmer.damper.hint").withStyle(ChatFormatting.GRAY)
            ), mouseX, mouseY);
        }

        if (relX >= HEAT_X && relX < HEAT_X + HEAT_W && relY >= HEAT_Y && relY < HEAT_Y + HEAT_H) {
            guiGraphics.renderTooltip(this.font,
                    Component.translatable("gui.makeitwarmer.heat", this.menu.getHeatPercent()),
                    mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.enableBlend();
        ResourceLocation bg = this.menu.isLit() ? GUI_LIT : GUI_UNLIT;
        guiGraphics.blit(bg, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight, 256, 256);

        // Отрисовка 1 из 3 состояний заслонки из атласа 128x128 (шаг X = 24, размер 22x35)
        int damper = Math.max(0, Math.min(2, this.menu.getDamperState()));
        guiGraphics.blit(GUI_SPRITES,
                this.leftPos + DAMPER_X,
                this.topPos + DAMPER_Y,
                damper * 24,
                0,
                DAMPER_W,
                DAMPER_H,
                128,
                128);

        // Отрисовка столбика прогрева (в атласе 128x128 лежит на u=73, v=0, размер 12x47)
        int heat = Math.max(0, Math.min(100, this.menu.getHeatPercent()));
        int filledHeight = Math.round((heat / 100.0F) * HEAT_H);
        if (filledHeight > 0) {
            int offset = HEAT_H - filledHeight;
            guiGraphics.blit(GUI_SPRITES,
                    this.leftPos + HEAT_X,
                    this.topPos + HEAT_Y + offset,
                    73,
                    offset,
                    HEAT_W,
                    filledHeight,
                    128,
                    128);
        }
        RenderSystem.disableBlend();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            double relX = mouseX - this.leftPos;
            double relY = mouseY - this.topPos;
            if (relX >= DAMPER_X && relX < DAMPER_X + DAMPER_W && relY >= DAMPER_Y && relY < DAMPER_Y + DAMPER_H) {
                if (this.minecraft != null) {
                    this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                }
                ModNetwork.sendCycleDamper(this.menu.getBlockPos());
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
