import xyz.kisde.kisdetweaks.gui.InventoryToolbar;
import java.util.*;
import net.minecraft.client.gui.widget.ButtonWidget;

public class InventoryToolbarTest {
    static void check(boolean ok,String why) { if(!ok) throw new AssertionError(why); }
    public static void main(String[] args) {
        for (int screenWidth:new int[]{320,427,960}) for (int screenHeight:new int[]{240,270,540}) {
            for (boolean chest:new boolean[]{false,true}) for(boolean both:new boolean[]{false,true}) {
                int width=176,height=chest?222:166,left=(screenWidth-width)/2,top=(screenHeight-height)/2;
                List<ButtonWidget> buttons=InventoryToolbar.layout(left,top,width,height,screenWidth,screenHeight,chest,both);
                check(buttons.size()==(chest?(both?9:6):4),"Missing controls");
                Set<Integer> ids=new HashSet<>();
                for (ButtonWidget button:buttons) {
                    int size=button.id==InventoryToolbar.SETTINGS?20:10;
                    check(ids.add(button.id),"Duplicate action");
                    check(button.x>=0 && button.y>=0 && button.x+size<=screenWidth && button.y+size<=screenHeight,"Outside screen");
                    check(InventoryToolbar.contains(button,button.x,button.y) && !InventoryToolbar.contains(button,button.x+size,button.y),"Click bounds");
                    if(button.id!=InventoryToolbar.SETTINGS) {
                        check(button.x>=left && button.x+size<=left+width,"Outside inventory frame");
                        check(button.y==(chest && button.id!=1 && button.id<6?top+5:top+height-95),"Not in the matching inventory header");
                    }
                    for(ButtonWidget other:buttons) if(other!=button) {
                        int os=other.id==InventoryToolbar.SETTINGS?20:10;
                        check(!(button.x<other.x+os && other.x<button.x+size && button.y<other.y+os && other.y<button.y+size),"Overlap");
                    }
                }
                ButtonWidget sort=buttons.stream().filter(b->b.id==0).findFirst().get();
                check(sort.x==left+width-(chest?53:41),"Regular sort anchor differs from IPN");
            }
        }
        System.out.println("PASS: header anchors, both inventory sides, bounds and nonoverlap at 36 layouts");
    }
}
