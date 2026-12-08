package xyz.kisde.kisdetweaks.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextComponentString;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.mixins.Accessors.GuiContainerAccessor;
import java.util.*;

public final class InventoryManager {
    public enum Operation { SORT_INVENTORY, SORT_CONTAINER, DEPOSIT_ALL, DEPOSIT_MATCHING, APPLY_PROFILE }
    private static Container active;
    private static net.minecraft.client.gui.GuiScreen owner;
    private static int toolDelay;
    private static Operation operation;
    private static List<ItemStack> expected, profile;
    private static int steps, delay, profileIndex;
    public enum SortLayout { REGULAR, COLUMNS, ROWS }
    private static SortLayout sortLayout=SortLayout.REGULAR;
    private static boolean toPlayer, includeHotbar;
    private static List<ItemStack> sortedGoal;
    private static final Map<String,Integer> CREATIVE_ORDER=new HashMap<>();
    private static Comparator<ItemStack> order() {
        Configs.InventorySortOrder mode=Configs.Generic.INVENTORY_SORT_ORDER.getValue();
        if (CREATIVE_ORDER.isEmpty()) {
            net.minecraft.util.NonNullList<ItemStack> items=net.minecraft.util.NonNullList.create();
            net.minecraft.creativetab.CreativeTabs.SEARCH.displayAllRelevantItems(items);
            for (ItemStack item:items) CREATIVE_ORDER.putIfAbsent(itemKey(item),CREATIVE_ORDER.size());
        }
        return Comparator.comparingInt((ItemStack item)->item.isEmpty()?1:0)
                .thenComparingInt(item->item.isEmpty()?0:mode==Configs.InventorySortOrder.CREATIVE
                        ? CREATIVE_ORDER.getOrDefault(itemKey(item),Integer.MAX_VALUE)
                        :mode==Configs.InventorySortOrder.RAW_ID?net.minecraft.item.Item.getIdFromItem(item.getItem()):0)
                .thenComparing(item->item.isEmpty()?"":mode==Configs.InventorySortOrder.NAME?item.getDisplayName().toLowerCase(Locale.ROOT):net.minecraft.item.Item.REGISTRY.getNameForObject(item.getItem()).toString())
                .thenComparingInt(item->item.isEmpty()?0:item.getItemDamage())
                .thenComparing(item->item.getTagCompound()==null?"":item.getTagCompound().toString())
                .thenComparing(Comparator.comparingInt(ItemStack::getCount).reversed());
    }
    private static String itemKey(ItemStack item) {
        return net.minecraft.item.Item.REGISTRY.getNameForObject(item.getItem())+":"+item.getMetadata();
    }
    private InventoryManager() {}
    public static void message(String text) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player != null) mc.player.sendMessage(new TextComponentString("[KisdeTweaks] " + text));
    }
    public static boolean supported(Container c) {
        return c != null && (c.getClass() == ContainerPlayer.class || c.getClass() == ContainerChest.class || c.getClass() == ContainerShulkerBox.class);
    }
    public static boolean busy() { return active != null; }
    public static void cancel() { active = null; owner = null; expected = null; profile = null; sortedGoal=null; }
    public static void rejected(int windowId) {
        if (busy() && active.windowId == windowId) {
            cancel();
            message("Inventory operation stopped: server rejected a click");
        }
    }
    public static void startFromHotkey(Operation op) {
        if (Minecraft.getMinecraft().currentScreen instanceof GuiContainer) start(op);
    }
    public static void start(Operation op) { start(op, null); }
    public static void start(Operation op, String name) {
        Minecraft mc = Minecraft.getMinecraft();
        if (busy()) { message("Finish or cancel the current inventory operation first"); return; }
        if (mc.player == null || mc.playerController == null || !supported(mc.player.openContainer)
                || mc.currentScreen instanceof GuiContainerCreative || !mc.player.inventory.getItemStack().isEmpty()) {
            message("Open a supported inventory with an empty cursor first"); return;
        }
        if ((op == Operation.SORT_CONTAINER || op == Operation.DEPOSIT_ALL || op == Operation.DEPOSIT_MATCHING)
                && mc.player.openContainer == mc.player.inventoryContainer) { message("Open a chest or shulker box first"); return; }
        if (op == Operation.APPLY_PROFILE && mc.player.openContainer != mc.player.inventoryContainer) { message("Close the container before applying gear"); return; }
        profile = op == Operation.APPLY_PROFILE ? InventoryProfiles.get(name) : null;
        if (op == Operation.APPLY_PROFILE && profile == null) { message("Select a saved profile"); return; }
        sortLayout=SortLayout.REGULAR; sortedGoal=null; toPlayer=false;
        includeHotbar=Configs.Generic.INVENTORY_INCLUDE_HOTBAR.getBooleanValue();
        active = mc.player.openContainer;
        owner = mc.currentScreen;
        operation = op;
        steps = 0; delay = 0; profileIndex = 0;
        snapshot();
    }
    public static void sortInventory(boolean player,SortLayout layout) {
        if (busy()) return;
        start(player?Operation.SORT_INVENTORY:Operation.SORT_CONTAINER);
        if (busy()) sortLayout=layout;
    }
    public static void transfer(boolean destinationPlayer,boolean all,boolean hotbar) {
        if (busy()) return;
        start(all?Operation.DEPOSIT_ALL:Operation.DEPOSIT_MATCHING);
        if (busy()) { toPlayer=destinationPlayer; includeHotbar=hotbar; }
    }
    public static void sortFromHotkey(boolean player,SortLayout layout) {
        if (Minecraft.getMinecraft().currentScreen instanceof GuiContainer) sortInventory(player,layout);
    }
    public static void takeFromHotkey(boolean all) {
        if (Minecraft.getMinecraft().currentScreen instanceof GuiContainer)
            transfer(true,all,Configs.Generic.INVENTORY_INCLUDE_HOTBAR.getBooleanValue());
    }
    public static void cycleSortOrder(int direction) {
        int index=Configs.InventorySortOrder.VALUES.indexOf(Configs.Generic.INVENTORY_SORT_ORDER.getValue());
        Configs.Generic.INVENTORY_SORT_ORDER.setValue(Configs.InventorySortOrder.VALUES.get(Math.floorMod(index+direction,Configs.InventorySortOrder.VALUES.size())));
    }
    public static void toggleHoveredLock() {
        Minecraft mc = Minecraft.getMinecraft();
        if (!(mc.currentScreen instanceof GuiContainer) || mc.currentScreen instanceof GuiContainerCreative || busy()) return;
        Slot slot = ((GuiContainerAccessor) mc.currentScreen).kisdetweaks$getHoveredSlot();
        if (slot != null && slot.inventory == mc.player.inventory) InventoryProfiles.toggleLock(playerIndex(slot));
    }
    public static int playerIndex(Slot slot) {
        for (int i=0;i<41;i++) if (slot.isHere(Minecraft.getMinecraft().player.inventory,i)) return i;
        return -1;
    }
    private static boolean locked(Slot slot) {
        return slot.inventory == Minecraft.getMinecraft().player.inventory && InventoryProfiles.locked(playerIndex(slot));
    }
    private static List<Slot> slots(boolean player) {
        List<Slot> result = new ArrayList<>();
        for (Slot slot : active.inventorySlots) {
            boolean own = slot.inventory == Minecraft.getMinecraft().player.inventory;
            int index=own?playerIndex(slot):-1;
            if (own==player && (!own || index>=9 && index<36 || includeHotbar && operation!=Operation.SORT_INVENTORY && index>=0 && index<9)
                    && !locked(slot)) result.add(slot);
        }
        if (player) result.sort(Comparator.comparingInt(slot -> (playerIndex(slot)+27)%36));
        return result;
    }
    private static boolean same(ItemStack a, ItemStack b) {
        return !a.isEmpty() && !b.isEmpty() && ItemStack.areItemsEqual(a,b) && ItemStack.areItemStackTagsEqual(a,b);
    }
    private static boolean gearMatches(ItemStack a, ItemStack b) {
        return !a.isEmpty() && !b.isEmpty() && a.getItem() == b.getItem()
                && (a.isItemStackDamageable() || a.getMetadata() == b.getMetadata()) && ItemStack.areItemStackTagsEqual(a,b);
    }
    private static boolean accepts(Slot slot, ItemStack stack) {
        return stack.isEmpty() || slot.isItemValid(stack) && stack.getCount() <= slot.getItemStackLimit(stack);
    }
    private static boolean exchange(Container container, Slot a, Slot b) {
        Minecraft mc = Minecraft.getMinecraft();
        if (a == b || locked(a) || locked(b) || !a.canTakeStack(mc.player) || !b.canTakeStack(mc.player)
                || !accepts(b,a.getStack()) || !accepts(a,b.getStack()) || a.getStack().isEmpty()) return false;
        click(container,a); click(container,b);
        if (!mc.player.inventory.getItemStack().isEmpty()) click(container,a);
        if (!mc.player.inventory.getItemStack().isEmpty()) { cancel(); message("Stopped: finish the item on your cursor manually"); return false; }
        return true;
    }
    private static void click(Container container, Slot slot) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.playerController.windowClick(container.windowId,slot.slotNumber,0,ClickType.PICKUP,mc.player);
    }
    private static void snapshot() {
        expected = new ArrayList<>();
        for (Slot slot : active.inventorySlots) expected.add(slot.getStack().copy());
    }
    private static boolean unchanged() {
        if (expected == null || expected.size() != active.inventorySlots.size()) return false;
        for (int i=0;i<expected.size();i++) if (!ItemStack.areItemStacksEqual(expected.get(i),active.getSlot(i).getStack())) return false;
        return true;
    }
    public static void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.world == null) { cancel(); return; }
        if (!busy()) { replaceTool(); return; }
        if (mc.currentScreen != owner || mc.player.openContainer != active || mc.currentScreen instanceof GuiContainerCreative
                || !mc.player.inventory.getItemStack().isEmpty() || !unchanged()) { cancel(); message("Inventory changed; operation stopped"); return; }
        if (delay-- > 0) return;
        // Vanilla predicts each click locally; batch by default, with an optional server-friendly delay.
        int interval=Configs.Generic.INVENTORY_CLICK_DELAY.getIntegerValue();
        for (int batch=0;batch<(interval==0?128:1) && busy();batch++) {
            if (++steps>512) { cancel(); message("Inventory operation limit reached"); return; }
            boolean moved;
            if (operation==Operation.APPLY_PROFILE) moved=applyNext();
            else if (operation==Operation.SORT_INVENTORY || operation==Operation.SORT_CONTAINER)
                moved=sort(slots(operation==Operation.SORT_INVENTORY));
            else moved=deposit(operation==Operation.DEPOSIT_MATCHING);
            if (!busy()) return;
            if (!moved) cancel();
            else { snapshot(); delay=interval; }
        }
    }
    private static boolean sort(List<Slot> slots) {
        if (sortedGoal==null) {
            for (int i=0;i<slots.size();i++) for (int j=i+1;j<slots.size();j++) {
                Slot a=slots.get(i),b=slots.get(j);
                if (same(a.getStack(),b.getStack()) && a.getStack().getCount()<Math.min(a.getItemStackLimit(a.getStack()),a.getStack().getMaxStackSize())) {
                    if (exchange(active,b,a)) return true;
                }
            }
            sortedGoal=new ArrayList<>();
            for (Slot slot:slots) sortedGoal.add(slot.getStack().copy());
            sortedGoal.sort(order());
            // A locked hole makes the region nonrectangular; retain ordinary compact sorting there.
            boolean rectangular=slots.size()%9==0;
            for (int i=1;i<slots.size();i++) if (slots.get(i).slotNumber!=slots.get(i-1).slotNumber+1) rectangular=false;
            if (sortLayout!=SortLayout.REGULAR && rectangular) sortedGoal=grouped(sortedGoal,9,slots.size()/9,sortLayout==SortLayout.ROWS);
        }
        for (int i=0;i<slots.size();i++) {
            Slot target=slots.get(i);
            if (ItemStack.areItemStacksEqual(target.getStack(),sortedGoal.get(i))) continue;
            for (int j=i+1;j<slots.size();j++) {
                Slot source=slots.get(j);
                if (ItemStack.areItemStacksEqual(source.getStack(),sortedGoal.get(i))) {
                    if (source.getStack().isEmpty()) { if (exchange(active,target,source)) return true; }
                    else if (same(source.getStack(),target.getStack()) && target.getStack().getCount()>sortedGoal.get(i).getCount()) {
                        // PICKUP merges identical stacks; reverse the move to leave the partial stack at the target.
                        if (exchange(active,target,source)) return true;
                    } else if (exchange(active,source,target)) return true;
                }
            }
        }
        return false;
    }

    /** Pack item groups into horizontal/vertical bands, keeping each group together where space allows. */
    private static List<ItemStack> grouped(List<ItemStack> sorted,int width,int height,boolean rows) {
        if (sorted.isEmpty()) return sorted;
        List<List<ItemStack>> groups=new ArrayList<>();
        for (ItemStack stack:sorted) if (!stack.isEmpty()) {
            if (groups.isEmpty() || !same(groups.get(groups.size()-1).get(0),stack)) groups.add(new ArrayList<>());
            groups.get(groups.size()-1).add(stack);
        }
        int across=rows?width:height, down=rows?height:width;
        List<ItemStack> best=null;
        int bestBreaks=Integer.MAX_VALUE;
        for (int bands=1;bands<=across;bands++) {
            int[] bandWidths=new int[bands],offsets=new int[bands];
            for (int b=0;b<bands;b++) {
                bandWidths[b]=across/bands+(b<across%bands?1:0);
                if (b>0) offsets[b]=offsets[b-1]+bandWidths[b-1];
            }
            boolean[] used=new boolean[bands*down];
            List<ItemStack> result=new ArrayList<>(Collections.nCopies(sorted.size(),ItemStack.EMPTY));
            int breaks=0;
            boolean fits=true;
            for (List<ItemStack> group:groups) {
                List<Integer> cells=new ArrayList<>();
                // Prefer consecutive cells in one band; only fragment a group if necessary.
                for (int c=0;c<used.length && cells.isEmpty();c++) {
                    int room=0,end=c;
                    while (end<used.length && !used[end] && end/down==c/down && room<group.size()) room+=bandWidths[end++/down];
                    if (room>=group.size()) for (int k=c;k<end;k++) cells.add(k);
                }
                if (cells.isEmpty()) {
                    int room=0;
                    for (int c=0;c<used.length && room<group.size();c++) if (!used[c]) { cells.add(c); room+=bandWidths[c/down]; }
                    if (room<group.size()) { fits=false; break; }
                    breaks++;
                }
                int index=0;
                for (int cell:cells) {
                    used[cell]=true;
                    for (int dx=0;dx<bandWidths[cell/down] && index<group.size();dx++) {
                        int x=offsets[cell/down]+dx,y=cell%down;
                        result.set(rows?y*width+x:x*width+y,group.get(index++));
                    }
                }
            }
            if (fits && breaks<bestBreaks) { best=result; bestBreaks=breaks; }
            if (bestBreaks==0) break;
        }
        return best==null?sorted:best;
    }
    private static boolean deposit(boolean matchingOnly) {
        List<Slot> destinations=slots(toPlayer);
        for (Slot source:slots(!toPlayer)) {
            if (source.getStack().isEmpty()) continue;
            if (matchingOnly && destinations.stream().noneMatch(s -> same(s.getStack(),source.getStack()))) continue;
            for (int pass=0;pass<2;pass++) for (Slot dest:destinations) {
                if ((pass==0 && same(dest.getStack(),source.getStack()) && dest.getStack().getCount()<Math.min(dest.getItemStackLimit(source.getStack()),dest.getStack().getMaxStackSize()))
                        || (pass==1 && dest.getStack().isEmpty())) {
                    if (exchange(active,source,dest)) return true;
                }
            }
        }
        return false;
    }
    private static boolean applyNext() {
        Minecraft mc=Minecraft.getMinecraft();
        while (profileIndex<InventoryProfiles.GEAR_SLOTS.length) {
            int index=profileIndex++;
            Slot target=active.getSlot(InventoryProfiles.GEAR_SLOTS[index]);
            ItemStack wanted=profile.get(index);
            if (wanted.isEmpty() || locked(target) || gearMatches(target.getStack(),wanted)) continue;
            Slot best=null;
            for (Slot source:active.inventorySlots) {
                if (source.inventory!=mc.player.inventory || source==target || locked(source) || !gearMatches(source.getStack(),wanted)) continue;
                boolean reserved=false;
                for (int done=0;done<index;done++) if (source.slotNumber==InventoryProfiles.GEAR_SLOTS[done]
                        && gearMatches(source.getStack(),profile.get(done))) reserved=true;
                if (!reserved && accepts(target,source.getStack()) && accepts(source,target.getStack())
                        && (best==null || source.getStack().getItemDamage()<best.getStack().getItemDamage())) best=source;
            }
            if (best!=null && exchange(active,best,target)) return true;
            message("Missing or unavailable profile item: "+wanted.getDisplayName());
        }
        return false;
    }
    private static void replaceTool() {
        Minecraft mc=Minecraft.getMinecraft();
        if (toolDelay-- > 0) return;
        if (mc.playerController == null || !Configs.Generic.INVENTORY_TOOL_REPLACE.getBooleanValue() || mc.currentScreen!=null
                || mc.player.openContainer!=mc.player.inventoryContainer || !mc.player.inventory.getItemStack().isEmpty()) return;
        int hotbar=mc.player.inventory.currentItem;
        for (int targetId : new int[] {36+hotbar,45}) {
            Slot target=mc.player.inventoryContainer.getSlot(targetId);
            ItemStack tool=target.getStack();
            if (tool.isEmpty() || !tool.isItemStackDamageable() || locked(target)
                    || tool.getMaxDamage()-tool.getItemDamage()>Configs.Generic.INVENTORY_TOOL_THRESHOLD.getIntegerValue()) continue;
            Slot best=null;
            for (int i=9;i<36;i++) {
                Slot source=mc.player.inventoryContainer.getSlot(i);
                if (!locked(source) && gearMatches(source.getStack(),tool) && source.getStack().getItemDamage()<tool.getItemDamage()
                        && source.getStack().getMaxDamage()-source.getStack().getItemDamage()>Configs.Generic.INVENTORY_TOOL_THRESHOLD.getIntegerValue()
                        && (best==null || source.getStack().getItemDamage()<best.getStack().getItemDamage())) best=source;
            }
            if (best!=null) {
                if (targetId==45) exchange(mc.player.inventoryContainer,best,target);
                else mc.playerController.windowClick(0,best.slotNumber,hotbar,ClickType.SWAP,mc.player);
                toolDelay=20;
                return;
            }
        }
    }
}
