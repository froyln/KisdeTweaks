package xyz.kisde.kisdetweaks.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.resources.I18n;
import xyz.kisde.kisdetweaks.util.InventoryManager;
import xyz.kisde.kisdetweaks.util.InventoryProfiles;
import java.io.IOException;
import java.util.List;

public class InventoryToolsScreen extends GuiScreen {
    private final GuiScreen parent;
    private GuiTextField name;
    private int top;
    public InventoryToolsScreen(GuiScreen parent) { this.parent=parent; }
    public static void open() {
        Minecraft mc=Minecraft.getMinecraft();
        if (mc.player!=null && !mc.player.inventory.getItemStack().isEmpty()) {
            InventoryManager.message("Put the carried item down before opening inventory tools"); return;
        }
        if (mc.player!=null && (mc.currentScreen==null || mc.currentScreen instanceof net.minecraft.client.gui.inventory.GuiContainer
                || mc.currentScreen instanceof fi.dy.masa.malilib.gui.config.BaseConfigScreen))
            mc.displayGuiScreen(new InventoryToolsScreen(mc.currentScreen));
    }
    @Override public void initGui() {
        top=Math.max(8,(height-232)/2);
        String previous=name==null?"":name.getText();
        name=new GuiTextField(0,fontRenderer,width/2-150, top+102,300,20);
        name.setMaxStringLength(64); name.setText(previous);
        buttonList.clear();
        String[] labels={"Sort player inventory","Sort chest / shulker","Deposit everything","Deposit matching items","Save / overwrite profile","Apply profile","Previous profile","Next profile","Delete profile","Cancel operation","Back"};
        for (int i=0;i<labels.length;i++) {
            int x=width/2-150+(i%2)*152;
            int y=top+32+(i/2)*24;
            if(i>=4) y+=48;
            buttonList.add(new GuiButton(i,x,y,i==10?300:148,20,labels[i]));
        }
    }
    @Override protected void actionPerformed(GuiButton button) {
        if (button.id<4) {
            mc.displayGuiScreen(parent);
            InventoryManager.start(InventoryManager.Operation.values()[button.id]);
        } else if (button.id==4) InventoryProfiles.save(name.getText());
        else if (button.id==5) { mc.displayGuiScreen(parent); InventoryManager.start(InventoryManager.Operation.APPLY_PROFILE,name.getText()); }
        else if (button.id==6 || button.id==7) {
            List<String> names=InventoryProfiles.names();
            if (!names.isEmpty()) {
                int direction = button.id == 6 ? -1 : 1;
                int current = names.indexOf(name.getText());
                int next = current >= 0 ? Math.floorMod(current + direction, names.size())
                        : direction < 0 ? names.size() - 1 : 0;
                name.setText(names.get(next));
            }
        } else if (button.id==8) { if (InventoryProfiles.delete(name.getText())) name.setText(""); }
        else if (button.id==9) InventoryManager.cancel();
        else mc.displayGuiScreen(parent);
    }
    @Override public void drawScreen(int x,int y,float partial) {
        drawDefaultBackground();
        drawCenteredString(fontRenderer,I18n.format("kisdetweaks.inventory.title"),width/2,top,0xFFFFFF);
        drawCenteredString(fontRenderer,"Inventory shortcuts: End > Hotkeys",width/2,top+14,0xBBBBBB);
        drawString(fontRenderer,"Gear profile: hotbar, armor, offhand",width/2-150,top+90,0xFFFFFF);
        name.drawTextBox();
        super.drawScreen(x,y,partial);
    }
    @Override protected void mouseClicked(int x,int y,int button) throws IOException { name.mouseClicked(x,y,button); super.mouseClicked(x,y,button); }
    @Override protected void keyTyped(char c,int key) throws IOException {
        if(key==1) mc.displayGuiScreen(parent);
        else if(!name.textboxKeyTyped(c,key)) super.keyTyped(c,key);
    }
    @Override public void updateScreen() { name.updateCursorCounter(); }
    @Override public boolean doesGuiPauseGame() { return false; }
}
