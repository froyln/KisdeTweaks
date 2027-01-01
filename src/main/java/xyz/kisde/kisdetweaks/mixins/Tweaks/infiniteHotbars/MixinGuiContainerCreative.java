package xyz.kisde.kisdetweaks.mixins.Tweaks.infiniteHotbars;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.inventory.menu.CreativeInventoryScreen;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.inventory.menu.ActionType;
import net.minecraft.inventory.slot.InventorySlot;
import net.minecraft.item.CreativeModeTab;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.DefaultedList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.util.HotbarStore;
import xyz.kisde.kisdetweaks.mixins.Accessors.GuiContainerAccessor;
import xyz.kisde.kisdetweaks.config.Configs;

@Mixin(CreativeInventoryScreen.class)
public abstract class MixinGuiContainerCreative {
    @Shadow @Final private static SimpleInventory INVENTORY;
    @Shadow private float scrollPosition;
    @Shadow public abstract int getSelectedTab();
    @Shadow private void setSelectedTab(CreativeModeTab tab) { }

    @Inject(method = "setSelectedTab(Lnet/minecraft/item/CreativeModeTab;)V", at = @At("TAIL"))
    private void kisdetweaks$appendSavedHotbars(CreativeModeTab tab, CallbackInfo ci) {
        if (tab != CreativeModeTab.HOTBAR || !Configs.Generic.INFINITE_SAVED_HOTBARS_ENABLED.getBooleanValue()) return;
        DefaultedList<ItemStack> items = ((CreativeInventoryScreen.CreativePlayerMenu) ((GuiContainerAccessor) this).kisdetweaks$getInventorySlots()).items;
        for (int i = 0; i < HotbarStore.size(); i++) {
            for (ItemStack stack : HotbarStore.get(i)) items.add(stack.copy());
        }
        ItemStack saveRow = new ItemStack(Items.PAPER);
        NbtCompound lock = saveRow.getOrCreateNbt("CustomCreativeLock");
        lock.putString("displayName", "Ctrl-click to save current hotbar");
        saveRow.setHoverName("Ctrl-click to save current hotbar");
        items.add(saveRow);
        for (int i = 1; i < 9; i++) items.add(ItemStack.EMPTY);
        ((CreativeInventoryScreen.CreativePlayerMenu) ((GuiContainerAccessor) this).kisdetweaks$getInventorySlots()).scrollItems(scrollPosition);
    }

    @Inject(method = "clickSlot(Lnet/minecraft/inventory/slot/InventorySlot;IILnet/minecraft/inventory/menu/ActionType;)V", at = @At("HEAD"), cancellable = true)
    private void kisdetweaks$handleSavedHotbarClick(InventorySlot slot, int slotId, int mouseButton, ActionType type, CallbackInfo ci) {
        if (getSelectedTab() != CreativeModeTab.HOTBAR.getId()
                || !Configs.Generic.INFINITE_SAVED_HOTBARS_ENABLED.getBooleanValue()) return;
        if (type != ActionType.PICKUP && type != ActionType.QUICK_MOVE) return;
        if (slot == null || slot.inventory != INVENTORY || !Screen.isControlDown() && !(Screen.isShiftDown() && mouseButton == 1)) return;
        DefaultedList<ItemStack> items = ((CreativeInventoryScreen.CreativePlayerMenu) ((GuiContainerAccessor) this).kisdetweaks$getInventorySlots()).items;
        int maxShift = Math.max(0, (items.size() + 8) / 9 - 5);
        int row = slotId / 9 + (int) (scrollPosition * maxShift + 0.5D);
        int customIndex = row - 9;
        int count = HotbarStore.size();
        if (customIndex < 0 || customIndex > count) return;
        if (Screen.isControlDown() && mouseButton == 0) {
            HotbarStore.saveCurrent(customIndex);
            ci.cancel();
            setSelectedTab(CreativeModeTab.HOTBAR);
        } else if (Screen.isShiftDown() && mouseButton == 1 && customIndex < count) {
            HotbarStore.loadToPlayer(customIndex);
            ci.cancel();
        } else if (Screen.isControlDown() && mouseButton == 1 && customIndex < count) {
            HotbarStore.delete(customIndex);
            ci.cancel();
            setSelectedTab(CreativeModeTab.HOTBAR);
        }
    }
}
