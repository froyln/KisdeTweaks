package xyz.kisde.kisdetweaks.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.inventory.menu.InventoryMenuScreen;
import net.minecraft.client.gui.screen.inventory.menu.SurvivalInventoryScreen;
import net.minecraft.crafting.CraftingManager;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.inventory.ResultInventory;
import net.minecraft.inventory.menu.ActionType;
import net.minecraft.inventory.menu.CraftingTableMenu;
import net.minecraft.inventory.menu.InventoryMenu;
import net.minecraft.inventory.menu.PlayerMenu;
import net.minecraft.inventory.slot.CraftingResultSlot;
import net.minecraft.inventory.slot.InventorySlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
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
import malilib.input.Keys;
import malilib.util.data.IntRange;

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
        void click(int slotNum, int mouseButton, ActionType type);
    }

    private static final class ItemKey {
        final ItemStack stack;
        final Item item;
        final int meta;
        final NbtCompound tag;

        ItemKey(ItemStack stack) {
            this.stack = stack.copy();
            this.item = this.stack.getItem();
            this.meta = this.stack.getMetadata();
            NbtCompound compound = this.stack.getNbt();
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

    public static SlotClicker minecraftClicker(InventoryMenuScreen gui, Minecraft mc) {
        return (slotNum, mouseButton, type) -> {
            InventoryMenu container = gui.menu;
            if (slotNum >= 0 && slotNum < container.slots.size()) {
                ((GuiContainerAccessor) gui).kisdetweaks$handleMouseClick(
                        container.getSlot(slotNum), slotNum, mouseButton, type);
            } else if (mc.interactionManager != null && mc.player != null) {
                mc.interactionManager.clickSlot(container.networkId, slotNum, mouseButton, type, mc.player);
            }
        };
    }

    public static boolean areStacksEqualIgnoreCount(ItemStack a, ItemStack b) {
        boolean aEmpty = a == null || a.isEmpty();
        boolean bEmpty = b == null || b.isEmpty();
        if (aEmpty || bEmpty) {
            return aEmpty == bEmpty;
        }
        return ItemStack.matchesItem(a, b) && ItemStack.matchesNbt(a, b);
    }

    public static ItemStack[] effectiveRecipeItems(StoredCraftingRecipe recipe, InventoryMenuScreen gui, World world) {
        return Configs.Fixes.ITEM_SCROLLER_CRAFTING_FIX.getBooleanValue() && gui instanceof SurvivalInventoryScreen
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

    private static boolean isValidGridRange(InventoryMenu container, IntRange gridRange) {
        return container != null && gridRange != null
                && gridRange.getFirst() >= 0
                && gridRange.getLength() > 0
                && gridRange.getLast() < container.slots.size();
    }

    public static boolean isGridSlotsMatchingRecipe(ItemStack[] recipeItems, InventoryMenu container, IntRange gridRange) {
        if (recipeItems == null || !isValidGridRange(container, gridRange)
                || recipeItems.length == 0 || recipeItems.length > gridRange.getLength()) {
            return false;
        }
        int length = gridRange.getLength();
        int first = gridRange.getFirst();
        for (int i = 0; i < length; i++) {
            ItemStack expected = i < recipeItems.length ? recipeItems[i] : ItemStack.EMPTY;
            InventorySlot slot = container.getSlot(first + i);
            if (slot == null) return false;
            ItemStack actual = slot.getItem();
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

    public static boolean matchesCraftingManagerResult(InventoryMenu container, IntRange gridRange,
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
        CraftingInventory grid = new CraftingInventory(StoredCraftingRecipe.PREVIEW_CONTAINER, dim, dim);
        int first = gridRange.getFirst();
        for (int i = 0; i < length; i++) {
            InventorySlot slot = container.getSlot(first + i);
            ItemStack stack = slot != null ? slot.getItem() : ItemStack.EMPTY;
            grid.setItem(i, stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
        }
        ItemStack matched = CraftingManager.getResult(grid, world);
        return !matched.isEmpty() && areStacksEqualIgnoreCount(matched, expectedResult);
    }

    public static boolean isCraftingOutputValid(ItemStack[] recipeItems, ItemStack expectedResult,
            InventoryMenu container, InventorySlot outputSlot, IntRange gridRange, World world) {
        if (expectedResult == null || expectedResult.isEmpty() || outputSlot == null || !outputSlot.hasItem()) {
            return false;
        }
        if (!areStacksEqualIgnoreCount(outputSlot.getItem(), expectedResult)) {
            return false;
        }
        return isGridSlotsMatchingRecipe(recipeItems, container, gridRange)
                && matchesCraftingManagerResult(container, gridRange, expectedResult, world);
    }

    public static boolean isGridMatchingResult(InventoryMenu container, InventorySlot outputSlot, IntRange gridRange,
            ItemStack expectedResult, World world) {
        if (expectedResult == null || expectedResult.isEmpty() || outputSlot == null || !outputSlot.hasItem()) {
            return false;
        }
        if (!areStacksEqualIgnoreCount(outputSlot.getItem(), expectedResult)) {
            return false;
        }
        return matchesCraftingManagerResult(container, gridRange, expectedResult, world);
    }

    public static boolean clearCursor(InventoryMenuScreen gui, Minecraft mc) {
        if (gui == null || mc == null || mc.player == null) {
            return false;
        }
        return clearCursor(gui.menu, mc.player, minecraftClicker(gui, mc));
    }

    public static boolean clearCursor(InventoryMenu container, PlayerEntity player, SlotClicker clicker) {
        if (container == null || player == null || clicker == null) {
            return false;
        }
        ItemStack cursor = player.inventory.getCursorItem();
        if (cursor == null || cursor.isEmpty()) {
            return true;
        }

        for (InventorySlot slot : container.slots) {
            if (!isPlayerMainOrHotbarSlot(slot, player)) continue;
            if (!slot.hasItem() && slot.isItemAllowed(cursor)) {
                clicker.click(slot.index, 0, ActionType.PICKUP);
                cursor = player.inventory.getCursorItem();
                if (cursor == null || cursor.isEmpty()) {
                    return true;
                }
                break;
            }
        }

        for (InventorySlot slot : container.slots) {
            cursor = player.inventory.getCursorItem();
            if (cursor == null || cursor.isEmpty()) {
                return true;
            }
            if (!isPlayerMainOrHotbarSlot(slot, player) || !slot.hasItem()) continue;
            ItemStack slotStack = slot.getItem();
            int limit = Math.min(cursor.getMaxSize(), slot.getMaxStackSize());
            if (areStacksEqualIgnoreCount(slotStack, cursor) && slotStack.getSize() < limit) {
                clicker.click(slot.index, 0, ActionType.PICKUP);
                ItemStack after = player.inventory.getCursorItem();
                if (after == null || after.isEmpty()) {
                    return true;
                }
                if (!areStacksEqualIgnoreCount(after, cursor)) {
                    break;
                }
            }
        }

        cursor = player.inventory.getCursorItem();
        if (cursor != null && !cursor.isEmpty()) {
            clicker.click(-999, 0, ActionType.PICKUP);
        }
        cursor = player.inventory.getCursorItem();
        return cursor == null || cursor.isEmpty();
    }

    private static boolean isPlayerMainOrHotbarSlot(InventorySlot slot, PlayerEntity player) {
        if (slot == null || slot.inventory != player.inventory) {
            return false;
        }
        for (int i = 0; i < 36; i++) {
            if (slot.equals(player.inventory, i)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isValidSourceSlot(InventorySlot slot, InventorySlot firstGridSlot, InventorySlot outputSlot, PlayerEntity player) {
        if (slot == null || !slot.hasItem()) return false;
        if (slot == outputSlot || slot instanceof CraftingResultSlot || slot.inventory instanceof ResultInventory) {
            return false;
        }
        if (slot.inventory == firstGridSlot.inventory) return false;
        if (slot.inventory == player.inventory && !isPlayerMainOrHotbarSlot(slot, player)) {
            return false;
        }
        return slot.canPickUp(player);
    }

    private static int countAvailableItems(InventoryMenu container, InventorySlot firstGridSlot, InventorySlot outputSlot,
            PlayerEntity player, ItemStack target) {
        int total = 0;
        for (InventorySlot slot : container.slots) {
            if (!isValidSourceSlot(slot, firstGridSlot, outputSlot, player)) continue;
            if (areStacksEqualIgnoreCount(slot.getItem(), target)) {
                total += slot.getItem().getSize();
            }
        }
        return total;
    }

    public static boolean hasAllIngredientsForCraft(ItemStack[] recipeItems, InventoryMenu container,
            IntRange gridRange, InventorySlot outputSlot, PlayerEntity player) {
        if (recipeItems == null || !isValidGridRange(container, gridRange) || player == null) {
            return false;
        }
        Map<ItemKey, List<Integer>> groups = groupRecipeSlots(recipeItems, gridRange);
        if (groups.isEmpty()) {
            return false;
        }
        InventorySlot firstGridSlot = container.getSlot(gridRange.getFirst());
        for (Map.Entry<ItemKey, List<Integer>> entry : groups.entrySet()) {
            ItemStack target = entry.getKey().stack;
            int needed = 0;
            for (int slotNum : entry.getValue()) {
                InventorySlot slot = container.getSlot(slotNum);
                if (slot == null || !slot.hasItem() || !areStacksEqualIgnoreCount(slot.getItem(), target)) {
                    needed++;
                }
            }
            if (needed > 0 && countAvailableItems(container, firstGridSlot, outputSlot, player, target) < needed) {
                return false;
            }
        }
        return true;
    }

    private static boolean hasAllIngredientsToAddOneSet(ItemStack[] recipeItems, InventoryMenu container,
            IntRange gridRange, InventorySlot outputSlot, PlayerEntity player) {
        Map<ItemKey, List<Integer>> groups = groupRecipeSlots(recipeItems, gridRange);
        if (groups.isEmpty()) {
            return false;
        }
        InventorySlot firstGridSlot = container.getSlot(gridRange.getFirst());
        for (Map.Entry<ItemKey, List<Integer>> entry : groups.entrySet()) {
            ItemStack target = entry.getKey().stack;
            List<Integer> targetSlots = entry.getValue();
            for (int slotNum : targetSlots) {
                InventorySlot slot = container.getSlot(slotNum);
                if (slot == null || !slot.hasItem() || !areStacksEqualIgnoreCount(slot.getItem(), target)) {
                    return false;
                }
                int limit = Math.min(target.getMaxSize(), slot.getMaxStackSize());
                if (slot.getItem().getSize() >= limit) {
                    return false;
                }
            }
            if (countAvailableItems(container, firstGridSlot, outputSlot, player, target) < targetSlots.size()) {
                return false;
            }
        }
        return true;
    }

    private static boolean clearNonMatchingGridSlots(ItemStack[] recipeItems, InventoryMenu container,
            IntRange gridRange, SlotClicker clicker) {
        int length = gridRange.getLength();
        int first = gridRange.getFirst();
        for (int i = 0; i < length; i++) {
            InventorySlot slot = container.getSlot(first + i);
            if (slot == null || !slot.hasItem()) continue;
            ItemStack expected = i < recipeItems.length ? recipeItems[i] : ItemStack.EMPTY;
            if (expected == null || expected.isEmpty() || !areStacksEqualIgnoreCount(expected, slot.getItem())) {
                clicker.click(slot.index, 0, ActionType.QUICK_MOVE);
                if (slot.hasItem()) {
                    return false;
                }
            }
        }
        return true;
    }

    private static int findLargestSourceSlot(InventoryMenu container, InventorySlot firstGridSlot, InventorySlot outputSlot,
            PlayerEntity player, ItemStack target) {
        int bestSlot = -1;
        int bestCount = 0;
        for (InventorySlot slot : container.slots) {
            if (!isValidSourceSlot(slot, firstGridSlot, outputSlot, player)) continue;
            if (areStacksEqualIgnoreCount(slot.getItem(), target)) {
                int count = slot.getItem().getSize();
                if (count > bestCount) {
                    bestCount = count;
                    bestSlot = slot.index;
                }
            }
        }
        return bestSlot;
    }

    private static int findSmallestSourceSlot(InventoryMenu container, InventorySlot firstGridSlot, InventorySlot outputSlot,
            PlayerEntity player, ItemStack target, int minCount) {
        int bestSlot = -1;
        int bestCount = Integer.MAX_VALUE;
        for (InventorySlot slot : container.slots) {
            if (!isValidSourceSlot(slot, firstGridSlot, outputSlot, player)) continue;
            if (areStacksEqualIgnoreCount(slot.getItem(), target)) {
                int count = slot.getItem().getSize();
                if (count >= minCount && count < bestCount) {
                    bestCount = count;
                    bestSlot = slot.index;
                }
            }
        }
        return bestSlot >= 0 ? bestSlot : findLargestSourceSlot(container, firstGridSlot, outputSlot, player, target);
    }

    private static void placeOneIntoSlots(InventoryMenu container, InventorySlot firstGridSlot, InventorySlot outputSlot,
            PlayerEntity player, ItemStack target, List<Integer> targetSlots, SlotClicker clicker) {
        int index = 0;
        int total = targetSlots.size();
        while (index < total) {
            int remaining = total - index;
            int sourceSlot = findSmallestSourceSlot(container, firstGridSlot, outputSlot, player, target, remaining);
            if (sourceSlot < 0) break;

            clicker.click(sourceSlot, 0, ActionType.PICKUP);
            ItemStack cursor = player.inventory.getCursorItem();
            if (!areStacksEqualIgnoreCount(cursor, target)) {
                if (cursor != null && !cursor.isEmpty()) {
                    clicker.click(sourceSlot, 0, ActionType.PICKUP);
                    clearCursor(container, player, clicker);
                }
                break;
            }

            int placed = 0;
            while (index < total) {
                cursor = player.inventory.getCursorItem();
                if (cursor == null || cursor.isEmpty()) break;
                int before = cursor.getSize();
                int targetSlotNum = targetSlots.get(index);
                InventorySlot targetSlot = container.getSlot(targetSlotNum);
                if (targetSlot != null && !targetSlot.hasItem() && before == 1) {
                    clicker.click(targetSlotNum, 0, ActionType.PICKUP);
                } else {
                    clicker.click(targetSlotNum, 1, ActionType.PICKUP);
                }
                ItemStack after = player.inventory.getCursorItem();
                int afterCount = after == null || after.isEmpty() ? 0 : after.getSize();
                if (afterCount >= before) {
                    break;
                }
                index++;
                placed++;
            }

            cursor = player.inventory.getCursorItem();
            if (cursor != null && !cursor.isEmpty()) {
                clicker.click(sourceSlot, 0, ActionType.PICKUP);
                cursor = player.inventory.getCursorItem();
                if (cursor != null && !cursor.isEmpty()) {
                    clearCursor(container, player, clicker);
                }
            }
            if (placed < 1) break;
        }
    }

    private static void dragSplitIntoSlots(List<Integer> targetSlots, SlotClicker clicker) {
        if (targetSlots.size() == 1) {
            clicker.click(targetSlots.get(0), 0, ActionType.PICKUP);
            return;
        }
        clicker.click(-999, 0, ActionType.QUICK_CRAFT);
        for (int slotNum : targetSlots) {
            clicker.click(slotNum, 1, ActionType.QUICK_CRAFT);
        }
        clicker.click(-999, 2, ActionType.QUICK_CRAFT);
    }

    public static boolean tryMoveItemsToCraftingGridSlots(StoredCraftingRecipe recipe, InventorySlot outputSlot,
            InventoryMenuScreen gui, boolean fillStacks, boolean onlyRefillWhenSlotEmpty, Minecraft mc) {
        if (recipe == null || outputSlot == null || gui == null || mc == null || mc.player == null) {
            return false;
        }
        if (isAwaitingResync(gui.menu.networkId)) {
            return false;
        }
        IntRange gridRange = getCraftingGridSlots(gui, outputSlot);
        if (gridRange == null) {
            return false;
        }
        ItemStack[] items = effectiveRecipeItems(recipe, gui, mc.world);
        return tryMoveItemsToCraftingGridSlots(items, recipe.getResult(), gui.menu, outputSlot,
                gridRange, mc.player, mc.world, fillStacks, onlyRefillWhenSlotEmpty, minecraftClicker(gui, mc));
    }

    public static boolean tryMoveItemsToCraftingGridSlots(ItemStack[] recipeItems, ItemStack expectedResult,
            InventoryMenu container, InventorySlot outputSlot, IntRange gridRange, PlayerEntity player, World world,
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
        InventorySlot firstGridSlot = container.getSlot(gridRange.getFirst());

        if (!fillStacks) {
            boolean anyEmpty = false;
            for (List<Integer> targetSlots : groups.values()) {
                for (int slotNum : targetSlots) {
                    InventorySlot slot = container.getSlot(slotNum);
                    if (slot == null || !slot.hasItem()) {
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
                        InventorySlot slot = container.getSlot(slotNum);
                        if (slot != null && !slot.hasItem()) {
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
            int maxIterations = Math.max(16, container.slots.size() * 2);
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
                            && container.getSlot(sourceSlot).getItem().getSize() < activeTargets.size()) {
                        break;
                    }
                    if (firstSourceSlot < 0) {
                        firstSourceSlot = sourceSlot;
                    }

                    clicker.click(sourceSlot, 0, ActionType.PICKUP);
                    ItemStack cursor = player.inventory.getCursorItem();
                    if (!areStacksEqualIgnoreCount(cursor, target)) {
                        if (cursor != null && !cursor.isEmpty()) {
                            clicker.click(sourceSlot, 0, ActionType.PICKUP);
                            clearCursor(container, player, clicker);
                        }
                        break;
                    }

                    int cursorBefore = cursor.getSize();
                    dragSplitIntoSlots(activeTargets, clicker);

                    cursor = player.inventory.getCursorItem();
                    if (cursor != null && !cursor.isEmpty()) {
                        int cursorAfter = cursor.getSize();
                        clicker.click(firstSourceSlot, 0, ActionType.PICKUP);
                        cursor = player.inventory.getCursorItem();
                        if (cursor != null && !cursor.isEmpty()) {
                            firstSourceSlot = sourceSlot;
                            clicker.click(sourceSlot, 0, ActionType.PICKUP);
                            cursor = player.inventory.getCursorItem();
                            if (cursor != null && !cursor.isEmpty()) {
                                clearCursor(container, player, clicker);
                            }
                        }
                        if (cursorAfter >= cursorBefore) {
                            break;
                        }
                    }
                    cursor = player.inventory.getCursorItem();
                    if (cursor != null && !cursor.isEmpty()) {
                        break;
                    }
                }
            }
        }

        clearCursor(container, player, clicker);
        return isGridSlotsMatchingRecipe(recipeItems, container, gridRange);
    }

    private static void collectTargetSlots(InventoryMenu container, ItemStack target, List<Integer> targetSlots,
            List<Integer> emptySlots, List<Integer> unfilledSlots) {
        for (int slotNum : targetSlots) {
            InventorySlot slot = container.getSlot(slotNum);
            if (slot == null) continue;
            if (!slot.hasItem()) {
                emptySlots.add(slotNum);
                unfilledSlots.add(slotNum);
            } else {
                int limit = Math.min(target.getMaxSize(), slot.getMaxStackSize());
                if (slot.getItem().getSize() < limit) {
                    unfilledSlots.add(slotNum);
                }
            }
        }
    }

    public static void dropSingleCraft(InventorySlot outputSlot, SlotClicker clicker) {
        int button = (outputSlot instanceof CraftingResultSlot || outputSlot.getItem().getSize() <= 1) ? 0 : 1;
        clicker.click(outputSlot.index, button, ActionType.THROW);
    }

    public static int countGridItems(InventoryMenu container, IntRange gridRange) {
        int total = 0;
        int first = gridRange.getFirst();
        int length = gridRange.getLength();
        for (int i = 0; i < length; i++) {
            InventorySlot slot = container.getSlot(first + i);
            if (slot != null && slot.hasItem()) {
                total += slot.getItem().getSize();
            }
        }
        return total;
    }

    public static int dropMatchingCrafts(ItemStack[] recipeItems, ItemStack expectedResult,
            InventoryMenu container, InventorySlot outputSlot, IntRange gridRange, World world,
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

    public static void throwMatchingResultsFromInventory(InventoryMenu container, PlayerEntity player,
            ItemStack expectedResult, SlotClicker clicker) {
        if (expectedResult == null || expectedResult.isEmpty()) {
            return;
        }
        for (InventorySlot slot : container.slots) {
            if (!isPlayerMainOrHotbarSlot(slot, player) || !slot.hasItem()) continue;
            if (areStacksEqualIgnoreCount(slot.getItem(), expectedResult)) {
                clicker.click(slot.index, 1, ActionType.THROW);
            }
        }
    }

    public static void runMassCraft(ItemStack[] recipeItems, ItemStack expectedResult, InventoryMenu container,
            InventorySlot outputSlot, IntRange gridRange, PlayerEntity player, World world, SlotClicker clicker) {
        if (container == null || outputSlot == null || player == null || clicker == null
                || !isValidGridRange(container, gridRange) || expectedResult == null || expectedResult.isEmpty()) {
            return;
        }
        if (isAwaitingResync(container.networkId)) {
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

    public static boolean craftAsManyItemsAsPossible(StoredCraftingRecipe recipe, InventorySlot outputSlot,
            InventoryMenuScreen gui, Minecraft mc) {
        if (recipe == null || outputSlot == null || gui == null || mc == null || mc.player == null) {
            return false;
        }
        IntRange gridRange = getCraftingGridSlots(gui, outputSlot);
        if (gridRange == null) {
            return false;
        }
        ItemStack[] items = effectiveRecipeItems(recipe, gui, mc.world);
        craftAsManyItemsAsPossible(items, recipe.getResult(), gui.menu, outputSlot,
                gridRange, mc.player, mc.world, minecraftClicker(gui, mc));
        return true;
    }

    public static void craftAsManyItemsAsPossible(ItemStack[] recipeItems, ItemStack expectedResult,
            InventoryMenu container, InventorySlot outputSlot, IntRange gridRange, PlayerEntity player,
            World world, SlotClicker clicker) {
        if (container == null || outputSlot == null || player == null || clicker == null
                || !isValidGridRange(container, gridRange) || expectedResult == null || expectedResult.isEmpty()) {
            return;
        }
        if (isAwaitingResync(container.networkId)) {
            return;
        }
        for (int i = 0; i < MAX_SHIFT_CRAFTS; i++) {
            if (!isCraftingOutputValid(recipeItems, expectedResult, container, outputSlot, gridRange, world)) {
                break;
            }
            int gridBefore = countGridItems(container, gridRange);
            clicker.click(outputSlot.index, 0, ActionType.QUICK_MOVE);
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

    public static boolean dropStacksWhileHasItem(InventoryMenuScreen gui, int slotNum, ItemStack stackReference, Minecraft mc) {
        if (gui == null || mc == null || mc.player == null || stackReference == null || stackReference.isEmpty()) {
            return false;
        }
        InventoryMenu container = gui.menu;
        if (slotNum < 0 || slotNum >= container.slots.size()) {
            return false;
        }
        InventorySlot outputSlot = container.getSlot(slotNum);
        if (!(outputSlot instanceof CraftingResultSlot)) {
            return false;
        }
        IntRange gridRange = getCraftingGridSlots(gui, outputSlot);
        if (gridRange == null) {
            return false;
        }
        if (isAwaitingResync(container.networkId)) {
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

    public static boolean handleRecipeRightClick(InventoryMenuScreen gui, Minecraft mc, Object recipeStorage,
            int index, boolean isShiftDown) {
        if (gui == null || mc == null || mc.player == null) {
            return false;
        }
        InventorySlot outputSlot = getFirstCraftingOutputSlot(gui);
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
        if (isAwaitingResync(gui.menu.networkId)) {
            return true;
        }
        ItemStack[] effective = effectiveRecipeItems(recipe, gui, mc.world);
        if (!isCraftingOutputValid(effective, recipe.getResult(), gui.menu, outputSlot, gridRange, mc.world)) {
            return true;
        }
        if (isShiftDown && mc.options != null && Keys.isKeyDown(mc.options.dropKey.getKeyCode())) {
            dropMatchingCrafts(effective, recipe.getResult(), gui.menu, outputSlot, gridRange,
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
        if (mc == null || mc.player == null || mc.world == null || !(mc.screen instanceof InventoryMenuScreen)) {
            return false;
        }
        InventoryMenuScreen gui = (InventoryMenuScreen) mc.screen;
        InventorySlot outputSlot = getFirstCraftingOutputSlot(gui);
        IntRange gridRange = outputSlot != null ? getCraftingGridSlots(gui, outputSlot) : null;
        StoredCraftingRecipe recipe = getSelectedRecipeFromStorage(storage);
        if (outputSlot == null || gridRange == null || recipe == null
                || recipe.getResult() == null || recipe.getResult().isEmpty()) {
            return true;
        }
        ItemStack[] effective = effectiveRecipeItems(recipe, gui, mc.world);
        runMassCraft(effective, recipe.getResult(), gui.menu, outputSlot, gridRange,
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
            getFirstOutputSlotMethod = handlerClass.getMethod("getFirstCraftingOutputSlotForGui", InventoryMenuScreen.class);
            getCraftingGridSlotsMethod = handlerClass.getMethod("getCraftingGridSlots", InventoryMenuScreen.class, InventorySlot.class);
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

    private static InventorySlot getFirstCraftingOutputSlot(InventoryMenuScreen gui) {
        ensureBridge();
        if (getFirstOutputSlotMethod != null) {
            try {
                Object result = getFirstOutputSlotMethod.invoke(null, gui);
                if (result instanceof InventorySlot) {
                    return (InventorySlot) result;
                }
            } catch (Throwable ignored) {
            }
        }
        if (gui.menu instanceof CraftingTableMenu || gui.menu instanceof PlayerMenu) {
            InventorySlot slot = gui.menu.getSlot(0);
            if (slot instanceof CraftingResultSlot) {
                return slot;
            }
        }
        return null;
    }

    public static IntRange getCraftingGridSlots(InventoryMenuScreen gui, InventorySlot outputSlot) {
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
        if (gui.menu instanceof CraftingTableMenu) {
            return new IntRange(1, 9);
        }
        if (gui.menu instanceof PlayerMenu) {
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
