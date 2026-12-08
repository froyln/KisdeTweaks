package xyz.kisde.kisdetweaks.mixins.Fixes;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.config.Hotkeys;
import xyz.kisde.kisdetweaks.gui.InventoryToolbar;
import xyz.kisde.kisdetweaks.gui.InventoryToolsScreen;
import xyz.kisde.kisdetweaks.mixins.Accessors.GuiContainerAccessor;
import xyz.kisde.kisdetweaks.util.InventoryManager;
import xyz.kisde.kisdetweaks.util.InventoryProfiles;
import java.util.Arrays;
import java.util.BitSet;
import org.lwjgl.input.Mouse;
import java.util.List;

@Mixin(GuiContainer.class)
public abstract class MixinInventoryTools extends GuiScreen implements xyz.kisde.kisdetweaks.gui.InventoryToolInput {
    @Shadow protected int guiLeft;
    @Shadow protected int guiTop;
    @Shadow protected int xSize;
    @Shadow protected int ySize;
    @Shadow public Container inventorySlots;
    @Unique private boolean kisdetweaks$lockDrag;
    @Unique private boolean kisdetweaks$lockValue;
    @Unique private final BitSet kisdetweaks$consumedButtons = new BitSet();

    @Unique private boolean kisdetweaks$showTools() {
        return Configs.Generic.INVENTORY_TOOLBAR.getBooleanValue()
                && !((Object)this instanceof GuiContainerCreative) && InventoryManager.supported(inventorySlots);
    }

    @Unique private List<GuiButton> kisdetweaks$buttons() {
        return InventoryToolbar.layout(guiLeft,guiTop,xSize,ySize,width,height,
                inventorySlots != mc.player.inventoryContainer, Configs.Generic.INVENTORY_BOTH_SIDES.getBooleanValue());
    }

    @Inject(method="drawScreen",at=@At("TAIL"))
    private void kisdetweaks$drawButtons(int mouseX,int mouseY,float partial,CallbackInfo ci) {
        if (!kisdetweaks$showTools()) return;
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GuiButton hovered=null;
        for (GuiButton button:kisdetweaks$buttons()) {
            button.enabled = !InventoryManager.busy();
            button.drawButton(mc,mouseX,mouseY,partial);
            if (InventoryToolbar.contains(button,mouseX,mouseY)) hovered=button;
        }
        if (hovered!=null) {
            String action=new String[]{"sort","to_container","to_player","settings","columns","rows","sort","columns","rows"}[hovered.id];
            String text=I18n.format("kisdetweaks.inventory.button."+action,
                    Hotkeys.INVENTORY_MOVE_ALL_MODIFIER.getKeyBind().getKeysDisplayString(),
                    Hotkeys.INVENTORY_HOTBAR_MODIFIER.getKeyBind().getKeysDisplayString(),
                    Hotkeys.INVENTORY_LOCK_MODIFIER.getKeyBind().getKeysDisplayString());
            if (hovered.id==0 || hovered.id==6) text+="\n"+I18n.format("kisdetweaks.inventory.order",Configs.Generic.INVENTORY_SORT_ORDER.getValue().getDisplayName());
            drawHoveringText(Arrays.asList(text.replace("\\n","\n").split("\n")),mouseX,mouseY);
        }
        GlStateManager.enableDepth();
    }

