package xyz.kisde.kisdetweaks.mixins.Fixes;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import xyz.kisde.kisdetweaks.util.StoredCraftingRecipe;

@Pseudo
@Mixin(targets = "fi.dy.masa.itemscroller.recipes.CraftingRecipe", remap = false)
public abstract class MixinItemScrollerRecipe implements StoredCraftingRecipe {
}
