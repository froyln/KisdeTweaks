package xyz.kisde.kisdetweaks.mixins.Fixes;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiElement;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.inventory.menu.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.inventory.menu.InventoryMenuScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.inventory.menu.InventoryMenu;
import net.minecraft.inventory.slot.InventorySlot;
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

@Mixin(InventoryMenuScreen.class)
public abstract class MixinInventoryTools extends Screen implements xyz.kisde.kisdetweaks.gui.InventoryToolInput {
    @Shadow protected int x;
    @Shadow protected int y;
    @Shadow protected int backgroundWidth;
    @Shadow protected int backgroundHeight;
    @Shadow public InventoryMenu menu;
    @Unique private boolean kisdetweaks$lockDrag;
    @Unique private boolean kisdetweaks$lockValue;
    @Unique private final BitSet kisdetweaks$consumedButtons = new BitSet();

    @Unique private boolean kisdetweaks$showTools() {
        return Configs.Generic.INVENTORY_TOOLBAR.getBooleanValue()
                && !((Object)this instanceof CreativeInventoryScreen) && InventoryManager.supported(menu);
    }

    @Unique private List<ButtonWidget> kisdetweaks$buttons() {
        return InventoryToolbar.layout(x,y,backgroundWidth,backgroundHeight,width,height,
                menu != minecraft.player.playerMenu, Configs.Generic.INVENTORY_BOTH_SIDES.getBooleanValue());
    }

    @Inject(method="render",at=@At("TAIL"))
    private void kisdetweaks$drawButtons(int mouseX,int mouseY,float partial,CallbackInfo ci) {
        if (!kisdetweaks$showTools()) return;
        GlStateManager.disableLighting();
        GlStateManager.disableDepthTest();
        ButtonWidget hovered=null;
        for (ButtonWidget button:kisdetweaks$buttons()) {
            button.active = !InventoryManager.busy();
            button.render(minecraft,mouseX,mouseY,partial);
            if (InventoryToolbar.contains(button,mouseX,mouseY)) hovered=button;
        }
        if (hovered!=null) {
            String action=new String[]{"sort","to_container","to_player","settings","columns","rows","sort","columns","rows"}[hovered.id];
            String text=I18n.translate("kisdetweaks.inventory.button."+action,
                    Hotkeys.INVENTORY_MOVE_ALL_MODIFIER.getKeyBind().getKeysDisplayString(),
                    Hotkeys.INVENTORY_HOTBAR_MODIFIER.getKeyBind().getKeysDisplayString(),
                    Hotkeys.INVENTORY_LOCK_MODIFIER.getKeyBind().getKeysDisplayString());
            if (hovered.id==0 || hovered.id==6) text+="\n"+I18n.translate("kisdetweaks.inventory.order",Configs.Generic.INVENTORY_SORT_ORDER.getValue().getDisplayName());
            renderTooltip(Arrays.asList(text.replace("\\n","\n").split("\n")),mouseX,mouseY);
        }
        GlStateManager.enableDepthTest();
    }

    @Inject(method="mouseClicked",at=@At("HEAD"),cancellable=true)
    private void kisdetweaks$clickButtons(int mouseX,int mouseY,int mouseButton,CallbackInfo ci) {
        kisdetweaks$consumedButtons.clear(mouseButton);
        if (mouseButton == 0) kisdetweaks$lockDrag = false;
        if (!kisdetweaks$showTools()) return;
        for (ButtonWidget button:kisdetweaks$buttons()) {
            if (!InventoryToolbar.contains(button,mouseX,mouseY)) continue;
            ci.cancel();
            kisdetweaks$consumedButtons.set(mouseButton);
            if (mouseButton!=0 || InventoryManager.busy()) return;
            if (!minecraft.player.inventory.getCursorItem().isEmpty()) {
                InventoryManager.message("Put the carried item down before using inventory buttons"); return;
            }
            button.playClickSound(minecraft.getSoundManager());
            if (button.id==InventoryToolbar.SETTINGS) {
                minecraft.openScreen(new InventoryToolsScreen((Screen)(Object)this));
            } else if (button.id==InventoryToolbar.TO_CONTAINER || button.id==InventoryToolbar.TO_PLAYER) {
                InventoryManager.transfer(button.id==InventoryToolbar.TO_PLAYER,
                        Hotkeys.isInventoryModifierHeld(Hotkeys.INVENTORY_MOVE_ALL_MODIFIER)!=Configs.Generic.INVENTORY_MOVE_ALL.getBooleanValue(),
                        Hotkeys.isInventoryModifierHeld(Hotkeys.INVENTORY_HOTBAR_MODIFIER)!=Configs.Generic.INVENTORY_INCLUDE_HOTBAR.getBooleanValue());
            } else {
                InventoryManager.SortLayout layout=button.id==4 || button.id==7?InventoryManager.SortLayout.COLUMNS:
                        button.id==5 || button.id==8?InventoryManager.SortLayout.ROWS:InventoryManager.SortLayout.REGULAR;
                InventoryManager.sortInventory(menu==minecraft.player.playerMenu || button.id>=6,layout);
            }
            return;
        }
        if (Hotkeys.isInventoryModifierHeld(Hotkeys.INVENTORY_LOCK_MODIFIER) && mouseButton==0 && !InventoryManager.busy()
                && minecraft.player.inventory.getCursorItem().isEmpty()) {
            InventorySlot slot=((GuiContainerAccessor)(Object)this).kisdetweaks$getSlotAtPosition(mouseX,mouseY);
            if (slot!=null && slot.inventory==minecraft.player.inventory) {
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

    @Override public void handleMouse() {
        if (!kisdetweaks$cycleOrder()) super.handleMouse();
    }

    @Unique private boolean kisdetweaks$cycleOrder() {
        int wheel=Mouse.getEventDWheel();
        if (wheel==0 || !kisdetweaks$showTools()) return false;
        int x=Mouse.getEventX()*width/minecraft.width, y=height-Mouse.getEventY()*height/minecraft.height-1;
        for (ButtonWidget button:kisdetweaks$buttons()) if ((button.id==0 || button.id==6) && InventoryToolbar.contains(button,x,y)) {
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

    @Inject(method="mouseDragged",at=@At("HEAD"),cancellable=true)
    private void kisdetweaks$dragButton(int x,int y,int button,long elapsed,CallbackInfo ci) {
        if (kisdetweaks$consumedButtons.get(button)) {
            ci.cancel();
            if (kisdetweaks$lockDrag) {
                InventorySlot slot=((GuiContainerAccessor)(Object)this).kisdetweaks$getSlotAtPosition(x,y);
                if (slot!=null && slot.inventory==minecraft.player.inventory)
                    InventoryProfiles.setLocked(InventoryManager.playerIndex(slot),kisdetweaks$lockValue);
            }
        }
    }

    @Inject(method="renderSlot",at=@At("TAIL"))
    private void kisdetweaks$lockedSlot(InventorySlot slot, CallbackInfo ci) {
        Minecraft mc=Minecraft.getInstance();
        if(slot.inventory!=mc.player.inventory || !InventoryProfiles.locked(InventoryManager.playerIndex(slot))) return;
        GlStateManager.disableLighting();
        int x=slot.x, y=slot.y, color=0xFFFFC040;
        GuiElement.fill(x,y,x+16,y+1,color); GuiElement.fill(x,y+15,x+16,y+16,color);
        GuiElement.fill(x,y,x+1,y+16,color); GuiElement.fill(x+15,y,x+16,y+16,color);
        GlStateManager.enableLighting();
    }
}
