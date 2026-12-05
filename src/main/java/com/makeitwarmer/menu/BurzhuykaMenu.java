package com.makeitwarmer.menu;

import com.makeitwarmer.MakeItWarmerMod;
import com.makeitwarmer.block.BurzhuykaBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.items.SlotItemHandler;
import org.jetbrains.annotations.NotNull;

public class BurzhuykaMenu extends AbstractContainerMenu {
    public final BurzhuykaBlockEntity blockEntity;
    private final ContainerData data;

    public BurzhuykaMenu(int containerId, Inventory inv, FriendlyByteBuf extraData) {
        this(containerId, inv, getBlockEntity(inv, extraData), new SimpleContainerData(5));
    }

    public BurzhuykaMenu(int containerId, Inventory inv, BurzhuykaBlockEntity entity, ContainerData data) {
        super(MakeItWarmerMod.BURZHUYKA_MENU.get(), containerId);
        this.blockEntity = entity;
        this.data = data;

        // Слот топлива в топке (координаты с текстуры burzhuyka_gui_unlit: x=80, y=27)
        this.addSlot(new SlotItemHandler(entity.getItemHandler(), 0, 80, 27) {
            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return BurzhuykaBlockEntity.isValidWoodFuel(stack);
            }
        });

        // Инвентарь игрока (3 ряда по 9 слотов: x=8, y=84)
        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                this.addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }

        // Хотбар игрока (1 ряд по 9 слотов: x=8, y=142)
        for (int col = 0; col < 9; ++col) {
            this.addSlot(new Slot(inv, col, 8 + col * 18, 142));
        }

        this.addDataSlots(data);
    }

    private static BurzhuykaBlockEntity getBlockEntity(Inventory inv, FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        BlockEntity be = inv.player.level().getBlockEntity(pos);
        if (be instanceof BurzhuykaBlockEntity burzhuyka) {
            return burzhuyka;
        }
        throw new IllegalStateException("Expected BurzhuykaBlockEntity at " + pos);
    }

    public int getHeatPercent() {
        return Math.min(100, Math.max(0, data.get(0) / 10));
    }

    public int getDamperState() {
        return data.get(1);
    }

    public boolean isLit() {
        return data.get(2) == 1;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stackInSlot = slot.getItem();
            copy = stackInSlot.copy();

            if (index == 0) {
                if (!this.moveItemStackTo(stackInSlot, 1, 37, true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (BurzhuykaBlockEntity.isValidWoodFuel(stackInSlot)) {
                    if (!this.moveItemStackTo(stackInSlot, 0, 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (index < 28) {
                    if (!this.moveItemStackTo(stackInSlot, 28, 37, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (index < 37) {
                    if (!this.moveItemStackTo(stackInSlot, 1, 28, false)) {
                        return ItemStack.EMPTY;
                    }
                }
            }

            if (stackInSlot.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos()),
                player, blockEntity.getBlockState().getBlock());
    }
}
