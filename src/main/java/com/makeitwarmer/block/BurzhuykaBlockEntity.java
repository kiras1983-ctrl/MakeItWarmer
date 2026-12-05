package com.makeitwarmer.block;

import com.makeitwarmer.MakeItWarmerMod;
import com.makeitwarmer.menu.BurzhuykaMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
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
import org.jetbrains.annotations.Nullable;

public class BurzhuykaBlockEntity extends BlockEntity implements Container, MenuProvider {
    private ItemStack fuelStack = ItemStack.EMPTY;
    private int burnTime = 0;
    private int burnDuration = 0;
    private int closedDamperTicks = 0;
    private float heatLevel = 0.0F;

    protected final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> Math.round(heatLevel);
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
                case 0 -> heatLevel = value;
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

    public void cycleDamper() {
        if (level == null) return;
        BlockState state = getBlockState();
        int nextDamper = (state.getValue(BurzhuykaBlock.DAMPER) + 1) % 3;
        level.setBlock(worldPosition, state.setValue(BurzhuykaBlock.DAMPER, nextDamper), 3);
        level.playSound(null, worldPosition, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.6F, 0.9F + nextDamper * 0.15F);
        setChanged();
    }

    public ItemStack getFuelStack() {
        return fuelStack;
    }

    public float getHeatLevel() {
        return heatLevel;
    }

    public boolean isWelded() {
        return getBlockState().getBlock() instanceof BurzhuykaBlock b && b.isWeldedTier();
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

            if (be.burnTime <= 0 && !be.fuelStack.isEmpty() && isValidWoodFuel(be.fuelStack)) {
                int baseBurn = ForgeHooks.getBurnTime(be.fuelStack, RecipeType.SMELTING);
                if (baseBurn <= 0) baseBurn = 300;
                if (welded) {
                    baseBurn = Math.round(baseBurn * 1.35F);
                }
                be.burnTime = baseBurn;
                be.burnDuration = baseBurn;
                be.fuelStack.shrink(1);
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
        return new BurzhuykaMenu(containerId, playerInventory, this, this.dataAccess, this.worldPosition);
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return fuelStack.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot == 0 ? fuelStack : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (slot != 0 || fuelStack.isEmpty()) return ItemStack.EMPTY;
        ItemStack split = fuelStack.split(amount);
        if (!split.isEmpty()) setChanged();
        return split;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        if (slot != 0) return ItemStack.EMPTY;
        ItemStack old = fuelStack;
        fuelStack = ItemStack.EMPTY;
        return old;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot == 0) {
            fuelStack = stack;
            if (stack.getCount() > getMaxStackSize()) {
                stack.setCount(getMaxStackSize());
            }
            setChanged();
        }
    }

    @Override
    public boolean stillValid(Player player) {
        if (this.level == null || this.level.getBlockEntity(this.worldPosition) != this) return false;
        return player.distanceToSqr(this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 0.5D, this.worldPosition.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void clearContent() {
        fuelStack = ItemStack.EMPTY;
        setChanged();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == 0 && isValidWoodFuel(stack);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Fuel", fuelStack.save(new CompoundTag()));
        tag.putInt("BurnTime", burnTime);
        tag.putInt("BurnDuration", burnDuration);
        tag.putInt("ClosedDamperTicks", closedDamperTicks);
        tag.putFloat("HeatLevel", heatLevel);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        fuelStack = ItemStack.of(tag.getCompound("Fuel"));
        burnTime = tag.getInt("BurnTime");
        burnDuration = tag.getInt("BurnDuration");
        closedDamperTicks = tag.getInt("ClosedDamperTicks");
        heatLevel = tag.getFloat("HeatLevel");
    }
}
