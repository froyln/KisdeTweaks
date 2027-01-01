package xyz.kisde.kisdetweaks.util;

import net.minecraft.crafting.CraftingManager;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.inventory.menu.InventoryMenu;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import java.util.Arrays;

public interface StoredCraftingRecipe {
    InventoryMenu PREVIEW_CONTAINER = new InventoryMenu() {
        @Override
        public boolean isValid(PlayerEntity player) {
            return false;
        }
    };

    ItemStack[] getRecipeItems();
    ItemStack getResult();

    default ItemStack[] getInventoryRecipeItems(World world) {
        ItemStack[] source = getRecipeItems();
        if (source.length != 9 || world == null || getResult().isEmpty()) return source;

        ItemStack[] packed = new ItemStack[4];
        Arrays.fill(packed, ItemStack.EMPTY);
        int count = 0;
        int left = 3, top = 3, right = 0, bottom = 0;
        for (int i = 0; i < source.length; i++) {
            if (source[i].isEmpty()) continue;
            if (count == packed.length) return source;
            packed[count++] = source[i];
            left = Math.min(left, i % 3);
            right = Math.max(right, i % 3);
            top = Math.min(top, i / 3);
            bottom = Math.max(bottom, i / 3);
        }
        if (count == 0) return source;

        CraftingInventory grid = new CraftingInventory(PREVIEW_CONTAINER, 2, 2);
        if (right - left < 2 && bottom - top < 2) {
            for (int y = top; y <= bottom; y++) {
                for (int x = left; x <= right; x++) {
                    grid.setItem((y - top) * 2 + x - left, source[y * 3 + x]);
                }
            }
            if (ItemStack.matches(getResult(), CraftingManager.getResult(grid, world))) {
                ItemStack[] shaped = new ItemStack[4];
                for (int i = 0; i < shaped.length; i++) shaped[i] = grid.getItem(i);
                return shaped;
            }
        }

        for (int i = 0; i < packed.length; i++) grid.setItem(i, packed[i]);
        return ItemStack.matches(getResult(), CraftingManager.getResult(grid, world))
                ? packed : source;
    }
}
