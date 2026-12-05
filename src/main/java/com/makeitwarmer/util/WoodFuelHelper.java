package com.makeitwarmer.util;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class WoodFuelHelper {
    private WoodFuelHelper() {}

    public static boolean isWoodFuel(ItemStack stack) {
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
}
