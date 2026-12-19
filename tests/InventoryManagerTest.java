import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.player.*;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.ITextComponent;
import xyz.kisde.kisdetweaks.util.*;
import xyz.kisde.kisdetweaks.config.Configs;
import sun.misc.Unsafe;
import xyz.kisde.kisdetweaks.mixins.Fixes.MixinInventoryTools;
import xyz.kisde.kisdetweaks.mixins.Accessors.GuiContainerAccessor;
import xyz.kisde.kisdetweaks.gui.InventoryToolbar;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.*;

/** Exercises actual vanilla Container.slotClick; no Minecraft window or network required. */
public class InventoryManagerTest {
    static Unsafe unsafe;
    static Minecraft mc;
    static TestPlayer player;
    static class TestPlayer extends EntityPlayerSP {
        TestPlayer() { super(null,null,null,null,null); }
        @Override public void sendMessage(ITextComponent message) { System.out.println(message.getUnformattedText()); }
    }
    static class Controller extends PlayerControllerMP {
        int clicks;
        Controller() { super(mc,null); }
        @Override public ItemStack windowClick(int window,int slot,int button,ClickType type,EntityPlayer p) {
            clicks++;
            return p.openContainer.slotClick(slot,button,type,p);
        }
    }
    static class ToolbarScreen extends MixinInventoryTools implements GuiContainerAccessor {
        public boolean kisdetweaks$checkHotbarKeys(int key) { return false; }
        public Slot kisdetweaks$getSlotAtPosition(int x,int y) { return player.inventoryContainer.getSlot(9); }
        public void kisdetweaks$handleMouseClick(Slot slotIn,int slotId,int mouseButton,ClickType type) {}
        public Slot kisdetweaks$getHoveredSlot() { return player.inventoryContainer.getSlot(9); }
        public Container kisdetweaks$getInventorySlots() { return player.inventoryContainer; }
    }
    static void callback(Object screen,String name,CallbackInfo ci,int x,int y) throws Exception {
        callback(screen,name,ci,x,y,0);
    }
    static void callback(Object screen,String name,CallbackInfo ci,int x,int y,int button) throws Exception {
        java.lang.reflect.Method method=MixinInventoryTools.class.getDeclaredMethod(name,int.class,int.class,int.class,CallbackInfo.class);
        method.setAccessible(true); method.invoke(screen,x,y,button,ci);
    }
    static void set(Object object,Class<?> type,String name,Object value) throws Exception {
        Field field=type.getDeclaredField(name); field.setAccessible(true); field.set(object,value);
    }
    static void check(boolean ok,String why) { if(!ok) throw new AssertionError(why); }
    static void run(InventoryManager.Operation op) {
        InventoryManager.start(op);
        for(int i=0;i<1800 && InventoryManager.busy();i++) InventoryManager.tick();
        check(!InventoryManager.busy(),"operation did not finish");
        check(player.inventory.getItemStack().isEmpty(),"cursor not empty");
    }
    static Map<String,Integer> totals() {
        Map<String,Integer> totals=new TreeMap<>();
        for(Slot slot:player.openContainer.inventorySlots) {
            ItemStack s=slot.getStack(); if(s.isEmpty()) continue;
            String key=net.minecraft.item.Item.REGISTRY.getNameForObject(s.getItem()).toString()+":"+s.getMetadata()+":"+s.getTagCompound();
            totals.merge(key,s.getCount(),Integer::sum);
        }
        return totals;
    }
    public static void main(String[] args) throws Exception {
        Field f=Unsafe.class.getDeclaredField("theUnsafe"); f.setAccessible(true); unsafe=(Unsafe)f.get(null);
        Bootstrap.register();
        mc=(Minecraft)unsafe.allocateInstance(Minecraft.class);
        set(null,Minecraft.class,"instance",mc);
        set(mc,Minecraft.class,"gameDir",Files.createTempDirectory("kisde-inventory-test").toFile());
        player=(TestPlayer)unsafe.allocateInstance(TestPlayer.class);
        set(player,EntityPlayer.class,"inventory",new InventoryPlayer(player));
        set(player,EntityPlayer.class,"capabilities",new PlayerCapabilities());
        player.inventoryContainer=new ContainerPlayer(player.inventory,true,player);
        player.openContainer=player.inventoryContainer;
        mc.player=player; mc.world=(WorldClient)unsafe.allocateInstance(WorldClient.class); mc.playerController=new Controller();
        java.lang.reflect.Method swapMatching = xyz.kisde.kisdetweaks.mixins.Fixes.MixinInputDispatcher.class
                .getDeclaredMethod("kisdetweaks$swapMatchingStacks", Minecraft.class, Slot.class, Slot.class, int.class);
        swapMatching.setAccessible(true);
        player.inventory.setInventorySlotContents(0,new ItemStack(Items.STICK,17));
        player.inventory.setInventorySlotContents(9,new ItemStack(Items.APPLE,6));
        player.inventory.setInventorySlotContents(40,new ItemStack(Items.APPLE,20));
        check((Boolean) swapMatching.invoke(null,mc,player.inventoryContainer.getSlot(9),
                player.inventoryContainer.getSlot(45),player.inventoryContainer.windowId),"offhand swap failed");
        check(player.inventory.getStackInSlot(9).getCount()==20 && player.inventory.getStackInSlot(40).getCount()==6,
                "offhand swap merged matching stacks");
        check(player.inventory.getStackInSlot(0).getItem()==Items.STICK && player.inventory.getStackInSlot(0).getCount()==17
                && player.inventory.getItemStack().isEmpty(),"offhand swap did not restore the hotbar or cursor");
        player.inventory.setInventorySlotContents(40,ItemStack.EMPTY);
        player.inventory.setInventorySlotContents(9,new ItemStack(Items.APPLE,20));
        player.inventory.setInventorySlotContents(10,new ItemStack(Items.APPLE,50));
        ItemStack named=new ItemStack(Items.APPLE,3); named.setStackDisplayName("Keep my NBT");
        player.inventory.setInventorySlotContents(11,named);
        InventoryProfiles.toggleLock(0); InventoryProfiles.toggleLock(12);
        Configs.Generic.INVENTORY_SORT_ORDER.setValue(Configs.InventorySortOrder.IDENTIFIER);
        Map<String,Integer> before=totals(); run(InventoryManager.Operation.SORT_INVENTORY);
        check(player.inventory.getStackInSlot(9).getCount()==64 && player.inventory.getStackInSlot(10).getCount()==6,"main stacks not compacted");
        check(totals().equals(before),"sorting changed item totals or NBT");
        check(player.inventory.getStackInSlot(0).getCount()==17,"locked occupied slot moved");
        check(player.inventory.getStackInSlot(12).isEmpty(),"locked empty slot filled");
        InventoryBasic chest=new InventoryBasic("Test",false,27);
        chest.setInventorySlotContents(0,new ItemStack(Items.APPLE,1));
        player.openContainer=new ContainerChest(player.inventory,chest,player);
        Controller controller = (Controller) mc.playerController;
        int clicksBeforeDrop = controller.clicks;
        xyz.kisde.kisdetweaks.util.autoInventoryProcess.DropPlayerInventory.dropInventory();
        check(controller.clicks == clicksBeforeDrop,"player drop clicked a foreign container");
        before=totals(); run(InventoryManager.Operation.DEPOSIT_MATCHING);
        check(totals().equals(before),"matching transfer changed totals");
        check(player.inventory.getStackInSlot(0).getCount()==17,"transfer moved locked item");
        int apples=0; for(int i=0;i<27;i++) if(chest.getStackInSlot(i).getItem()==Items.APPLE) apples+=chest.getStackInSlot(i).getCount();
        check(apples==71,"matching transfer missed items or matched different NBT");
        before=totals(); run(InventoryManager.Operation.DEPOSIT_ALL);
        check(totals().equals(before),"deposit all changed totals");
        before=totals(); run(InventoryManager.Operation.SORT_CONTAINER);
        check(totals().equals(before),"container sort changed totals");
        player.openContainer=player.inventoryContainer;
        InventoryProfiles.toggleLock(0);
        player.inventory.setInventorySlotContents(1,new ItemStack(Items.DIAMOND_PICKAXE));
        InventoryProfiles.save("Mining");
        player.inventory.setInventorySlotContents(1,ItemStack.EMPTY);
        player.inventory.setInventorySlotContents(20,new ItemStack(Items.DIAMOND_PICKAXE,1,20));
        before=totals(); InventoryManager.start(InventoryManager.Operation.APPLY_PROFILE,"Mining");
        for(int i=0;i<1800 && InventoryManager.busy();i++) InventoryManager.tick();
        check(player.inventory.getStackInSlot(1).getItem()==Items.DIAMOND_PICKAXE,"gear not restored");
        check(totals().equals(before),"profile created or lost items");
        player.inventory.currentItem=1;
        player.inventory.setInventorySlotContents(1,new ItemStack(Items.DIAMOND_PICKAXE,1,1558));
        player.inventory.setInventorySlotContents(21,new ItemStack(Items.DIAMOND_PICKAXE));
        Configs.Generic.INVENTORY_TOOL_REPLACE.setBooleanValue(true);
        before=totals(); InventoryManager.tick();
        check(player.inventory.getStackInSlot(1).getItemDamage()==0,"tool not replaced");
        check(totals().equals(before),"replacement changed totals");
        InventoryManager.start(InventoryManager.Operation.SORT_INVENTORY);
        player.inventory.setInventorySlotContents(25,new ItemStack(Items.BREAD));
        InventoryManager.tick(); check(!InventoryManager.busy(),"external change did not cancel");
        InventoryManager.start(InventoryManager.Operation.SORT_INVENTORY);
        InventoryManager.rejected(player.openContainer.windowId + 1);
        check(InventoryManager.busy(),"unrelated window rejection cancelled operation");
        InventoryManager.rejected(player.openContainer.windowId);
        check(!InventoryManager.busy(),"active window rejection did not cancel");
        // Locked tool sources must not be consumed, including an offhand replacement.
        player.inventory.setInventorySlotContents(40,new ItemStack(Items.IRON_PICKAXE,1,249));
        player.inventory.setInventorySlotContents(22,new ItemStack(Items.IRON_PICKAXE));
        InventoryProfiles.toggleLock(22);
        for(int i=0;i<25;i++) InventoryManager.tick();
        check(player.inventory.getStackInSlot(40).getItemDamage()==249,"locked replacement moved");
        InventoryProfiles.toggleLock(22);
        before=totals();
        for(int i=0;i<25;i++) InventoryManager.tick();
        check(player.inventory.getStackInSlot(40).getItemDamage()==0,"offhand tool not replaced");
        check(totals().equals(before),"offhand replacement lost items");
        Configs.Generic.INVENTORY_TOOL_REPLACE.setBooleanValue(false);
        for(int seed=0;seed<25;seed++) {
            Random random=new Random(seed);
            for(int i=0;i<36;i++) player.inventory.setInventorySlotContents(i,ItemStack.EMPTY);
            for(int i=0;i<36;i++) if(i!=12) {
                ItemStack stack=new ItemStack(i%2==0?Items.APPLE:Items.STICK,1+random.nextInt(64));
                if(i%5==0) stack.setStackDisplayName("NBT "+i);
                player.inventory.setInventorySlotContents(i,stack);
            }
            List<ItemStack> hotbar=new ArrayList<>();
            for(int i=0;i<9;i++) hotbar.add(player.inventory.getStackInSlot(i).copy());
            before=totals(); run(InventoryManager.Operation.SORT_INVENTORY);
            for(int i=0;i<9;i++) check(ItemStack.areItemStacksEqual(hotbar.get(i),player.inventory.getStackInSlot(i)),"sort rearranged hotbar");
            check(totals().equals(before),"random sort changed items at seed "+seed);
            String previous="";
            for(int i=9;i<36;i++) if(i!=12) {
                ItemStack stack=player.inventory.getStackInSlot(i);
                String key=stack.isEmpty()?"~":net.minecraft.item.Item.REGISTRY.getNameForObject(stack.getItem())+":"+stack.getMetadata()+":"+(stack.getTagCompound()==null?"":stack.getTagCompound().toString());
                check(previous.compareTo(key)<=0,"inventory not sorted at seed "+seed+" slot "+i);
                previous=key;
            }
            check(player.inventory.getStackInSlot(12).isEmpty(),"random sort filled locked slot");
        }
        ToolbarScreen screen=(ToolbarScreen)unsafe.allocateInstance(ToolbarScreen.class);
        set(screen,GuiScreen.class,"mc",mc);screen.width=320;screen.height=240;
        set(screen,MixinInventoryTools.class,"guiLeft",72);set(screen,MixinInventoryTools.class,"guiTop",37);
        set(screen,MixinInventoryTools.class,"xSize",176);set(screen,MixinInventoryTools.class,"ySize",166);
        set(screen,MixinInventoryTools.class,"inventorySlots",player.inventoryContainer);
        set(screen,MixinInventoryTools.class,"kisdetweaks$consumedButtons",new BitSet());
        GuiButton sortButton=InventoryToolbar.layout(72,37,176,166,320,240,false,false).get(0);
        player.inventory.setItemStack(new ItemStack(Items.APPLE,5));
        CallbackInfo press=new CallbackInfo("mouseClicked",true);
        callback(screen,"kisdetweaks$clickButtons",press,sortButton.x+1,sortButton.y+1);
        check(press.isCancelled(),"toolbar press reached vanilla with carried items");
        check(player.inventory.getItemStack().getCount()==5,"toolbar changed cursor stack");
        CallbackInfo unrelatedRelease=new CallbackInfo("mouseReleased",true);
        callback(screen,"kisdetweaks$releaseButton",unrelatedRelease,100,100,1);
        check(!unrelatedRelease.isCancelled(),"toolbar swallowed a different button's release");
        CallbackInfo release=new CallbackInfo("mouseReleased",true);
        callback(screen,"kisdetweaks$releaseButton",release,sortButton.x+1,sortButton.y+1);
        check(release.isCancelled(),"toolbar release could drop cursor items");
        player.inventory.setItemStack(ItemStack.EMPTY);
        // Selection is opt-in, and uses the configured modifier rather than a hardcoded Alt check.
        xyz.kisde.kisdetweaks.config.Hotkeys.INVENTORY_LOCK_MODIFIER.getKeyBind().clearKeys();
        InventoryProfiles.setLocked(9,false);
        CallbackInfo plainClick=new CallbackInfo("mouseClicked",true);
        callback(screen,"kisdetweaks$clickButtons",plainClick,100,100);
        check(!plainClick.isCancelled() && !InventoryProfiles.locked(9),"unbound selection consumed a normal click");
        xyz.kisde.kisdetweaks.config.Hotkeys.INVENTORY_LOCK_MODIFIER.getKeyBind().setValueFromString("R_CTRL");
        check(xyz.kisde.kisdetweaks.config.Hotkeys.INVENTORY_LOCK_MODIFIER.getKeyBind().matches(org.lwjgl.input.Keyboard.KEY_RCONTROL),"selection modifier could not be rebound");
        set(xyz.kisde.kisdetweaks.config.Hotkeys.INVENTORY_LOCK_MODIFIER.getKeyBind(),fi.dy.masa.malilib.input.KeyBindImpl.class,"pressed",true);
        CallbackInfo configuredClick=new CallbackInfo("mouseClicked",true);
        callback(screen,"kisdetweaks$clickButtons",configuredClick,100,100);
        check(configuredClick.isCancelled() && InventoryProfiles.locked(9),"configured selection did not lock slot");
        callback(screen,"kisdetweaks$releaseButton",new CallbackInfo("mouseReleased",true),100,100);
        xyz.kisde.kisdetweaks.config.Hotkeys.INVENTORY_LOCK_MODIFIER.getKeyBind().clearKeys();
        CallbackInfo clearedClick=new CallbackInfo("mouseClicked",true);
        callback(screen,"kisdetweaks$clickButtons",clearedClick,100,100);
        check(!clearedClick.isCancelled(),"cleared selection binding remained active");
        set(xyz.kisde.kisdetweaks.config.Hotkeys.INVENTORY_LOCK_MODIFIER.getKeyBind(),fi.dy.masa.malilib.input.KeyBindImpl.class,"pressed",false);
        xyz.kisde.kisdetweaks.config.Hotkeys.INVENTORY_LOCK_MODIFIER.getKeyBind().clearKeys();
        for(fi.dy.masa.malilib.config.option.HotkeyConfig key:new fi.dy.masa.malilib.config.option.HotkeyConfig[]{
                xyz.kisde.kisdetweaks.config.Hotkeys.INVENTORY_LOCK_MODIFIER,xyz.kisde.kisdetweaks.config.Hotkeys.INVENTORY_MOVE_ALL_MODIFIER,
                xyz.kisde.kisdetweaks.config.Hotkeys.INVENTORY_HOTBAR_MODIFIER,xyz.kisde.kisdetweaks.config.Hotkeys.SORT_INVENTORY_COLUMNS,
                xyz.kisde.kisdetweaks.config.Hotkeys.SORT_INVENTORY_ROWS,xyz.kisde.kisdetweaks.config.Hotkeys.TAKE_ALL,
                xyz.kisde.kisdetweaks.config.Hotkeys.TAKE_MATCHING,xyz.kisde.kisdetweaks.config.Hotkeys.CANCEL_INVENTORY_OPERATION})
            check(xyz.kisde.kisdetweaks.config.Hotkeys.HOTKEY_LIST.contains(key),"inventory shortcut not registered");
        // Repeated drag visits keep the same lock state instead of toggling it back.
        InventoryProfiles.setLocked(9,true); InventoryProfiles.setLocked(9,true);
        check(InventoryProfiles.locked(9),"drag revisits unlocked slot");
        InventoryProfiles.setLocked(9,false); InventoryProfiles.setLocked(9,false);
        check(!InventoryProfiles.locked(9),"unlock drag relocked slot");
        for(int i=0;i<41;i++) { player.inventory.setInventorySlotContents(i,ItemStack.EMPTY); InventoryProfiles.setLocked(i,false); }
        chest.clear(); chest.setInventorySlotContents(0,new ItemStack(Items.APPLE,30));
        chest.setInventorySlotContents(1,new ItemStack(Items.STICK,20));
        player.inventory.setInventorySlotContents(9,new ItemStack(Items.APPLE,60));
        player.inventory.setInventorySlotContents(0,new ItemStack(Items.STICK,1));
        player.openContainer=new ContainerChest(player.inventory,chest,player);
        before=totals(); InventoryManager.transfer(true,false,false);
        for(int i=0;i<1800 && InventoryManager.busy();i++) InventoryManager.tick();
        check(chest.getStackInSlot(0).isEmpty() && chest.getStackInSlot(1).getCount()==20,"take matching used hotbar or missed matches");
        check(totals().equals(before),"reverse matching lost items");
        before=totals(); InventoryManager.transfer(true,true,false);
        for(int i=0;i<1800 && InventoryManager.busy();i++) InventoryManager.tick();
        check(chest.isEmpty() && totals().equals(before),"take all failed");
        before=totals(); InventoryManager.transfer(false,true,false);
        for(int i=0;i<1800 && InventoryManager.busy();i++) InventoryManager.tick();
        check(player.inventory.getStackInSlot(0).getCount()==1 && totals().equals(before),"default deposit moved hotbar");
        InventoryManager.transfer(false,true,true);
        for(int i=0;i<1800 && InventoryManager.busy();i++) InventoryManager.tick();
        check(player.inventory.getStackInSlot(0).isEmpty(),"include hotbar ignored");
        player.openContainer=player.inventoryContainer;
        for(InventoryManager.SortLayout layout:InventoryManager.SortLayout.values()) {
            for(int i=0;i<36;i++) player.inventory.setInventorySlotContents(i,ItemStack.EMPTY);
            player.inventory.setInventorySlotContents(9,new ItemStack(Items.STICK,64));
            player.inventory.setInventorySlotContents(10,new ItemStack(Items.APPLE,64));
            player.inventory.setInventorySlotContents(11,new ItemStack(Items.APPLE,64));
            player.inventory.setInventorySlotContents(12,new ItemStack(Items.BREAD,64));
            before=totals(); InventoryManager.sortInventory(true,layout); InventoryManager.tick();
            check(!InventoryManager.busy(),"small sort has unnecessary delay");
            check(before.equals(totals()),"layout lost NBT/items");
            check(player.inventory.getStackInSlot(9).getItem()==Items.APPLE,"layout order");
            int second=layout==InventoryManager.SortLayout.COLUMNS?18:10;
            check(player.inventory.getStackInSlot(second).getItem()==Items.APPLE,"layout did not group apples");
            if(layout==InventoryManager.SortLayout.ROWS) check(player.inventory.getStackInSlot(18).getItem()==Items.BREAD,"row groups missing");
            if(layout==InventoryManager.SortLayout.REGULAR) check(player.inventory.getStackInSlot(11).getItem()==Items.BREAD,"regular compact order");
            before=totals(); InventoryManager.sortInventory(true,layout); InventoryManager.tick();
            check(!InventoryManager.busy() && totals().equals(before),"layout not idempotent");
        }
        for(InventoryManager.SortLayout layout:InventoryManager.SortLayout.values()) for(int seed=0;seed<40;seed++) {
            Random random=new Random(seed);
            for(int i=9;i<36;i++) {
                ItemStack stack=random.nextInt(5)==0?ItemStack.EMPTY:new ItemStack(new net.minecraft.item.Item[]{Items.APPLE,Items.BREAD,Items.STICK,Items.POTATO}[random.nextInt(4)],1+random.nextInt(64));
                if(!stack.isEmpty() && i%7==0) stack.setStackDisplayName("NBT "+i);
                player.inventory.setInventorySlotContents(i,stack);
            }
            before=totals(); InventoryManager.sortInventory(true,layout);
            for(int t=0;t<1800 && InventoryManager.busy();t++) InventoryManager.tick();
            check(!InventoryManager.busy() && before.equals(totals()),"random grouping changed items: "+layout+seed);
            Field steps=InventoryManager.class.getDeclaredField("steps"); steps.setAccessible(true);
            check(steps.getInt(null)<=512,"grouped sort hit operation limit: "+layout+seed);
            List<ItemStack> once=new ArrayList<>();
            for(int i=9;i<36;i++) once.add(player.inventory.getStackInSlot(i).copy());
            InventoryManager.sortInventory(true,layout);
            for(int t=0;t<1800 && InventoryManager.busy();t++) InventoryManager.tick();
            for(int i=9;i<36;i++) check(ItemStack.areItemStacksEqual(once.get(i-9),player.inventory.getStackInSlot(i)),"grouped sort not stable: "+layout+seed);
        }
        for(int i=9;i<36;i++) player.inventory.setInventorySlotContents(i,ItemStack.EMPTY);
        player.inventory.setInventorySlotContents(9,new ItemStack(Items.APPLE));
        player.inventory.setInventorySlotContents(10,new ItemStack(net.minecraft.init.Blocks.STONE));
        Configs.Generic.INVENTORY_SORT_ORDER.setValue(Configs.InventorySortOrder.CREATIVE);
        run(InventoryManager.Operation.SORT_INVENTORY);
        check(player.inventory.getStackInSlot(9).getItem()==net.minecraft.item.Item.getItemFromBlock(net.minecraft.init.Blocks.STONE),"creative order not used");
        Configs.Generic.INVENTORY_SORT_ORDER.setValue(Configs.InventorySortOrder.IDENTIFIER);
        java.io.File saved=new java.io.File(mc.gameDir,"config/kisdetweaks-inventory.dat");
        check(saved.isFile(),"profile not persisted");
        net.minecraft.nbt.NBTTagCompound persisted=net.minecraft.nbt.CompressedStreamTools.read(saved);
        check(persisted.getTagList("Profiles",10).tagCount()==1,"saved profile missing");
        java.nio.file.Path blockedTemp=Files.createDirectory(new java.io.File(saved.getPath()+".tmp").toPath());
        InventoryProfiles.save("Failed save");
        check(!InventoryProfiles.names().contains("Failed save"),"failed save left a profile in memory");
        InventoryProfiles.save("Mining");
        check(InventoryProfiles.get("Mining").get(1).getItem()==Items.DIAMOND_PICKAXE,"failed overwrite lost original gear");
        check(!InventoryProfiles.delete("Mining") && InventoryProfiles.names().contains("Mining"),"failed delete removed a profile");
        InventoryProfiles.setLocked(9,true);
        check(!InventoryProfiles.locked(9),"failed lock changed slot state");
        Files.delete(blockedTemp);
        InventoryProfiles.delete("Mining");
        check(InventoryProfiles.names().isEmpty(),"profile not deleted");
        check(new java.io.File(saved.getPath()+".bak").isFile(),"previous profiles not backed up");
        byte[] corrupt={1,2,3,4};
        Files.write(saved.toPath(),corrupt);
        set(null,InventoryProfiles.class,"loaded",false);
        InventoryProfiles.names();
        InventoryProfiles.save("Must not overwrite");
        check(Arrays.equals(Files.readAllBytes(saved.toPath()),corrupt),"corrupt data overwritten");
        System.out.println("PASS: 145 random sorts, row/column grouping, both transfer directions, hotbar preservation, locks, NBT, gear, tools and cancellation");
    }
}
