package com.makeitwarmer.block;

import com.makeitwarmer.MakeItWarmerMod;
import com.makeitwarmer.menu.BurzhuykaMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class BurzhuykaBlockEntity extends BlockEntity implements MenuProvider {
    private final ItemStackHandler itemHandler = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return isValidWoodFuel(stack);
        }
    };

    private LazyOptional<IItemHandler> lazyItemHandler = LazyOptional.empty();

    private int burnTime = 0;
    private int burnDuration = 0;
    private int closedDamperTicks = 0;
    private float heatLevel = 0.0F;

    protected final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> Math.round(heatLevel * 10.0F); // 0..1000
                case 1 -> getBlockState().getValue(BurzhuykaBlock.DAMPER);
                case 2 -> getBlockState().getValue(BurzhuykaBlock.LIT) ? 1 : 0;
                case 3 -> burnTime;
                case 4 -> burnDuration;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> heatLevel = value / 10.0F;
                case 3 -> burnTime = value;
                case 4 -> burnDuration = value;
            }
        }

        @Override
        public int getCount() {
            return 5;
        }
    };

    public BurzhuykaBlockEntity(BlockPos pos, BlockState state) {
        super(MakeItWarmerMod.BURZHUYKA_BE.get(), pos, state);
    }

    public static boolean isValidWoodFuel(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.is(Items.COAL) || stack.is(Items.COAL_BLOCK) || stack.is(Items.LAVA_BUCKET) || stack.is(Items.BLAZE_ROD)) {
            return false;
        }
        return stack.is(Items.CHARCOAL)
                || stack.is(Items.STICK)
                || stack.is(ItemTags.LOGS_THAT_BURN)
                || stack.is(ItemTags.PLANKS)
                || stack.is(ItemTags.WOODEN_SLABS)
                || stack.is(ItemTags.WOODEN_STAIRS)
                || stack.is(ItemTags.WOODEN_FENCES)
                || stack.is(ItemTags.SAPLINGS);
    }

    public ItemStackHandler getItemHandler() {
        return itemHandler;
    }

    public ContainerData getContainerData() {
        return data;
    }

    public ItemStack getFuelStack() {
        return itemHandler.getStackInSlot(0);
    }

    public float getHeatLevel() {
        return heatLevel;
    }

    public boolean isWelded() {
        return getBlockState().getBlock() instanceof BurzhuykaBlock b && b.isWeldedTier();
    }

    public void cycleDamper() {
        if (level == null || level.isClientSide) return;
        BlockState state = getBlockState();
        int nextDamper = (state.getValue(BurzhuykaBlock.DAMPER) + 1) % 3;
        level.setBlock(worldPosition, state.setValue(BurzhuykaBlock.DAMPER, nextDamper), 3);
        level.playSound(null, worldPosition, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.6F, 0.9F + nextDamper * 0.15F);
        setChanged();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BurzhuykaBlockEntity be) {
        boolean wasLit = state.getValue(BurzhuykaBlock.LIT);
        int damper = state.getValue(BurzhuykaBlock.DAMPER);
        boolean welded = be.isWelded();
        boolean dirty = false;

        if (damper == 0) {
            if (be.burnTime > 0) {
                be.closedDamperTicks++;
                if (be.closedDamperTicks >= 100) {
                    be.burnTime = 0;
                    be.closedDamperTicks = 0;
                    dirty = true;
                }
            }
        } else {
            be.closedDamperTicks = 0;

            if (be.burnTime > 0) {
                int consumeStep = (damper == 2 && level.getGameTime() % 4 == 0) ? 2 : 1;
                be.burnTime = Math.max(0, be.burnTime - consumeStep);
                dirty = true;
            }

            ItemStack fuel = be.itemHandler.getStackInSlot(0);
            if (be.burnTime <= 0 && !fuel.isEmpty() && isValidWoodFuel(fuel)) {
                int baseBurn = ForgeHooks.getBurnTime(fuel, RecipeType.SMELTING);
                if (baseBurn <= 0) baseBurn = 300;
                if (welded) {
                    baseBurn = Math.round(baseBurn * 1.35F);
                }
                be.burnTime = baseBurn;
                be.burnDuration = baseBurn;
                fuel.shrink(1);
                dirty = true;
            }
        }

        boolean isLitNow = be.burnTime > 0;

        if (isLitNow) {
            float heatGain = (damper == 2) ? 0.16F : 0.08F;
            if (be.heatLevel < 100.0F) {
                be.heatLevel = Math.min(100.0F, be.heatLevel + heatGain);
                dirty = true;
            }
        } else if (be.heatLevel > 0.0F) {
            float coolingRate = welded ? 0.015F : 0.035F;
            be.heatLevel = Math.max(0.0F, be.heatLevel - coolingRate);
            dirty = true;
        }

        if (wasLit != isLitNow) {
            level.setBlock(pos, state.setValue(BurzhuykaBlock.LIT, isLitNow), 3);
            dirty = true;
        }

        if (dirty) {
            be.setChanged();
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.makeitwarmer.burzhuyka");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new BurzhuykaMenu(containerId, playerInventory, this, this.data);
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            return lazyItemHandler.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        lazyItemHandler = LazyOptional.of(() -> itemHandler);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        lazyItemHandler.invalidate();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Inventory", itemHandler.serializeNBT());
        tag.putInt("BurnTime", burnTime);
        tag.putInt("BurnDuration", burnDuration);
        tag.putInt("ClosedDamperTicks", closedDamperTicks);
        tag.putFloat("HeatLevel", heatLevel);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("Inventory")) {
            itemHandler.deserializeNBT(tag.getCompound("Inventory"));
        }
        burnTime = tag.getInt("BurnTime");
        burnDuration = tag.getInt("BurnDuration");
        closedDamperTicks = tag.getInt("ClosedDamperTicks");
        heatLevel = tag.getFloat("HeatLevel");
    }
}
