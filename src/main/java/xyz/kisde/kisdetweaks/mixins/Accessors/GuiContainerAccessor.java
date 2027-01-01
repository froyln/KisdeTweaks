package xyz.kisde.kisdetweaks.mixins.Accessors;

import net.minecraft.client.gui.screen.inventory.menu.InventoryMenuScreen;
import net.minecraft.inventory.menu.ActionType;
import net.minecraft.inventory.menu.InventoryMenu;
import net.minecraft.inventory.slot.InventorySlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(InventoryMenuScreen.class)
public interface GuiContainerAccessor {
    @Invoker("moveHoveredSlotToHotbar")
    boolean kisdetweaks$checkHotbarKeys(int keyCode);
    @Invoker("getSlot")
    InventorySlot kisdetweaks$getSlotAtPosition(int x, int y);
    @Invoker("clickSlot")
    void kisdetweaks$handleMouseClick(InventorySlot slotIn, int slotId, int mouseButton, ActionType type);
    @Accessor("hoveredSlot") InventorySlot kisdetweaks$getHoveredSlot();
    @Accessor("menu") InventoryMenu kisdetweaks$getInventorySlots();
}
