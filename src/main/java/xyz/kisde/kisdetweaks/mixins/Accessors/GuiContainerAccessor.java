package xyz.kisde.kisdetweaks.mixins.Accessors;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GuiContainer.class)
public interface GuiContainerAccessor {
    @Invoker("checkHotbarKeys")
    boolean kisdetweaks$checkHotbarKeys(int keyCode);
    @Invoker("getSlotAtPosition")
    Slot kisdetweaks$getSlotAtPosition(int x, int y);
    @Invoker("handleMouseClick")
    void kisdetweaks$handleMouseClick(Slot slotIn, int slotId, int mouseButton, ClickType type);
    @Accessor("hoveredSlot") Slot kisdetweaks$getHoveredSlot();
    @Accessor("inventorySlots") Container kisdetweaks$getInventorySlots();
}
