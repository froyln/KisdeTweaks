package xyz.kisde.kisdetweaks.mixins.Fixes;

import malilib.input.InputDispatcherImpl;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.inventory.menu.InventoryMenuScreen;
import net.minecraft.client.gui.screen.inventory.menu.SurvivalInventoryScreen;
import net.minecraft.inventory.menu.ActionType;
import net.minecraft.inventory.slot.InventorySlot;
import net.minecraft.item.ItemStack;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.mixins.Accessors.GuiContainerAccessor;
import xyz.kisde.kisdetweaks.util.InventoryManager;

// Run before MaLiLib dispatches conflicting inventory hotkeys to other mods.
@Mixin(value = InputDispatcherImpl.class, remap = false)
public abstract class MixinInputDispatcher {
    @Inject(method = "onKeyInput", at = @At("HEAD"), cancellable = true)
    private void kisdetweaks$preferHotbarKey(CallbackInfoReturnable<Boolean> cir) {
        Minecraft mc = Minecraft.getInstance();
        if (Keyboard.getEventKeyState() && !Keyboard.isRepeatEvent() && kisdetweaks$inventoryKey(mc, Keyboard.getEventKey())) {
            cir.setReturnValue(true);
        }
    }
    @Inject(method = "onMouseInput", at = @At("HEAD"), cancellable = true)
    private void kisdetweaks$preferHotbarMouse(CallbackInfoReturnable<Boolean> cir) {
        Minecraft mc = Minecraft.getInstance();
        int button = Mouse.getEventButton();
        if (mc.screen instanceof xyz.kisde.kisdetweaks.gui.InventoryToolInput) {
            int x=Mouse.getEventX()*mc.screen.width/mc.width;
            int y=mc.screen.height-Mouse.getEventY()*mc.screen.height/mc.height-1;
            if (((xyz.kisde.kisdetweaks.gui.InventoryToolInput)mc.screen).kisdetweaks$inventoryMouse(x,y,button,Mouse.getEventButtonState())) {
                cir.setReturnValue(true); return;
            }
        }
        if (button >= 0 && Mouse.getEventButtonState() && kisdetweaks$inventoryKey(mc, button - 100)) {
            cir.setReturnValue(true);
        }
    }

    private static boolean kisdetweaks$inventoryKey(Minecraft mc, int key) {
        if (!(mc.screen instanceof InventoryMenuScreen)) return false;
        if (Configs.Fixes.HOTBAR_HOTKEYS_FIX.getBooleanValue() && ((GuiContainerAccessor) mc.screen).kisdetweaks$checkHotbarKeys(key)) return true;
        if (!Configs.Fixes.INVENTORY_OFFHAND_SWAP_FIX.getBooleanValue() || key == 0
                || key != mc.options.swapHandsKey.getKeyCode()
                || !(mc.screen instanceof SurvivalInventoryScreen) || mc.interactionManager == null
                || mc.player.menu != mc.player.playerMenu
                || !mc.player.inventory.getCursorItem().isEmpty()) return false;
        InventorySlot source = ((GuiContainerAccessor) mc.screen).kisdetweaks$getHoveredSlot();
        InventorySlot offhand = mc.player.playerMenu.getSlot(45);
        if (source == null || source == offhand || source.inventory != mc.player.inventory || !source.canPickUp(mc.player)
                || !offhand.canPickUp(mc.player)
                || (!offhand.getItem().isEmpty() && !source.isItemAllowed(offhand.getItem()))
                || (!source.getItem().isEmpty() && (!offhand.isItemAllowed(source.getItem())
                    || source.getItem().getSize() > offhand.getMaxStackSize(source.getItem())))
                || (!offhand.getItem().isEmpty()
                    && offhand.getItem().getSize() > source.getMaxStackSize(offhand.getItem()))) return false;
        int window = mc.player.playerMenu.networkId;
        ItemStack sourceStack = source.getItem();
        ItemStack offhandStack = offhand.getItem();
        if (!sourceStack.isEmpty() && ItemStack.matchesItem(sourceStack, offhandStack)
                && ItemStack.matchesNbt(sourceStack, offhandStack)) {
            return sourceStack.getSize() == offhandStack.getSize()
                    || kisdetweaks$swapMatchingStacks(mc, source, offhand, window);
        }
        mc.interactionManager.clickSlot(window, source.index, 0, ActionType.PICKUP, mc.player);
        mc.interactionManager.clickSlot(window, 45, 0, ActionType.PICKUP, mc.player);
        if (!mc.player.inventory.getCursorItem().isEmpty()) {
            mc.interactionManager.clickSlot(window, source.index, 0, ActionType.PICKUP, mc.player);
        }
        return true;
    }

    @Unique
    private static boolean kisdetweaks$swapMatchingStacks(Minecraft mc, InventorySlot source, InventorySlot offhand, int window) {
        int playerIndex = InventoryManager.playerIndex(source);
        if (playerIndex >= 0 && playerIndex < 9) {
            mc.interactionManager.clickSlot(window, offhand.index, playerIndex, ActionType.SWAP, mc.player);
            return true;
        }

        // Pickup clicks merge matching stacks. Use a hotbar slot temporarily and restore it on the last click.
        for (int hotbar = 0; hotbar < 9; hotbar++) {
            ItemStack staged = mc.player.inventory.getItem(hotbar);
            if (!staged.isEmpty() && (!source.isItemAllowed(staged)
                    || staged.getSize() > source.getMaxStackSize(staged))) continue;
            mc.interactionManager.clickSlot(window, source.index, hotbar, ActionType.SWAP, mc.player);
            mc.interactionManager.clickSlot(window, offhand.index, hotbar, ActionType.SWAP, mc.player);
            mc.interactionManager.clickSlot(window, source.index, hotbar, ActionType.SWAP, mc.player);
            return true;
        }
        return false;
    }
}
