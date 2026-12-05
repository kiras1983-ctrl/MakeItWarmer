package com.makeitwarmer.block;

import com.makeitwarmer.MakeItWarmerMod;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;

public class BurzhuykaBlockEntity extends BlockEntity {
    private ItemStack fuelStack = ItemStack.EMPTY;
    private int burnTime = 0;
    private int burnDuration = 0;
    private int closedDamperTicks = 0;
    private float heatLevel = 0.0F;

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

    public ItemStack insertFuel(ItemStack incoming) {
        if (!isValidWoodFuel(incoming)) return incoming;
        if (fuelStack.isEmpty()) {
            fuelStack = incoming;
            setChanged();
            return ItemStack.EMPTY;
        }
        if (ItemStack.isSameItemSameTags(fuelStack, incoming)) {
            int canAdd = Math.min(incoming.getCount(), fuelStack.getMaxStackSize() - fuelStack.getCount());
            if (canAdd > 0) {
                fuelStack.grow(canAdd);
                incoming.shrink(canAdd);
                setChanged();
            }
        }
        return incoming;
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
