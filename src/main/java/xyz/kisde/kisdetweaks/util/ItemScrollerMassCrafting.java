package xyz.kisde.kisdetweaks.util;

import fi.dy.masa.malilib.input.Keys;
import fi.dy.masa.malilib.util.data.IntRange;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerPlayer;
import net.minecraft.inventory.ContainerWorkbench;
import net.minecraft.inventory.InventoryCraftResult;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.inventory.Slot;
import net.minecraft.inventory.SlotCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.mixins.Accessors.GuiContainerAccessor;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class ItemScrollerMassCrafting {
    public static final int MAX_RESYNC_WAIT_TICKS = 20;
    private static final int MAX_MASS_CRAFT_CYCLES = 40;
    private static final int MAX_DROP_CRAFTS_PER_CYCLE = 64;
    private static final int MAX_SHIFT_CRAFTS = 1024;
    private static final int MAX_DROP_WHILE_HAS_ITEM = 256;

    private static int awaitingResyncWindowId = Integer.MIN_VALUE;
    private static int awaitingResyncTicks = 0;

    private static boolean bridgeInitialized;
    private static Method getFirstOutputSlotMethod;
    private static Method getCraftingGridSlotsMethod;
    private static Field recipeStorageInstanceField;
    private static Method recipeStorageGetInstanceMethod;
    private static Method getSelectedRecipeMethod;
    private static Method getRecipeMethod;

    @FunctionalInterface
    public interface SlotClicker {
        void click(int slotNum, int mouseButton, ClickType type);
    }

    private static final class ItemKey {
        final ItemStack stack;
        final Item item;
        final int meta;
        final NBTTagCompound tag;

        ItemKey(ItemStack stack) {
            this.stack = stack.copy();
            this.item = this.stack.getItem();
            this.meta = this.stack.getMetadata();
            NBTTagCompound compound = this.stack.getTagCompound();
            this.tag = compound != null ? compound.copy() : null;
        }

        @Override
        public int hashCode() {
            int result = System.identityHashCode(item);
            result = 31 * result + meta;
            result = 31 * result + (tag != null ? tag.hashCode() : 0);
            return result;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (!(obj instanceof ItemKey)) return false;
            ItemKey other = (ItemKey) obj;
            return this.item == other.item && this.meta == other.meta && Objects.equals(this.tag, other.tag);
        }
    }

    private ItemScrollerMassCrafting() {}

    public static void onTransactionRejected(int windowId) {
        awaitingResyncWindowId = windowId;
        awaitingResyncTicks = MAX_RESYNC_WAIT_TICKS;
    }

    public static void onWindowItems(int windowId) {
        if (awaitingResyncWindowId == windowId) {
            clearResyncState();
        }
    }

    public static void clearResyncState() {
        awaitingResyncWindowId = Integer.MIN_VALUE;
        awaitingResyncTicks = 0;
    }

    public static boolean isAwaitingResync(int windowId) {
        if (awaitingResyncWindowId == Integer.MIN_VALUE) {
            return false;
        }
        if (awaitingResyncWindowId != windowId) {
            clearResyncState();
            return false;
        }
        if (--awaitingResyncTicks <= 0) {
            clearResyncState();
            return false;
        }
        return true;
    }

    public static SlotClicker minecraftClicker(GuiContainer gui, Minecraft mc) {
        return (slotNum, mouseButton, type) -> {
            Container container = gui.inventorySlots;
            if (slotNum >= 0 && slotNum < container.inventorySlots.size()) {
                ((GuiContainerAccessor) gui).kisdetweaks$handleMouseClick(
                        container.getSlot(slotNum), slotNum, mouseButton, type);
            } else if (mc.playerController != null && mc.player != null) {
                mc.playerController.windowClick(container.windowId, slotNum, mouseButton, type, mc.player);
            }
        };
    }

    public static boolean areStacksEqualIgnoreCount(ItemStack a, ItemStack b) {
        boolean aEmpty = a == null || a.isEmpty();
        boolean bEmpty = b == null || b.isEmpty();
        if (aEmpty || bEmpty) {
            return aEmpty == bEmpty;
        }
        return ItemStack.areItemsEqual(a, b) && ItemStack.areItemStackTagsEqual(a, b);
    }

    public static ItemStack[] effectiveRecipeItems(StoredCraftingRecipe recipe, GuiContainer gui, World world) {
        return Configs.Fixes.ITEM_SCROLLER_CRAFTING_FIX.getBooleanValue() && gui instanceof GuiInventory
                ? recipe.getInventoryRecipeItems(world)
                : recipe.getRecipeItems();
    }

    private static Map<ItemKey, List<Integer>> groupRecipeSlots(ItemStack[] recipeItems, IntRange gridRange) {
        Map<ItemKey, List<Integer>> grouped = new LinkedHashMap<>();
        int limit = Math.min(recipeItems.length, gridRange.getLength());
        for (int i = 0; i < limit; i++) {
            ItemStack item = recipeItems[i];
            if (item == null || item.isEmpty()) continue;
            grouped.computeIfAbsent(new ItemKey(item), k -> new ArrayList<>()).add(gridRange.getFirst() + i);
        }
        return grouped;
    }

    private static boolean isValidGridRange(Container container, IntRange gridRange) {
        return container != null && gridRange != null
                && gridRange.getFirst() >= 0
                && gridRange.getLength() > 0
                && gridRange.getLast() < container.inventorySlots.size();
    }

    public static boolean isGridSlotsMatchingRecipe(ItemStack[] recipeItems, Container container, IntRange gridRange) {
        if (recipeItems == null || !isValidGridRange(container, gridRange)
                || recipeItems.length == 0 || recipeItems.length > gridRange.getLength()) {
            return false;
        }
        int length = gridRange.getLength();
        int first = gridRange.getFirst();
        for (int i = 0; i < length; i++) {
            ItemStack expected = i < recipeItems.length ? recipeItems[i] : ItemStack.EMPTY;
            Slot slot = container.getSlot(first + i);
            if (slot == null) return false;
            ItemStack actual = slot.getStack();
            if (expected == null || expected.isEmpty()) {
                if (actual != null && !actual.isEmpty()) return false;
            } else {
                if (actual == null || actual.isEmpty() || !areStacksEqualIgnoreCount(expected, actual)) {
                    return false;
                }
            }
        }
        return true;
    }

    public static boolean matchesCraftingManagerResult(Container container, IntRange gridRange,
            ItemStack expectedResult, World world) {
        if (world == null || !isValidGridRange(container, gridRange)) {
            return true;
        }
        int length = gridRange.getLength();
        int dim;
        if (length == 9) {
            dim = 3;
        } else if (length == 4) {
            dim = 2;
        } else {
            return true;
        }
        InventoryCrafting grid = new InventoryCrafting(StoredCraftingRecipe.PREVIEW_CONTAINER, dim, dim);
        int first = gridRange.getFirst();
        for (int i = 0; i < length; i++) {
            Slot slot = container.getSlot(first + i);
            ItemStack stack = slot != null ? slot.getStack() : ItemStack.EMPTY;
            grid.setInventorySlotContents(i, stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
        }
        ItemStack matched = CraftingManager.findMatchingResult(grid, world);
        return !matched.isEmpty() && areStacksEqualIgnoreCount(matched, expectedResult);
    }

    public static boolean isCraftingOutputValid(ItemStack[] recipeItems, ItemStack expectedResult,
            Container container, Slot outputSlot, IntRange gridRange, World world) {
        if (expectedResult == null || expectedResult.isEmpty() || outputSlot == null || !outputSlot.getHasStack()) {
            return false;
        }
        if (!areStacksEqualIgnoreCount(outputSlot.getStack(), expectedResult)) {
            return false;
        }
        return isGridSlotsMatchingRecipe(recipeItems, container, gridRange)
                && matchesCraftingManagerResult(container, gridRange, expectedResult, world);
    }

    public static boolean isGridMatchingResult(Container container, Slot outputSlot, IntRange gridRange,
            ItemStack expectedResult, World world) {
        if (expectedResult == null || expectedResult.isEmpty() || outputSlot == null || !outputSlot.getHasStack()) {
            return false;
        }
        if (!areStacksEqualIgnoreCount(outputSlot.getStack(), expectedResult)) {
            return false;
        }
        return matchesCraftingManagerResult(container, gridRange, expectedResult, world);
    }

    public static boolean clearCursor(GuiContainer gui, Minecraft mc) {
        if (gui == null || mc == null || mc.player == null) {
            return false;
        }
        return clearCursor(gui.inventorySlots, mc.player, minecraftClicker(gui, mc));
    }

    public static boolean clearCursor(Container container, EntityPlayer player, SlotClicker clicker) {
        if (container == null || player == null || clicker == null) {
            return false;
        }
        ItemStack cursor = player.inventory.getItemStack();
        if (cursor == null || cursor.isEmpty()) {
            return true;
        }

        for (Slot slot : container.inventorySlots) {
            if (!isPlayerMainOrHotbarSlot(slot, player)) continue;
            if (!slot.getHasStack() && slot.isItemValid(cursor)) {
                clicker.click(slot.slotNumber, 0, ClickType.PICKUP);
                cursor = player.inventory.getItemStack();
                if (cursor == null || cursor.isEmpty()) {
                    return true;
                }
                break;
            }
        }

        for (Slot slot : container.inventorySlots) {
            cursor = player.inventory.getItemStack();
            if (cursor == null || cursor.isEmpty()) {
                return true;
            }
            if (!isPlayerMainOrHotbarSlot(slot, player) || !slot.getHasStack()) continue;
            ItemStack slotStack = slot.getStack();
            int limit = Math.min(cursor.getMaxStackSize(), slot.getSlotStackLimit());
            if (areStacksEqualIgnoreCount(slotStack, cursor) && slotStack.getCount() < limit) {
                clicker.click(slot.slotNumber, 0, ClickType.PICKUP);
                ItemStack after = player.inventory.getItemStack();
                if (after == null || after.isEmpty()) {
                    return true;
                }
                if (!areStacksEqualIgnoreCount(after, cursor)) {
                    break;
                }
            }
        }

        cursor = player.inventory.getItemStack();
        if (cursor != null && !cursor.isEmpty()) {
            clicker.click(-999, 0, ClickType.PICKUP);
        }
        cursor = player.inventory.getItemStack();
        return cursor == null || cursor.isEmpty();
    }

    private static boolean isPlayerMainOrHotbarSlot(Slot slot, EntityPlayer player) {
        if (slot == null || slot.inventory != player.inventory) {
            return false;
        }
        for (int i = 0; i < 36; i++) {
            if (slot.isHere(player.inventory, i)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isValidSourceSlot(Slot slot, Slot firstGridSlot, Slot outputSlot, EntityPlayer player) {
        if (slot == null || !slot.getHasStack()) return false;
        if (slot == outputSlot || slot instanceof SlotCrafting || slot.inventory instanceof InventoryCraftResult) {
            return false;
        }
        if (slot.inventory == firstGridSlot.inventory) return false;
        if (slot.inventory == player.inventory && !isPlayerMainOrHotbarSlot(slot, player)) {
            return false;
        }
        return slot.canTakeStack(player);
    }

    private static int countAvailableItems(Container container, Slot firstGridSlot, Slot outputSlot,
            EntityPlayer player, ItemStack target) {
        int total = 0;
        for (Slot slot : container.inventorySlots) {
            if (!isValidSourceSlot(slot, firstGridSlot, outputSlot, player)) continue;
            if (areStacksEqualIgnoreCount(slot.getStack(), target)) {
                total += slot.getStack().getCount();
            }
        }
        return total;
    }

    public static boolean hasAllIngredientsForCraft(ItemStack[] recipeItems, Container container,
            IntRange gridRange, Slot outputSlot, EntityPlayer player) {
        if (recipeItems == null || !isValidGridRange(container, gridRange) || player == null) {
            return false;
        }
        Map<ItemKey, List<Integer>> groups = groupRecipeSlots(recipeItems, gridRange);
        if (groups.isEmpty()) {
            return false;
        }
        Slot firstGridSlot = container.getSlot(gridRange.getFirst());
        for (Map.Entry<ItemKey, List<Integer>> entry : groups.entrySet()) {
            ItemStack target = entry.getKey().stack;
            int needed = 0;
            for (int slotNum : entry.getValue()) {
                Slot slot = container.getSlot(slotNum);
                if (slot == null || !slot.getHasStack() || !areStacksEqualIgnoreCount(slot.getStack(), target)) {
                    needed++;
                }
            }
            if (needed > 0 && countAvailableItems(container, firstGridSlot, outputSlot, player, target) < needed) {
                return false;
            }
        }
        return true;
    }

    private static boolean hasAllIngredientsToAddOneSet(ItemStack[] recipeItems, Container container,
            IntRange gridRange, Slot outputSlot, EntityPlayer player) {
        Map<ItemKey, List<Integer>> groups = groupRecipeSlots(recipeItems, gridRange);
        if (groups.isEmpty()) {
            return false;
        }
        Slot firstGridSlot = container.getSlot(gridRange.getFirst());
        for (Map.Entry<ItemKey, List<Integer>> entry : groups.entrySet()) {
            ItemStack target = entry.getKey().stack;
            List<Integer> targetSlots = entry.getValue();
            for (int slotNum : targetSlots) {
                Slot slot = container.getSlot(slotNum);
                if (slot == null || !slot.getHasStack() || !areStacksEqualIgnoreCount(slot.getStack(), target)) {
                    return false;
                }
                int limit = Math.min(target.getMaxStackSize(), slot.getSlotStackLimit());
                if (slot.getStack().getCount() >= limit) {
                    return false;
                }
            }
            if (countAvailableItems(container, firstGridSlot, outputSlot, player, target) < targetSlots.size()) {
                return false;
            }
        }
        return true;
    }

    private static boolean clearNonMatchingGridSlots(ItemStack[] recipeItems, Container container,
            IntRange gridRange, SlotClicker clicker) {
        int length = gridRange.getLength();
        int first = gridRange.getFirst();
        for (int i = 0; i < length; i++) {
            Slot slot = container.getSlot(first + i);
            if (slot == null || !slot.getHasStack()) continue;
            ItemStack expected = i < recipeItems.length ? recipeItems[i] : ItemStack.EMPTY;
            if (expected == null || expected.isEmpty() || !areStacksEqualIgnoreCount(expected, slot.getStack())) {
                clicker.click(slot.slotNumber, 0, ClickType.QUICK_MOVE);
                if (slot.getHasStack()) {
                    return false;
                }
            }
        }
        return true;
    }

    private static int findLargestSourceSlot(Container container, Slot firstGridSlot, Slot outputSlot,
            EntityPlayer player, ItemStack target) {
        int bestSlot = -1;
        int bestCount = 0;
        for (Slot slot : container.inventorySlots) {
            if (!isValidSourceSlot(slot, firstGridSlot, outputSlot, player)) continue;
            if (areStacksEqualIgnoreCount(slot.getStack(), target)) {
                int count = slot.getStack().getCount();
                if (count > bestCount) {
                    bestCount = count;
                    bestSlot = slot.slotNumber;
                }
            }
        }
        return bestSlot;
    }

    private static int findSmallestSourceSlot(Container container, Slot firstGridSlot, Slot outputSlot,
            EntityPlayer player, ItemStack target, int minCount) {
        int bestSlot = -1;
        int bestCount = Integer.MAX_VALUE;
        for (Slot slot : container.inventorySlots) {
            if (!isValidSourceSlot(slot, firstGridSlot, outputSlot, player)) continue;
            if (areStacksEqualIgnoreCount(slot.getStack(), target)) {
                int count = slot.getStack().getCount();
                if (count >= minCount && count < bestCount) {
                    bestCount = count;
                    bestSlot = slot.slotNumber;
                }
            }
        }
        return bestSlot >= 0 ? bestSlot : findLargestSourceSlot(container, firstGridSlot, outputSlot, player, target);
    }

    private static void placeOneIntoSlots(Container container, Slot firstGridSlot, Slot outputSlot,
            EntityPlayer player, ItemStack target, List<Integer> targetSlots, SlotClicker clicker) {
        int index = 0;
        int total = targetSlots.size();
        while (index < total) {
            int remaining = total - index;
            int sourceSlot = findSmallestSourceSlot(container, firstGridSlot, outputSlot, player, target, remaining);
            if (sourceSlot < 0) break;

            clicker.click(sourceSlot, 0, ClickType.PICKUP);
            ItemStack cursor = player.inventory.getItemStack();
            if (!areStacksEqualIgnoreCount(cursor, target)) {
                if (cursor != null && !cursor.isEmpty()) {
                    clicker.click(sourceSlot, 0, ClickType.PICKUP);
                    clearCursor(container, player, clicker);
                }
                break;
            }

            int placed = 0;
            while (index < total) {
                cursor = player.inventory.getItemStack();
                if (cursor == null || cursor.isEmpty()) break;
                int before = cursor.getCount();
                int targetSlotNum = targetSlots.get(index);
                Slot targetSlot = container.getSlot(targetSlotNum);
                if (targetSlot != null && !targetSlot.getHasStack() && before == 1) {
                    clicker.click(targetSlotNum, 0, ClickType.PICKUP);
                } else {
                    clicker.click(targetSlotNum, 1, ClickType.PICKUP);
                }
                ItemStack after = player.inventory.getItemStack();
                int afterCount = after == null || after.isEmpty() ? 0 : after.getCount();
                if (afterCount >= before) {
                    break;
                }
                index++;
                placed++;
            }

            cursor = player.inventory.getItemStack();
            if (cursor != null && !cursor.isEmpty()) {
                clicker.click(sourceSlot, 0, ClickType.PICKUP);
                cursor = player.inventory.getItemStack();
                if (cursor != null && !cursor.isEmpty()) {
                    clearCursor(container, player, clicker);
                }
            }
            if (placed < 1) break;
        }
    }

    private static void dragSplitIntoSlots(List<Integer> targetSlots, SlotClicker clicker) {
        if (targetSlots.size() == 1) {
            clicker.click(targetSlots.get(0), 0, ClickType.PICKUP);
            return;
        }
        clicker.click(-999, 0, ClickType.QUICK_CRAFT);
        for (int slotNum : targetSlots) {
            clicker.click(slotNum, 1, ClickType.QUICK_CRAFT);
        }
        clicker.click(-999, 2, ClickType.QUICK_CRAFT);
    }

    public static boolean tryMoveItemsToCraftingGridSlots(StoredCraftingRecipe recipe, Slot outputSlot,
            GuiContainer gui, boolean fillStacks, boolean onlyRefillWhenSlotEmpty, Minecraft mc) {
        if (recipe == null || outputSlot == null || gui == null || mc == null || mc.player == null) {
            return false;
        }
        if (isAwaitingResync(gui.inventorySlots.windowId)) {
            return false;
        }
        IntRange gridRange = getCraftingGridSlots(gui, outputSlot);
        if (gridRange == null) {
            return false;
        }
        ItemStack[] items = effectiveRecipeItems(recipe, gui, mc.world);
        return tryMoveItemsToCraftingGridSlots(items, recipe.getResult(), gui.inventorySlots, outputSlot,
                gridRange, mc.player, mc.world, fillStacks, onlyRefillWhenSlotEmpty, minecraftClicker(gui, mc));
    }

    public static boolean tryMoveItemsToCraftingGridSlots(ItemStack[] recipeItems, ItemStack expectedResult,
            Container container, Slot outputSlot, IntRange gridRange, EntityPlayer player, World world,
            boolean fillStacks, boolean onlyRefillWhenSlotEmpty, SlotClicker clicker) {
        if (recipeItems == null || expectedResult == null || expectedResult.isEmpty()
                || !isValidGridRange(container, gridRange) || player == null || clicker == null
                || recipeItems.length == 0 || recipeItems.length > gridRange.getLength()) {
            return false;
        }
        if (!clearCursor(container, player, clicker)) {
            return false;
        }
        if (!clearNonMatchingGridSlots(recipeItems, container, gridRange, clicker)) {
            return false;
        }
        if (!hasAllIngredientsForCraft(recipeItems, container, gridRange, outputSlot, player)) {
            return false;
        }

        Map<ItemKey, List<Integer>> groups = groupRecipeSlots(recipeItems, gridRange);
        Slot firstGridSlot = container.getSlot(gridRange.getFirst());

        if (!fillStacks) {
            boolean anyEmpty = false;
            for (List<Integer> targetSlots : groups.values()) {
                for (int slotNum : targetSlots) {
                    Slot slot = container.getSlot(slotNum);
                    if (slot == null || !slot.getHasStack()) {
                        anyEmpty = true;
                        break;
                    }
                }
                if (anyEmpty) break;
            }
            if (anyEmpty) {
                for (Map.Entry<ItemKey, List<Integer>> entry : groups.entrySet()) {
                    List<Integer> emptyTargets = new ArrayList<>();
                    for (int slotNum : entry.getValue()) {
                        Slot slot = container.getSlot(slotNum);
                        if (slot != null && !slot.getHasStack()) {
                            emptyTargets.add(slotNum);
                        }
                    }
                    if (!emptyTargets.isEmpty()) {
                        placeOneIntoSlots(container, firstGridSlot, outputSlot, player,
                                entry.getKey().stack, emptyTargets, clicker);
                    }
                }
            } else if (!onlyRefillWhenSlotEmpty
                    && hasAllIngredientsToAddOneSet(recipeItems, container, gridRange, outputSlot, player)) {
                for (Map.Entry<ItemKey, List<Integer>> entry : groups.entrySet()) {
                    placeOneIntoSlots(container, firstGridSlot, outputSlot, player,
                            entry.getKey().stack, entry.getValue(), clicker);
                }
            }
        } else {
            int maxIterations = Math.max(16, container.inventorySlots.size() * 2);
            for (Map.Entry<ItemKey, List<Integer>> entry : groups.entrySet()) {
                ItemStack target = entry.getKey().stack;
                List<Integer> targetSlots = entry.getValue();
                List<Integer> emptySlots = new ArrayList<>();
                List<Integer> unfilledSlots = new ArrayList<>();
                collectTargetSlots(container, target, targetSlots, emptySlots, unfilledSlots);
                if (unfilledSlots.isEmpty()) {
                    continue;
                }
                if (onlyRefillWhenSlotEmpty && emptySlots.isEmpty()) {
                    continue;
                }

                int firstSourceSlot = -1;
                for (int iter = 0; iter < maxIterations; iter++) {
                    emptySlots.clear();
                    unfilledSlots.clear();
                    collectTargetSlots(container, target, targetSlots, emptySlots, unfilledSlots);
                    if (unfilledSlots.isEmpty()) {
                        break;
                    }
                    int sourceSlot = findLargestSourceSlot(container, firstGridSlot, outputSlot, player, target);
                    if (sourceSlot < 0) {
                        break;
                    }
                    List<Integer> activeTargets = !emptySlots.isEmpty() ? emptySlots : unfilledSlots;
                    if (emptySlots.isEmpty() && activeTargets.size() > 1
                            && container.getSlot(sourceSlot).getStack().getCount() < activeTargets.size()) {
                        break;
                    }
                    if (firstSourceSlot < 0) {
                        firstSourceSlot = sourceSlot;
                    }

                    clicker.click(sourceSlot, 0, ClickType.PICKUP);
                    ItemStack cursor = player.inventory.getItemStack();
                    if (!areStacksEqualIgnoreCount(cursor, target)) {
                        if (cursor != null && !cursor.isEmpty()) {
                            clicker.click(sourceSlot, 0, ClickType.PICKUP);
                            clearCursor(container, player, clicker);
                        }
                        break;
                    }

                    int cursorBefore = cursor.getCount();
                    dragSplitIntoSlots(activeTargets, clicker);

                    cursor = player.inventory.getItemStack();
                    if (cursor != null && !cursor.isEmpty()) {
                        int cursorAfter = cursor.getCount();
                        clicker.click(firstSourceSlot, 0, ClickType.PICKUP);
                        cursor = player.inventory.getItemStack();
                        if (cursor != null && !cursor.isEmpty()) {
                            firstSourceSlot = sourceSlot;
                            clicker.click(sourceSlot, 0, ClickType.PICKUP);
                            cursor = player.inventory.getItemStack();
                            if (cursor != null && !cursor.isEmpty()) {
                                clearCursor(container, player, clicker);
                            }
                        }
                        if (cursorAfter >= cursorBefore) {
                            break;
                        }
                    }
                    cursor = player.inventory.getItemStack();
                    if (cursor != null && !cursor.isEmpty()) {
                        break;
                    }
                }
            }
        }

        clearCursor(container, player, clicker);
        return isGridSlotsMatchingRecipe(recipeItems, container, gridRange);
    }

    private static void collectTargetSlots(Container container, ItemStack target, List<Integer> targetSlots,
            List<Integer> emptySlots, List<Integer> unfilledSlots) {
        for (int slotNum : targetSlots) {
            Slot slot = container.getSlot(slotNum);
            if (slot == null) continue;
            if (!slot.getHasStack()) {
                emptySlots.add(slotNum);
                unfilledSlots.add(slotNum);
            } else {
                int limit = Math.min(target.getMaxStackSize(), slot.getSlotStackLimit());
                if (slot.getStack().getCount() < limit) {
                    unfilledSlots.add(slotNum);
                }
            }
        }
    }

    public static void dropSingleCraft(Slot outputSlot, SlotClicker clicker) {
        int button = (outputSlot instanceof SlotCrafting || outputSlot.getStack().getCount() <= 1) ? 0 : 1;
        clicker.click(outputSlot.slotNumber, button, ClickType.THROW);
    }

    public static int countGridItems(Container container, IntRange gridRange) {
        int total = 0;
        int first = gridRange.getFirst();
        int length = gridRange.getLength();
        for (int i = 0; i < length; i++) {
            Slot slot = container.getSlot(first + i);
            if (slot != null && slot.getHasStack()) {
                total += slot.getStack().getCount();
            }
        }
        return total;
    }

    public static int dropMatchingCrafts(ItemStack[] recipeItems, ItemStack expectedResult,
            Container container, Slot outputSlot, IntRange gridRange, World world,
            SlotClicker clicker, int maxCrafts) {
        int crafted = 0;
        for (int i = 0; i < maxCrafts; i++) {
            if (!isCraftingOutputValid(recipeItems, expectedResult, container, outputSlot, gridRange, world)) {
                break;
            }
            int gridBefore = countGridItems(container, gridRange);
            dropSingleCraft(outputSlot, clicker);
            if (countGridItems(container, gridRange) >= gridBefore) {
                break;
            }
            crafted++;
        }
        return crafted;
    }

    public static void throwMatchingResultsFromInventory(Container container, EntityPlayer player,
            ItemStack expectedResult, SlotClicker clicker) {
        if (expectedResult == null || expectedResult.isEmpty()) {
            return;
        }
        for (Slot slot : container.inventorySlots) {
            if (!isPlayerMainOrHotbarSlot(slot, player) || !slot.getHasStack()) continue;
            if (areStacksEqualIgnoreCount(slot.getStack(), expectedResult)) {
                clicker.click(slot.slotNumber, 1, ClickType.THROW);
            }
        }
    }

    public static void runMassCraft(ItemStack[] recipeItems, ItemStack expectedResult, Container container,
            Slot outputSlot, IntRange gridRange, EntityPlayer player, World world, SlotClicker clicker) {
        if (container == null || outputSlot == null || player == null || clicker == null
                || !isValidGridRange(container, gridRange) || expectedResult == null || expectedResult.isEmpty()) {
            return;
        }
        if (isAwaitingResync(container.windowId)) {
            return;
        }
        if (!clearCursor(container, player, clicker)) {
            return;
        }
        throwMatchingResultsFromInventory(container, player, expectedResult, clicker);
        tryMoveItemsToCraftingGridSlots(recipeItems, expectedResult, container, outputSlot, gridRange,
                player, world, true, true, clicker);

        for (int cycle = 0; cycle < MAX_MASS_CRAFT_CYCLES; cycle++) {
            if (!isCraftingOutputValid(recipeItems, expectedResult, container, outputSlot, gridRange, world)) {
                break;
            }
            int crafted = dropMatchingCrafts(recipeItems, expectedResult, container, outputSlot, gridRange,
                    world, clicker, MAX_DROP_CRAFTS_PER_CYCLE);
            if (crafted <= 0) {
                break;
            }
            if (!clearCursor(container, player, clicker)) {
                break;
            }
            throwMatchingResultsFromInventory(container, player, expectedResult, clicker);
            if (!tryMoveItemsToCraftingGridSlots(recipeItems, expectedResult, container, outputSlot, gridRange,
                    player, world, true, true, clicker)) {
                break;
            }
        }
    }

    public static boolean craftAsManyItemsAsPossible(StoredCraftingRecipe recipe, Slot outputSlot,
            GuiContainer gui, Minecraft mc) {
        if (recipe == null || outputSlot == null || gui == null || mc == null || mc.player == null) {
            return false;
        }
        IntRange gridRange = getCraftingGridSlots(gui, outputSlot);
        if (gridRange == null) {
            return false;
        }
        ItemStack[] items = effectiveRecipeItems(recipe, gui, mc.world);
        craftAsManyItemsAsPossible(items, recipe.getResult(), gui.inventorySlots, outputSlot,
                gridRange, mc.player, mc.world, minecraftClicker(gui, mc));
        return true;
    }

    public static void craftAsManyItemsAsPossible(ItemStack[] recipeItems, ItemStack expectedResult,
            Container container, Slot outputSlot, IntRange gridRange, EntityPlayer player,
            World world, SlotClicker clicker) {
        if (container == null || outputSlot == null || player == null || clicker == null
                || !isValidGridRange(container, gridRange) || expectedResult == null || expectedResult.isEmpty()) {
            return;
        }
        if (isAwaitingResync(container.windowId)) {
            return;
        }
        for (int i = 0; i < MAX_SHIFT_CRAFTS; i++) {
            if (!isCraftingOutputValid(recipeItems, expectedResult, container, outputSlot, gridRange, world)) {
                break;
            }
            int gridBefore = countGridItems(container, gridRange);
            clicker.click(outputSlot.slotNumber, 0, ClickType.QUICK_MOVE);
            if (countGridItems(container, gridRange) >= gridBefore) {
                break;
            }
            if (!isCraftingOutputValid(recipeItems, expectedResult, container, outputSlot, gridRange, world)) {
                if (!tryMoveItemsToCraftingGridSlots(recipeItems, expectedResult, container, outputSlot, gridRange,
                        player, world, true, true, clicker)) {
                    break;
                }
            }
        }
    }

    public static boolean dropStacksWhileHasItem(GuiContainer gui, int slotNum, ItemStack stackReference, Minecraft mc) {
        if (gui == null || mc == null || mc.player == null || stackReference == null || stackReference.isEmpty()) {
            return false;
        }
        Container container = gui.inventorySlots;
        if (slotNum < 0 || slotNum >= container.inventorySlots.size()) {
            return false;
        }
        Slot outputSlot = container.getSlot(slotNum);
        if (!(outputSlot instanceof SlotCrafting)) {
            return false;
        }
        IntRange gridRange = getCraftingGridSlots(gui, outputSlot);
        if (gridRange == null) {
            return false;
        }
        if (isAwaitingResync(container.windowId)) {
            return true;
        }
        SlotClicker clicker = minecraftClicker(gui, mc);
        for (int i = 0; i < MAX_DROP_WHILE_HAS_ITEM; i++) {
            if (!isGridMatchingResult(container, outputSlot, gridRange, stackReference, mc.world)) {
                break;
            }
            int gridBefore = countGridItems(container, gridRange);
            dropSingleCraft(outputSlot, clicker);
            if (countGridItems(container, gridRange) >= gridBefore) {
                break;
            }
        }
        return true;
    }

    public static boolean handleRecipeRightClick(GuiContainer gui, Minecraft mc, Object recipeStorage,
            int index, boolean isShiftDown) {
        if (gui == null || mc == null || mc.player == null) {
            return false;
        }
        Slot outputSlot = getFirstCraftingOutputSlot(gui);
        if (outputSlot == null) {
            return false;
        }
        IntRange gridRange = getCraftingGridSlots(gui, outputSlot);
        if (gridRange == null) {
            return false;
        }
        StoredCraftingRecipe recipe = getRecipeFromStorage(recipeStorage, index);
        if (recipe == null) {
            recipe = getSelectedRecipeFromStorage(recipeStorage);
        }
        if (recipe == null || recipe.getResult() == null || recipe.getResult().isEmpty()) {
            return false;
        }
        if (isAwaitingResync(gui.inventorySlots.windowId)) {
            return true;
        }
        ItemStack[] effective = effectiveRecipeItems(recipe, gui, mc.world);
        if (!isCraftingOutputValid(effective, recipe.getResult(), gui.inventorySlots, outputSlot, gridRange, mc.world)) {
            return true;
        }
        if (isShiftDown && mc.gameSettings != null && Keys.isKeyDown(mc.gameSettings.keyBindDrop.getKeyCode())) {
            dropMatchingCrafts(effective, recipe.getResult(), gui.inventorySlots, outputSlot, gridRange,
                    mc.world, minecraftClicker(gui, mc), MAX_DROP_CRAFTS_PER_CYCLE);
            return true;
        }
        return false;
    }

    public static boolean runMassCraftTick(Minecraft mc) {
        ensureBridge();
        Object storage = getRecipeStorageInstance();
        if (getFirstOutputSlotMethod == null || storage == null || getSelectedRecipeMethod == null) {
            return false;
        }
        if (mc == null || mc.player == null || mc.world == null || !(mc.currentScreen instanceof GuiContainer)) {
            return false;
        }
        GuiContainer gui = (GuiContainer) mc.currentScreen;
        Slot outputSlot = getFirstCraftingOutputSlot(gui);
        IntRange gridRange = outputSlot != null ? getCraftingGridSlots(gui, outputSlot) : null;
        StoredCraftingRecipe recipe = getSelectedRecipeFromStorage(storage);
        if (outputSlot == null || gridRange == null || recipe == null
                || recipe.getResult() == null || recipe.getResult().isEmpty()) {
            return true;
        }
        ItemStack[] effective = effectiveRecipeItems(recipe, gui, mc.world);
        runMassCraft(effective, recipe.getResult(), gui.inventorySlots, outputSlot, gridRange,
                mc.player, mc.world, minecraftClicker(gui, mc));
        return true;
    }

    private static synchronized void ensureBridge() {
        if (bridgeInitialized) {
            return;
        }
        bridgeInitialized = true;
        try {
            Class<?> handlerClass = Class.forName("fi.dy.masa.itemscroller.recipes.CraftingHandler");
            getFirstOutputSlotMethod = handlerClass.getMethod("getFirstCraftingOutputSlotForGui", GuiContainer.class);
            getCraftingGridSlotsMethod = handlerClass.getMethod("getCraftingGridSlots", GuiContainer.class, Slot.class);
        } catch (Throwable ignored) {
            getFirstOutputSlotMethod = null;
            getCraftingGridSlotsMethod = null;
        }
        try {
            Class<?> storageClass = Class.forName("fi.dy.masa.itemscroller.recipes.RecipeStorage");
            try {
                recipeStorageInstanceField = storageClass.getField("INSTANCE");
            } catch (NoSuchFieldException ignored) {
                recipeStorageGetInstanceMethod = storageClass.getMethod("getInstance");
            }
            getSelectedRecipeMethod = storageClass.getMethod("getSelectedRecipe");
            getRecipeMethod = storageClass.getMethod("getRecipe", int.class);
        } catch (Throwable ignored) {
            recipeStorageInstanceField = null;
            recipeStorageGetInstanceMethod = null;
            getSelectedRecipeMethod = null;
            getRecipeMethod = null;
        }
    }

    private static Slot getFirstCraftingOutputSlot(GuiContainer gui) {
        ensureBridge();
        if (getFirstOutputSlotMethod != null) {
            try {
                Object result = getFirstOutputSlotMethod.invoke(null, gui);
                if (result instanceof Slot) {
                    return (Slot) result;
                }
            } catch (Throwable ignored) {
            }
        }
        if (gui.inventorySlots instanceof ContainerWorkbench || gui.inventorySlots instanceof ContainerPlayer) {
            Slot slot = gui.inventorySlots.getSlot(0);
            if (slot instanceof SlotCrafting) {
                return slot;
            }
        }
        return null;
    }

    public static IntRange getCraftingGridSlots(GuiContainer gui, Slot outputSlot) {
        ensureBridge();
        if (getCraftingGridSlotsMethod != null) {
            try {
                Object result = getCraftingGridSlotsMethod.invoke(null, gui, outputSlot);
                if (result instanceof IntRange) {
                    return (IntRange) result;
                }
            } catch (Throwable ignored) {
            }
        }
        if (gui.inventorySlots instanceof ContainerWorkbench) {
            return new IntRange(1, 9);
        }
        if (gui.inventorySlots instanceof ContainerPlayer) {
            return new IntRange(1, 4);
        }
        return null;
    }

    private static Object getRecipeStorageInstance() {
        ensureBridge();
        try {
            if (recipeStorageInstanceField != null) {
                return recipeStorageInstanceField.get(null);
            }
            if (recipeStorageGetInstanceMethod != null) {
                return recipeStorageGetInstanceMethod.invoke(null);
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static StoredCraftingRecipe getSelectedRecipeFromStorage(Object storage) {
        ensureBridge();
        if (storage == null || getSelectedRecipeMethod == null) {
            return null;
        }
        try {
            Object result = getSelectedRecipeMethod.invoke(storage);
            return result instanceof StoredCraftingRecipe ? (StoredCraftingRecipe) result : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static StoredCraftingRecipe getRecipeFromStorage(Object storage, int index) {
        ensureBridge();
        if (storage == null || getRecipeMethod == null) {
            return null;
        }
        try {
            Object result = getRecipeMethod.invoke(storage, index);
            return result instanceof StoredCraftingRecipe ? (StoredCraftingRecipe) result : null;
        } catch (Throwable ignored) {
            return null;
        }
    }
}
