package xyz.kisde.kisdetweaks.mixins.Tweaks.anvilRenameCopy;

import net.minecraft.client.gui.screen.inventory.menu.AnvilScreen;
import net.minecraft.client.gui.screen.inventory.menu.InventoryMenuScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.inventory.menu.AnvilMenu;
import net.minecraft.inventory.menu.InventoryMenu;
import net.minecraft.inventory.slot.InventorySlot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import xyz.kisde.kisdetweaks.config.TweaksToggle;
import xyz.kisde.kisdetweaks.util.ClipBoardHelper;

@Mixin(AnvilScreen.class)
public abstract class MixinGuiRepair extends InventoryMenuScreen {
    @Shadow private TextFieldWidget renameTextField;

    @Shadow @Final private AnvilMenu menu;

    public MixinGuiRepair(InventoryMenu inventorySlotsIn) {
        super(inventorySlotsIn);
    }

    @Redirect(
            method = "onSlotChanged",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/widget/TextFieldWidget;setText(Ljava/lang/String;)V"
            )
    )
    private void setNameToClipboard(TextFieldWidget instance, String textIn) {
        InventorySlot slot = this.menu.getSlot(0);

        if (TweaksToggle.ANVIL_RENAME_COPY.getBooleanValue() && slot != null && slot.hasItem()){
            String clipboard = ClipBoardHelper.getClipBoardString();
            instance.setText(clipboard != null ? clipboard : textIn);
        } else {
            instance.setText(textIn);
        }
    }
}
