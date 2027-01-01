package xyz.kisde.kisdetweaks.mixins.Fixes;

import malilib.util.data.IntRange;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.inventory.menu.InventoryMenuScreen;
import net.minecraft.client.gui.screen.inventory.menu.SurvivalInventoryScreen;
import net.minecraft.inventory.slot.InventorySlot;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.util.ItemScrollerMassCrafting;
import xyz.kisde.kisdetweaks.util.StoredCraftingRecipe;

@Pseudo
@Mixin(targets = "fi.dy.masa.itemscroller.util.InventoryUtils", remap = false)
public abstract class MixinItemScrollerCrafting {
    @Inject(method = "tryClearCursor", at = @At("HEAD"), cancellable = true, require = 0)
    private static void kisdetweaks$fixTryClearCursor(InventoryMenuScreen gui, Minecraft mc, CallbackInfo ci) {
        if (Configs.Fixes.ITEM_SCROLLER_MASS_CRAFTING_FIX.getBooleanValue()) {
            ItemScrollerMassCrafting.clearCursor(gui, mc);
            ci.cancel();
        }
    }

    @Inject(method = "tryMoveItemsToCraftingGridSlots", at = @At("HEAD"), cancellable = true, require = 0)
    private static void kisdetweaks$safeTryMoveItemsToCraftingGridSlots(@Coerce Object recipe,
            InventorySlot output, InventoryMenuScreen gui, boolean fillStacks, CallbackInfoReturnable<Boolean> cir) {
        if (Configs.Fixes.ITEM_SCROLLER_MASS_CRAFTING_FIX.getBooleanValue()) {
            boolean ready = ItemScrollerMassCrafting.tryMoveItemsToCraftingGridSlots(
                    (StoredCraftingRecipe) recipe, output, gui, fillStacks, false, Minecraft.getInstance());
            cir.setReturnValue(ready);
        }
    }

    @Inject(method = "dropStacksWhileHasItem", at = @At("HEAD"), cancellable = true, require = 0)
    private static void kisdetweaks$safeDropStacksWhileHasItem(InventoryMenuScreen gui, int slotNum,
            ItemStack stackReference, CallbackInfo ci) {
        if (Configs.Fixes.ITEM_SCROLLER_MASS_CRAFTING_FIX.getBooleanValue()
                && ItemScrollerMassCrafting.dropStacksWhileHasItem(gui, slotNum, stackReference, Minecraft.getInstance())) {
            ci.cancel();
        }
    }

    @Inject(method = "craftAsManyItemsAsPossible", at = @At("HEAD"), cancellable = true, require = 0)
    private static void kisdetweaks$safeCraftAsManyItemsAsPossible(@Coerce Object recipe,
            InventorySlot output, InventoryMenuScreen gui, CallbackInfo ci) {
        if (Configs.Fixes.ITEM_SCROLLER_MASS_CRAFTING_FIX.getBooleanValue()
                && ItemScrollerMassCrafting.craftAsManyItemsAsPossible(
                        (StoredCraftingRecipe) recipe, output, gui, Minecraft.getInstance())) {
            ci.cancel();
        }
    }

    @Inject(method = "handleRecipeClick", require = 0, cancellable = true,
            at = @At(value = "INVOKE",
                    target = "Lfi/dy/masa/itemscroller/recipes/CraftingHandler;getFirstCraftingOutputSlotForGui(Lnet/minecraft/client/gui/screen/inventory/menu/InventoryMenuScreen;)Lnet/minecraft/inventory/slot/InventorySlot;"))
    private static void kisdetweaks$safeHandleRecipeRightClick(InventoryMenuScreen gui, Minecraft mc,
            @Coerce Object recipes, int index, boolean isLeftClick, boolean isRightClick,
            boolean isMiddleClick, boolean isShiftDown, CallbackInfo ci) {
        if (Configs.Fixes.ITEM_SCROLLER_MASS_CRAFTING_FIX.getBooleanValue()
                && ItemScrollerMassCrafting.handleRecipeRightClick(gui, mc, recipes, index, isShiftDown)) {
            ci.cancel();
        }
    }

    @Redirect(method = "tryMoveItemsToCraftingGridSlots", require = 0, at = @At(value = "INVOKE",
            target = "Lfi/dy/masa/itemscroller/recipes/CraftingRecipe;getRecipeLength()I"))
    private static int kisdetweaks$inventoryRecipeLength(@Coerce Object recipe, @Coerce Object original,
            InventorySlot output, InventoryMenuScreen gui, boolean fillStacks) {
        return kisdetweaks$ingredients(recipe, gui).length;
    }

    @Redirect(method = "tryMoveItemsToCraftingGridSlots", require = 0, at = @At(value = "INVOKE",
            target = "Lfi/dy/masa/itemscroller/recipes/CraftingRecipe;getRecipeItems()[Lnet/minecraft/item/ItemStack;"))
    private static ItemStack[] kisdetweaks$inventoryRecipeItems(@Coerce Object recipe, @Coerce Object original,
            InventorySlot output, InventoryMenuScreen gui, boolean fillStacks) {
        return kisdetweaks$ingredients(recipe, gui);
    }

    @Redirect(method = "clearCraftingGridOfItems", require = 0, at = @At(value = "INVOKE",
            target = "Lfi/dy/masa/itemscroller/recipes/CraftingRecipe;getRecipeItems()[Lnet/minecraft/item/ItemStack;"))
    private static ItemStack[] kisdetweaks$keepMatchingIngredients(@Coerce Object recipe, @Coerce Object original,
            InventoryMenuScreen gui, IntRange range, boolean keepMatching) {
        return kisdetweaks$ingredients(recipe, gui);
    }

    @Unique
    private static ItemStack[] kisdetweaks$ingredients(Object recipe, InventoryMenuScreen gui) {
        StoredCraftingRecipe stored = (StoredCraftingRecipe) recipe;
        return Configs.Fixes.ITEM_SCROLLER_CRAFTING_FIX.getBooleanValue() && gui instanceof SurvivalInventoryScreen
                ? stored.getInventoryRecipeItems(Minecraft.getInstance().world)
                : stored.getRecipeItems();
    }
}
