package xyz.kisde.kisdetweaks.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.renderer.GlStateManager;
import java.util.ArrayList;
import java.util.List;

/** Header controls stay relative to the container, including recipe-book shifts. */
public final class InventoryToolbar {
    public static final int SIZE=10;
    public static final int SORT=0, TO_CONTAINER=1, TO_PLAYER=2, SETTINGS=3,
            COLUMNS=4, ROWS=5, PLAYER_SORT=6, PLAYER_COLUMNS=7, PLAYER_ROWS=8;
    private InventoryToolbar() {}

    public static List<GuiButton> layout(int left, int top, int width, int height,
                                        int screenWidth, int screenHeight, boolean chest, boolean bothSides) {
        List<GuiButton> buttons=new ArrayList<>();
        int right=left+width-17;
        int playerY=top+height-95;
        if (chest) {
            buttons.add(new IconButton(TO_PLAYER,right,top+5));
            buttons.add(new IconButton(TO_CONTAINER,right,playerY));
        }
        int sortRight=right-(chest?12:0), sortY=chest?top+5:playerY;
        buttons.add(new IconButton(SORT,sortRight-24,sortY));
        buttons.add(new IconButton(COLUMNS,sortRight-12,sortY));
        buttons.add(new IconButton(ROWS,sortRight,sortY));
        if (chest && bothSides) {
            buttons.add(new IconButton(PLAYER_SORT,right-36,playerY));
            buttons.add(new IconButton(PLAYER_COLUMNS,right-24,playerY));
            buttons.add(new IconButton(PLAYER_ROWS,right-12,playerY));
        }
        // Settings are anchored to the screen, independently of the inventory frame.
        buttons.add(new IconButton(SETTINGS,10,25));
        return buttons;
    }

    public static boolean contains(GuiButton button, int x, int y) {
        int size=button.id==SETTINGS?20:SIZE;
        return x>=button.x && x<button.x+size && y>=button.y && y<button.y+size;
    }

    /** Original pixel glyphs; no dependency on another mod's texture assets. */
    private static class IconButton extends GuiButton {
        IconButton(int id,int x,int y) { super(id,x,y,id==SETTINGS?20:SIZE,id==SETTINGS?20:SIZE,""); }
        @Override public void drawButton(Minecraft mc,int mouseX,int mouseY,float partial) {
            if (!visible) return;
            GlStateManager.disableLighting();
            GlStateManager.color(1,1,1,1);
            hovered=contains(this,mouseX,mouseY);
            int color=enabled?(hovered?0xFFFFFFA0:0xFF444444):0xFF888888;
            drawRect(x,y,x+width,y+height,hovered?0xFF7777AA:0xFFC6C6C6);
            drawRect(x,y,x+width,y+1,0xFFFFFFFF);
            drawRect(x,y,x+1,y+height,0xFFFFFFFF);
            drawRect(x+width-1,y,x+width,y+height,0xFF555555);
            drawRect(x,y+height-1,x+width,y+height,0xFF555555);
            if (id==SETTINGS) {
                for (int i=0;i<3;i++) {
                    drawRect(x+4,y+5+i*4,x+16,y+6+i*4,color);
                    int knob=i==1?11:6;
                    drawRect(x+knob,y+4+i*4,x+knob+2,y+7+i*4,color);
                }
            } else if (id==TO_PLAYER || id==TO_CONTAINER) {
                boolean down=id==TO_PLAYER;
                drawRect(x+4,y+2,x+6,y+8,color);
                for (int i=0;i<3;i++) {
                    int yy=down?y+5+i:y+4-i;
                    drawRect(x+2+i,yy,x+8-i,yy+1,color);
                }
            } else if (id==COLUMNS || id==PLAYER_COLUMNS) {
                for (int i=0;i<3;i++) drawRect(x+2+i*2,y+2,x+3+i*2,y+8,color);
            } else if (id==ROWS || id==PLAYER_ROWS) {
                for (int i=0;i<3;i++) drawRect(x+2,y+2+i*2,x+8,y+3+i*2,color);
            } else {
                for (int i=0;i<3;i++) drawRect(x+2,y+2+i*2,x+8-i*2,y+3+i*2,color);
            }
        }
    }
}
