package xyz.kisde.kisdetweaks.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.resource.language.I18n;
import xyz.kisde.kisdetweaks.util.InventoryManager;
import xyz.kisde.kisdetweaks.util.InventoryProfiles;
import java.util.List;

public class InventoryToolsScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget name;
    private int top;
    public InventoryToolsScreen(Screen parent) { this.parent=parent; }
    public static void open() {
        Minecraft mc=Minecraft.getInstance();
        if (mc.player!=null && !mc.player.inventory.getCursorItem().isEmpty()) {
            InventoryManager.message("Put the carried item down before opening inventory tools"); return;
        }
        if (mc.player!=null && (mc.screen==null || mc.screen instanceof net.minecraft.client.gui.screen.inventory.menu.InventoryMenuScreen
                || mc.screen instanceof malilib.gui.config.BaseConfigScreen))
            mc.openScreen(new InventoryToolsScreen(mc.screen));
    }
    @Override public void init() {
        top=Math.max(8,(height-232)/2);
        String previous=name==null?"":name.getText();
        name=new TextFieldWidget(0,textRenderer,width/2-150, top+102,300,20);
        name.setMaxLength(64); name.setText(previous);
        buttons.clear();
        String[] labels={"Sort player inventory","Sort chest / shulker","Deposit everything","Deposit matching items","Save / overwrite profile","Apply profile","Previous profile","Next profile","Delete profile","Cancel operation","Back"};
        for (int i=0;i<labels.length;i++) {
            int x=width/2-150+(i%2)*152;
            int y=top+32+(i/2)*24;
            if(i>=4) y+=48;
            buttons.add(new ButtonWidget(i,x,y,i==10?300:148,20,labels[i]));
        }
    }
    @Override protected void buttonClicked(ButtonWidget button) {
        if (button.id<4) {
            minecraft.openScreen(parent);
            InventoryManager.start(InventoryManager.Operation.values()[button.id]);
        } else if (button.id==4) InventoryProfiles.save(name.getText());
        else if (button.id==5) { minecraft.openScreen(parent); InventoryManager.start(InventoryManager.Operation.APPLY_PROFILE,name.getText()); }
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
        else minecraft.openScreen(parent);
    }
    @Override public void render(int x,int y,float partial) {
        renderBackground();
        drawCenteredString(textRenderer,I18n.translate("kisdetweaks.inventory.title"),width/2,top,0xFFFFFF);
        drawCenteredString(textRenderer,"Inventory shortcuts: End > Hotkeys",width/2,top+14,0xBBBBBB);
        drawString(textRenderer,"Gear profile: hotbar, armor, offhand",width/2-150,top+90,0xFFFFFF);
        name.render();
        super.render(x,y,partial);
    }
    @Override protected void mouseClicked(int x,int y,int button) { name.mouseClicked(x,y,button); super.mouseClicked(x,y,button); }
    @Override protected void keyPressed(char c,int key) {
        if(key==1) minecraft.openScreen(parent);
        else if(!name.keyPressed(c,key)) super.keyPressed(c,key);
    }
    @Override public void tick() { name.tick(); }
    @Override public boolean shouldPauseGame() { return false; }
}
