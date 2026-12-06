package xyz.kisde.kisdetweaks.mixins.Fixes;

import fi.dy.masa.malilib.util.data.IntRange;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.util.StoredCraftingRecipe;

@Pseudo
@Mixin(targets = "fi.dy.masa.itemscroller.util.InventoryUtils", remap = false)
public abstract class MixinItemScrollerCrafting {
    @Redirect(method = "tryMoveItemsToCraftingGridSlots", require = 0, at = @At(value = "INVOKE",
            target = "Lfi/dy/masa/itemscroller/recipes/CraftingRecipe;getRecipeLength()I"))
    private static int kisdetweaks$inventoryRecipeLength(@Coerce Object recipe, @Coerce Object original,
            Slot output, GuiContainer gui, boolean fillStacks) {
        return kisdetweaks$ingredients(recipe, gui).length;
    }

    @Redirect(method = "tryMoveItemsToCraftingGridSlots", require = 0, at = @At(value = "INVOKE",
            target = "Lfi/dy/masa/itemscroller/recipes/CraftingRecipe;getRecipeItems()[Laip;"))
    private static ItemStack[] kisdetweaks$inventoryRecipeItems(@Coerce Object recipe, @Coerce Object original,
            Slot output, GuiContainer gui, boolean fillStacks) {
        return kisdetweaks$ingredients(recipe, gui);
    }

    @Redirect(method = "clearCraftingGridOfItems", require = 0, at = @At(value = "INVOKE",
            target = "Lfi/dy/masa/itemscroller/recipes/CraftingRecipe;getRecipeItems()[Laip;"))
    private static ItemStack[] kisdetweaks$keepMatchingIngredients(@Coerce Object recipe, @Coerce Object original,
            GuiContainer gui, IntRange range, boolean keepMatching) {
        return kisdetweaks$ingredients(recipe, gui);
    }

    @Unique
    private static ItemStack[] kisdetweaks$ingredients(Object recipe, GuiContainer gui) {
        StoredCraftingRecipe stored = (StoredCraftingRecipe) recipe;
        return Configs.Fixes.ITEM_SCROLLER_CRAFTING_FIX.getBooleanValue() && gui instanceof GuiInventory
                ? stored.getInventoryRecipeItems(Minecraft.getMinecraft().world)
                : stored.getRecipeItems();
    }
}