    @Inject(method="mouseClicked",at=@At("HEAD"),cancellable=true)
    private void kisdetweaks$clickButtons(int mouseX,int mouseY,int mouseButton,CallbackInfo ci) {
        kisdetweaks$consumedButtons.clear(mouseButton);
        if (mouseButton == 0) kisdetweaks$lockDrag = false;
        if (!kisdetweaks$showTools()) return;
        for (GuiButton button:kisdetweaks$buttons()) {
            if (!InventoryToolbar.contains(button,mouseX,mouseY)) continue;
            ci.cancel();
            kisdetweaks$consumedButtons.set(mouseButton);
            if (mouseButton!=0 || InventoryManager.busy()) return;
            if (!mc.player.inventory.getItemStack().isEmpty()) {
                InventoryManager.message("Put the carried item down before using inventory buttons"); return;
            }
            button.playPressSound(mc.getSoundHandler());
            if (button.id==InventoryToolbar.SETTINGS) {
                mc.displayGuiScreen(new InventoryToolsScreen((GuiScreen)(Object)this));
            } else if (button.id==InventoryToolbar.TO_CONTAINER || button.id==InventoryToolbar.TO_PLAYER) {
                InventoryManager.transfer(button.id==InventoryToolbar.TO_PLAYER,
                        Hotkeys.isInventoryModifierHeld(Hotkeys.INVENTORY_MOVE_ALL_MODIFIER)!=Configs.Generic.INVENTORY_MOVE_ALL.getBooleanValue(),
                        Hotkeys.isInventoryModifierHeld(Hotkeys.INVENTORY_HOTBAR_MODIFIER)!=Configs.Generic.INVENTORY_INCLUDE_HOTBAR.getBooleanValue());
            } else {
                InventoryManager.SortLayout layout=button.id==4 || button.id==7?InventoryManager.SortLayout.COLUMNS:
                        button.id==5 || button.id==8?InventoryManager.SortLayout.ROWS:InventoryManager.SortLayout.REGULAR;
                InventoryManager.sortInventory(inventorySlots==mc.player.inventoryContainer || button.id>=6,layout);
            }
            return;
        }
        if (Hotkeys.isInventoryModifierHeld(Hotkeys.INVENTORY_LOCK_MODIFIER) && mouseButton==0 && !InventoryManager.busy()
                && mc.player.inventory.getItemStack().isEmpty()) {
            Slot slot=((GuiContainerAccessor)(Object)this).kisdetweaks$getSlotAtPosition(mouseX,mouseY);
            if (slot!=null && slot.inventory==mc.player.inventory) {
                kisdetweaks$consumedButtons.set(mouseButton);
                kisdetweaks$lockDrag=true;
                kisdetweaks$lockValue=!InventoryProfiles.locked(InventoryManager.playerIndex(slot));
                InventoryProfiles.setLocked(InventoryManager.playerIndex(slot),kisdetweaks$lockValue);
                ci.cancel();
            }
        }
    }

    @Override public boolean kisdetweaks$inventoryMouse(int x,int y,int button,boolean pressed) {
        if (!kisdetweaks$showTools()) return false;
        if (kisdetweaks$cycleOrder()) return true;
        CallbackInfo ci=new CallbackInfo("inventoryTools",true);
        if (button>=0) {
            if (pressed) kisdetweaks$clickButtons(x,y,button,ci);
            else kisdetweaks$releaseButton(x,y,button,ci);
        } else if (kisdetweaks$consumedButtons.get(0)) kisdetweaks$dragButton(x,y,0,0,ci);
        return ci.isCancelled();
    }

    @Override public void handleMouseInput() throws java.io.IOException {
        if (!kisdetweaks$cycleOrder()) super.handleMouseInput();
    }

    @Unique private boolean kisdetweaks$cycleOrder() {
        int wheel=Mouse.getEventDWheel();
        if (wheel==0 || !kisdetweaks$showTools()) return false;
        int x=Mouse.getEventX()*width/mc.displayWidth, y=height-Mouse.getEventY()*height/mc.displayHeight-1;
        for (GuiButton button:kisdetweaks$buttons()) if ((button.id==0 || button.id==6) && InventoryToolbar.contains(button,x,y)) {
            InventoryManager.cycleSortOrder(wheel>0?-1:1);
            return true;
        }
        return false;
    }

    // A consumed button press must also consume release, or vanilla can drop the cursor stack outside the GUI.
    @Inject(method="mouseReleased",at=@At("HEAD"),cancellable=true)
    private void kisdetweaks$releaseButton(int x,int y,int button,CallbackInfo ci) {
        if (kisdetweaks$consumedButtons.get(button)) {
            kisdetweaks$consumedButtons.clear(button);
            if (button == 0) kisdetweaks$lockDrag = false;
            ci.cancel();
        }
    }

    @Inject(method="mouseClickMove",at=@At("HEAD"),cancellable=true)
    private void kisdetweaks$dragButton(int x,int y,int button,long elapsed,CallbackInfo ci) {
        if (kisdetweaks$consumedButtons.get(button)) {
            ci.cancel();
            if (kisdetweaks$lockDrag) {
                Slot slot=((GuiContainerAccessor)(Object)this).kisdetweaks$getSlotAtPosition(x,y);
                if (slot!=null && slot.inventory==mc.player.inventory)
                    InventoryProfiles.setLocked(InventoryManager.playerIndex(slot),kisdetweaks$lockValue);
            }
        }
    }

    @Inject(method="drawSlot",at=@At("TAIL"))
    private void kisdetweaks$lockedSlot(Slot slot, CallbackInfo ci) {
        Minecraft mc=Minecraft.getMinecraft();
        if(slot.inventory!=mc.player.inventory || !InventoryProfiles.locked(InventoryManager.playerIndex(slot))) return;
        GlStateManager.disableLighting();
        int x=slot.xPos, y=slot.yPos, color=0xFFFFC040;
        Gui.drawRect(x,y,x+16,y+1,color); Gui.drawRect(x,y+15,x+16,y+16,color);
        Gui.drawRect(x,y,x+1,y+16,color); Gui.drawRect(x+15,y,x+16,y+16,color);
        GlStateManager.enableLighting();
    }
}
