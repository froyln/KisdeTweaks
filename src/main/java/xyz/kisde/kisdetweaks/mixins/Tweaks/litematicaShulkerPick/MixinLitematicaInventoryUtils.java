package xyz.kisde.kisdetweaks.mixins.Tweaks.litematicaShulkerPick;

import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.inventory.menu.ActionType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.DefaultedList;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.kisde.kisdetweaks.config.Configs;

@Pseudo
@Mixin(targets = "litematica.util.PickBlockUtils", remap = false)
public abstract class MixinLitematicaInventoryUtils {
    @Inject(method = "doPickBlockForStack", at = @At("RETURN"), cancellable = true, remap = false)
    private static void kisdetweaks$pickShulker(ItemStack requested, CallbackInfoReturnable<InteractionHand> cir) {
        Minecraft mc = Minecraft.getInstance();
        if (!Configs.Generic.LITEMATICA_SHULKER_PICK_ENABLED.getBooleanValue()
                || cir.getReturnValue() != null || requested == null || requested.isEmpty() || mc.player == null
                || mc.interactionManager == null || mc.player.menu != mc.player.playerMenu
                || !mc.player.inventory.getCursorItem().isEmpty()) return;
        DefaultedList<ItemStack> inventory = mc.player.inventory.items;
        for (int source = 0; source < inventory.size(); source++) {
            ItemStack box = inventory.get(source);
            if (!isBox(box) || !contains(box, requested)) continue;
            int hotbar = mc.player.inventory.selectedSlot;
            if (source < 9) {
                mc.player.inventory.selectedSlot = source;
                mc.interactionManager.tick();
            } else {
                mc.interactionManager.clickSlot(mc.player.playerMenu.networkId,
                        source, hotbar, ActionType.SWAP, mc.player);
            }
            cir.setReturnValue(InteractionHand.MAIN_HAND);
            return;
        }
    }

    private static boolean isBox(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof BlockItem
                && ((BlockItem) stack.getItem()).getBlock() instanceof ShulkerBoxBlock;
    }

    private static boolean contains(ItemStack box, ItemStack wanted) {
        NbtCompound blockEntity = box.getNbt("BlockEntityTag");
        if (blockEntity == null) return false;
        NbtList items = blockEntity.getList("Items", 10);
        for (int i = 0; i < items.size(); i++) {
            ItemStack stored = new ItemStack(items.getCompound(i));
            if (ItemStack.matchesItem(stored, wanted)
                    && (wanted.getNbt() == null || ItemStack.matchesNbt(stored, wanted))) return true;
        }
        return false;
    }
}
