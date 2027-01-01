import com.mojang.authlib.GameProfile;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import malilib.util.data.IntRange;
import net.minecraft.Bootstrap;
import net.minecraft.block.Blocks;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.crafting.CraftingManager;
import net.minecraft.crafting.recipe.Recipe;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.living.player.PlayerAbilities;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.entity.living.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.menu.ActionType;
import net.minecraft.inventory.menu.CraftingTableMenu;
import net.minecraft.inventory.menu.InventoryMenu;
import net.minecraft.inventory.menu.PlayerMenu;
import net.minecraft.inventory.slot.InventorySlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.stat.Stat;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import sun.misc.Unsafe;
import xyz.kisde.kisdetweaks.util.ItemScrollerMassCrafting;

public class ItemScrollerMassCraftingTest {
    private static Unsafe unsafe;
    private static World world;

    private static final class TestPlayer extends PlayerEntity {
        final List<ItemStack> dropped = new ArrayList<>();

        private TestPlayer() {
            super(null, new GameProfile(UUID.randomUUID(), "tester"));
        }

        @Override
        public boolean isSpectator() {
            return false;
        }

        @Override
        public boolean isCreative() {
            return false;
        }

        @Override
        public ItemEntity dropItem(ItemStack droppedItem, boolean dropAround, boolean traceItem) {
            if (droppedItem != null && !droppedItem.isEmpty()) {
                dropped.add(droppedItem.copy());
            }
            return null;
        }

        @Override
        public void unlockRecipes(List<Recipe> recipes) {}

        @Override
        public void incrementStat(Stat stat, int amount) {}

        @Override
        public boolean canUseCommand(int permLevel, String commandName) {
            return false;
        }

        @Override
        public BlockPos getCommandSourceBlockPos() {
            return BlockPos.ORIGIN;
        }
    }

    private static final class TestWorkbench extends CraftingTableMenu {
        private final World testWorld;

        TestWorkbench(PlayerInventory inv, World testWorld) {
            super(inv, testWorld, BlockPos.ORIGIN);
            this.testWorld = testWorld;
            this.networkId = 7;
        }

        @Override
        public void onContentsChanged(Inventory inventoryIn) {
            resultInventory.setItem(0, CraftingManager.getResult(inventory, testWorld));
        }
    }

    private static final class TestPlayerContainer extends PlayerMenu {
        private final World testWorld;

        TestPlayerContainer(PlayerInventory inv, World testWorld) {
            super(inv, true, inv.player);
            this.testWorld = testWorld;
            this.networkId = 0;
        }

        @Override
        public void onContentsChanged(Inventory inventoryIn) {
            resultInventory.setItem(0, CraftingManager.getResult(craftingInventory, testWorld));
        }
    }

    private static final class RecordingClicker implements ItemScrollerMassCrafting.SlotClicker {
        final InventoryMenu container;
        final PlayerEntity player;
        final boolean carpetCtrlQ;
        int clicks;
        int gridClicks;

        RecordingClicker(InventoryMenu container, PlayerEntity player, boolean carpetCtrlQ) {
            this.container = container;
            this.player = player;
            this.carpetCtrlQ = carpetCtrlQ;
        }

        @Override
        public void click(int slotNum, int mouseButton, ActionType type) {
            clicks++;
            if (slotNum >= 1 && slotNum <= 9 && type != ActionType.THROW) {
                gridClicks++;
            }
            if (carpetCtrlQ && slotNum == 0 && mouseButton == 1 && type == ActionType.THROW) {
                InventorySlot slot0 = container.getSlot(0);
                int guard = 0;
                while (slot0.hasItem() && guard++ < 128) {
                    container.onClickSlot(0, 0, ActionType.THROW, player);
                }
                return;
            }
            container.onClickSlot(slotNum, mouseButton, type, player);
        }
    }

    public static void main(String[] args) throws Exception {
        Bootstrap.init();
        Field f = Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        unsafe = (Unsafe) f.get(null);
        world = (World) unsafe.allocateInstance(ClientWorld.class);
        Field remote = World.class.getDeclaredField("isClient");
        remote.setAccessible(true);
        remote.setBoolean(world, true);

        testDispenserMassCraftCarpet();
        testDispenserOutOfBowsEmptyGrid();
        testDispenserStaleOutputSlotRejected();
        testDispenserMidStreamBowArrival();
        testIronBlockWith64IronCarpet();
        testChestInsufficientAndExcessPlanks();
        testHopperWithExcessIronAndTwoChests();
        testMultiOutputPlanksAndTorches();
        testPartialStacksAssembly();
        testCakeContainerRemainders();
        testClearCursorFixesGetCurrentItemBug();
        testResyncGating();
        testCraftAsManyItemsAsPossible();
        testInventory2x2Crafting();
        System.out.println("ItemScrollerMassCraftingTest passed");
    }

    private static TestPlayer newPlayer() throws Exception {
        TestPlayer player = (TestPlayer) unsafe.allocateInstance(TestPlayer.class);
        Field dropped = TestPlayer.class.getDeclaredField("dropped");
        dropped.setAccessible(true);
        dropped.set(player, new ArrayList<ItemStack>());
        player.inventory = new PlayerInventory(player);
        player.abilities = new PlayerAbilities();
        player.world = world;
        return player;
    }

    private static ItemStack[] emptyGrid(int size) {
        ItemStack[] grid = new ItemStack[size];
        Arrays.fill(grid, ItemStack.EMPTY);
        return grid;
    }

    private static ItemStack[] dispenserRecipe() {
        ItemStack[] r = emptyGrid(9);
        r[0] = r[1] = r[2] = r[3] = r[5] = r[6] = r[8] = new ItemStack(Blocks.COBBLESTONE);
        r[4] = new ItemStack(Items.BOW);
        r[7] = new ItemStack(Items.REDSTONE);
        return r;
    }

    private static ItemStack[] ironBlockRecipe() {
        ItemStack[] r = emptyGrid(9);
        Arrays.fill(r, new ItemStack(Items.IRON_INGOT));
        return r;
    }

    private static ItemStack[] chestRecipe() {
        ItemStack[] r = emptyGrid(9);
        r[0] = r[1] = r[2] = r[3] = r[5] = r[6] = r[7] = r[8] = new ItemStack(Blocks.PLANKS);
        return r;
    }

    private static ItemStack[] hopperRecipe() {
        ItemStack[] r = emptyGrid(9);
        r[0] = r[2] = r[3] = r[5] = r[7] = new ItemStack(Items.IRON_INGOT);
        r[4] = new ItemStack(Blocks.CHEST);
        return r;
    }

    private static int countDropped(List<ItemStack> dropped, Item item) {
        int total = 0;
        for (ItemStack s : dropped) {
            if (s.getItem() == item) total += s.getSize();
        }
        return total;
    }

    private static int countInventory(PlayerEntity player, Item item) {
        int total = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack s = player.inventory.getItem(i);
            if (!s.isEmpty() && s.getItem() == item) total += s.getSize();
        }
        return total;
    }

    private static void assertGridEmpty(InventoryMenu container, IntRange range) {
        for (int i = range.getFirst(); i <= range.getLast(); i++) {
            assert !container.getSlot(i).hasItem() : "Expected empty grid slot " + i + ", got " + container.getSlot(i).getItem();
        }
    }

    private static void testDispenserMassCraftCarpet() throws Exception {
        ItemScrollerMassCrafting.clearResyncState();
        TestPlayer player = newPlayer();
        TestWorkbench container = new TestWorkbench(player.inventory, world);
        player.menu = container;
        IntRange grid = new IntRange(1, 9);
        for (int i = 0; i < 7; i++) {
            player.inventory.setItem(i, new ItemStack(Blocks.COBBLESTONE, 64));
        }
        player.inventory.setItem(7, new ItemStack(Items.REDSTONE, 64));
        for (int i = 8; i < 13; i++) {
            player.inventory.setItem(i, new ItemStack(Items.BOW, 1));
        }
        RecordingClicker clicker = new RecordingClicker(container, player, true);
        ItemStack[] recipe = dispenserRecipe();
        ItemStack dispenser = new ItemStack(Blocks.DISPENSER);
        ItemScrollerMassCrafting.runMassCraft(recipe, dispenser, container, container.getSlot(0), grid, player, world, clicker);

        assert countDropped(player.dropped, Item.byBlock(Blocks.DISPENSER)) == 5 : "Expected 5 dispensers, got " + player.dropped;
        assert countDropped(player.dropped, Item.byBlock(Blocks.DROPPER)) == 0 : "Crafted dropper!";
        assert container.getSlot(1).getItem().getSize() == 59;
        assert container.getSlot(8).getItem().getSize() == 59;
        assert !container.getSlot(5).hasItem();
        // Cobble & redstone should NOT have been topped up after initial fill.
        int clicksAfterFirst = clicker.gridClicks;
        player.inventory.setItem(8, new ItemStack(Items.BOW, 1));
        ItemScrollerMassCrafting.runMassCraft(recipe, dispenser, container, container.getSlot(0), grid, player, world, clicker);
        assert clicker.gridClicks - clicksAfterFirst == 1 : "Expected single bow click without churning cobble/redstone, got " + (clicker.gridClicks - clicksAfterFirst);
        assert countDropped(player.dropped, Item.byBlock(Blocks.DISPENSER)) == 6;
        assert countDropped(player.dropped, Item.byBlock(Blocks.DROPPER)) == 0;
    }

    private static void testDispenserOutOfBowsEmptyGrid() throws Exception {
        ItemScrollerMassCrafting.clearResyncState();
        TestPlayer player = newPlayer();
        TestWorkbench container = new TestWorkbench(player.inventory, world);
        player.menu = container;
        IntRange grid = new IntRange(1, 9);
        player.inventory.setItem(0, new ItemStack(Blocks.COBBLESTONE, 64));
        player.inventory.setItem(1, new ItemStack(Items.REDSTONE, 64));
        RecordingClicker clicker = new RecordingClicker(container, player, true);

        boolean ok = ItemScrollerMassCrafting.tryMoveItemsToCraftingGridSlots(
                dispenserRecipe(), new ItemStack(Blocks.DISPENSER), container, container.getSlot(0),
                grid, player, world, true, false, clicker);
        assert !ok;
        assertGridEmpty(container, grid);
        assert clicker.clicks == 0 : "Expected no clicks when bow missing";
    }

    private static void testDispenserStaleOutputSlotRejected() throws Exception {
        ItemScrollerMassCrafting.clearResyncState();
        TestPlayer player = newPlayer();
        TestWorkbench container = new TestWorkbench(player.inventory, world);
        player.menu = container;
        IntRange grid = new IntRange(1, 9);
        for (int s : new int[]{1, 2, 3, 4, 6, 7, 9}) {
            container.getSlot(s).setItem(new ItemStack(Blocks.COBBLESTONE, 64));
        }
        container.getSlot(8).setItem(new ItemStack(Items.REDSTONE, 64));
        // Simulate stale SPacketSetSlot(0, Dispenser) after bow is gone.
        container.getSlot(0).setItem(new ItemStack(Blocks.DISPENSER));
        RecordingClicker clicker = new RecordingClicker(container, player, true);
        ItemStack[] recipe = dispenserRecipe();
        ItemStack dispenser = new ItemStack(Blocks.DISPENSER);

        assert !ItemScrollerMassCrafting.isCraftingOutputValid(recipe, dispenser, container, container.getSlot(0), grid, world);
        ItemScrollerMassCrafting.runMassCraft(recipe, dispenser, container, container.getSlot(0), grid, player, world, clicker);
        assert countDropped(player.dropped, Item.byBlock(Blocks.DROPPER)) == 0;
        assert countDropped(player.dropped, Item.byBlock(Blocks.DISPENSER)) == 0;
        assert clicker.clicks == 0;
    }

    private static void testDispenserMidStreamBowArrival() throws Exception {
        ItemScrollerMassCrafting.clearResyncState();
        TestPlayer player = newPlayer();
        TestWorkbench container = new TestWorkbench(player.inventory, world);
        player.menu = container;
        IntRange grid = new IntRange(1, 9);
        for (int i = 0; i < 7; i++) {
            player.inventory.setItem(i, new ItemStack(Blocks.COBBLESTONE, 64));
        }
        player.inventory.setItem(7, new ItemStack(Items.REDSTONE, 64));
        player.inventory.setItem(8, new ItemStack(Items.BOW, 1));
        RecordingClicker clicker = new RecordingClicker(container, player, true);
        ItemStack[] recipe = dispenserRecipe();
        ItemStack dispenser = new ItemStack(Blocks.DISPENSER);

        ItemScrollerMassCrafting.runMassCraft(recipe, dispenser, container, container.getSlot(0), grid, player, world, clicker);
        assert countDropped(player.dropped, Item.byBlock(Blocks.DISPENSER)) == 1;
        assert countDropped(player.dropped, Item.byBlock(Blocks.DROPPER)) == 0;

        // Add two more bows and tick mass craft again.
        player.inventory.setItem(8, new ItemStack(Items.BOW, 1));
        player.inventory.setItem(9, new ItemStack(Items.BOW, 1));
        ItemScrollerMassCrafting.runMassCraft(recipe, dispenser, container, container.getSlot(0), grid, player, world, clicker);
        assert countDropped(player.dropped, Item.byBlock(Blocks.DISPENSER)) == 3;
        assert countDropped(player.dropped, Item.byBlock(Blocks.DROPPER)) == 0;
    }

    private static void testIronBlockWith64IronCarpet() throws Exception {
        ItemScrollerMassCrafting.clearResyncState();
        TestPlayer player = newPlayer();
        TestWorkbench container = new TestWorkbench(player.inventory, world);
        player.menu = container;
        IntRange grid = new IntRange(1, 9);
        player.inventory.setItem(0, new ItemStack(Items.IRON_INGOT, 64));
        RecordingClicker clicker = new RecordingClicker(container, player, true);

        ItemScrollerMassCrafting.runMassCraft(ironBlockRecipe(), new ItemStack(Blocks.IRON_BLOCK),
                container, container.getSlot(0), grid, player, world, clicker);

        assert countDropped(player.dropped, Item.byBlock(Blocks.IRON_BLOCK)) == 7 : "Expected 7 iron blocks, got " + player.dropped;
        assert countDropped(player.dropped, Items.IRON_NUGGET) == 0 : "Crafted iron nuggets!";
        assert countInventory(player, Items.IRON_INGOT) == 1 : "Expected 1 iron left in inventory";
        assertGridEmpty(container, grid);
    }

    private static void testChestInsufficientAndExcessPlanks() throws Exception {
        ItemScrollerMassCrafting.clearResyncState();
        TestPlayer player = newPlayer();
        TestWorkbench container = new TestWorkbench(player.inventory, world);
        player.menu = container;
        IntRange grid = new IntRange(1, 9);
        player.inventory.setItem(0, new ItemStack(Blocks.PLANKS, 5));
        RecordingClicker clicker = new RecordingClicker(container, player, true);

        ItemScrollerMassCrafting.runMassCraft(chestRecipe(), new ItemStack(Blocks.CHEST),
                container, container.getSlot(0), grid, player, world, clicker);
        assert player.dropped.isEmpty();
        assertGridEmpty(container, grid);

        player.inventory.setItem(0, new ItemStack(Blocks.PLANKS, 64));
        player.inventory.setItem(1, new ItemStack(Blocks.PLANKS, 3));
        ItemScrollerMassCrafting.runMassCraft(chestRecipe(), new ItemStack(Blocks.CHEST),
                container, container.getSlot(0), grid, player, world, clicker);
        assert countDropped(player.dropped, Item.byBlock(Blocks.CHEST)) == 8 : "Expected 8 chests, got " + player.dropped;
        assert countDropped(player.dropped, Item.byBlock(Blocks.WOODEN_SLAB)) == 0;
        assert countDropped(player.dropped, Item.byBlock(Blocks.WOODEN_BUTTON)) == 0;
        assert countInventory(player, Item.byBlock(Blocks.PLANKS)) == 3;
    }

    private static void testHopperWithExcessIronAndTwoChests() throws Exception {
        ItemScrollerMassCrafting.clearResyncState();
        TestPlayer player = newPlayer();
        TestWorkbench container = new TestWorkbench(player.inventory, world);
        player.menu = container;
        IntRange grid = new IntRange(1, 9);
        player.inventory.setItem(0, new ItemStack(Items.IRON_INGOT, 64));
        player.inventory.setItem(1, new ItemStack(Blocks.CHEST, 2));
        RecordingClicker clicker = new RecordingClicker(container, player, true);

        ItemScrollerMassCrafting.runMassCraft(hopperRecipe(), new ItemStack(Blocks.HOPPER),
                container, container.getSlot(0), grid, player, world, clicker);
        assert countDropped(player.dropped, Item.byBlock(Blocks.HOPPER)) == 2 : "Expected 2 hoppers, got " + player.dropped;
        assert countDropped(player.dropped, Items.IRON_HELMET) == 0;
        assert countDropped(player.dropped, Items.MINECART) == 0;
    }

    private static void testMultiOutputPlanksAndTorches() throws Exception {
        ItemScrollerMassCrafting.clearResyncState();
        TestPlayer player = newPlayer();
        TestWorkbench container = new TestWorkbench(player.inventory, world);
        player.menu = container;
        IntRange grid = new IntRange(1, 9);
        player.inventory.setItem(0, new ItemStack(Blocks.LOG, 2));
        RecordingClicker clicker = new RecordingClicker(container, player, true);
        ItemStack[] logRecipe = emptyGrid(9);
        logRecipe[0] = new ItemStack(Blocks.LOG);
        ItemScrollerMassCrafting.runMassCraft(logRecipe, new ItemStack(Blocks.PLANKS, 4),
                container, container.getSlot(0), grid, player, world, clicker);
        assert countDropped(player.dropped, Item.byBlock(Blocks.PLANKS)) == 8 : "Expected 8 planks from 2 logs, got " + player.dropped;
        assert player.dropped.size() == 2 : "Expected 2 batch drops of 4 planks, got " + player.dropped.size();

        player.dropped.clear();
        player.inventory.setItem(0, new ItemStack(Items.COAL, 3));
        player.inventory.setItem(1, new ItemStack(Items.STICK, 3));
        ItemStack[] torchRecipe = emptyGrid(9);
        torchRecipe[0] = new ItemStack(Items.COAL);
        torchRecipe[3] = new ItemStack(Items.STICK);
        ItemScrollerMassCrafting.runMassCraft(torchRecipe, new ItemStack(Blocks.TORCH, 4),
                container, container.getSlot(0), grid, player, world, clicker);
        assert countDropped(player.dropped, Item.byBlock(Blocks.TORCH)) == 12 : "Expected 12 torches, got " + player.dropped;
    }

    private static void testPartialStacksAssembly() throws Exception {
        ItemScrollerMassCrafting.clearResyncState();
        TestPlayer player = newPlayer();
        TestWorkbench container = new TestWorkbench(player.inventory, world);
        player.menu = container;
        IntRange grid = new IntRange(1, 9);
        player.inventory.setItem(0, new ItemStack(Items.IRON_INGOT, 5));
        player.inventory.setItem(1, new ItemStack(Items.IRON_INGOT, 5));
        RecordingClicker clicker = new RecordingClicker(container, player, true);
        boolean ready = ItemScrollerMassCrafting.tryMoveItemsToCraftingGridSlots(
                ironBlockRecipe(), new ItemStack(Blocks.IRON_BLOCK), container, container.getSlot(0),
                grid, player, world, true, false, clicker);
        assert ready;
        assert ItemScrollerMassCrafting.isCraftingOutputValid(ironBlockRecipe(), new ItemStack(Blocks.IRON_BLOCK),
                container, container.getSlot(0), grid, world);

        TestPlayer player2 = newPlayer();
        TestWorkbench container2 = new TestWorkbench(player2.inventory, world);
        player2.menu = container2;
        container2.getSlot(1).setItem(new ItemStack(Items.IRON_INGOT, 1));
        player2.inventory.setItem(0, new ItemStack(Items.IRON_INGOT, 8));
        RecordingClicker clicker2 = new RecordingClicker(container2, player2, true);
        ItemScrollerMassCrafting.runMassCraft(ironBlockRecipe(), new ItemStack(Blocks.IRON_BLOCK),
                container2, container2.getSlot(0), grid, player2, world, clicker2);
        assert countDropped(player2.dropped, Item.byBlock(Blocks.IRON_BLOCK)) == 1;
        assert countDropped(player2.dropped, Items.IRON_NUGGET) == 0;
    }

    private static void testCakeContainerRemainders() throws Exception {
        ItemScrollerMassCrafting.clearResyncState();
        TestPlayer player = newPlayer();
        TestWorkbench container = new TestWorkbench(player.inventory, world);
        player.menu = container;
        IntRange grid = new IntRange(1, 9);
        ItemStack[] cake = emptyGrid(9);
        cake[0] = cake[1] = cake[2] = new ItemStack(Items.MILK_BUCKET);
        cake[3] = cake[5] = new ItemStack(Items.SUGAR);
        cake[4] = new ItemStack(Items.EGG);
        cake[6] = cake[7] = cake[8] = new ItemStack(Items.WHEAT);

        player.inventory.setItem(0, new ItemStack(Items.MILK_BUCKET));
        player.inventory.setItem(1, new ItemStack(Items.MILK_BUCKET));
        player.inventory.setItem(2, new ItemStack(Items.MILK_BUCKET));
        player.inventory.setItem(3, new ItemStack(Items.SUGAR, 2));
        player.inventory.setItem(4, new ItemStack(Items.EGG, 1));
        player.inventory.setItem(5, new ItemStack(Items.WHEAT, 3));
        RecordingClicker clicker = new RecordingClicker(container, player, true);

        ItemScrollerMassCrafting.runMassCraft(cake, new ItemStack(Items.CAKE),
                container, container.getSlot(0), grid, player, world, clicker);
        assert countDropped(player.dropped, Items.CAKE) == 1 : "Expected 1 cake, got " + player.dropped;
        assert player.dropped.size() == 1 : "Expected only cake dropped, got " + player.dropped;

        // Next cycle clears empty buckets out of grid cleanly and crafts nothing.
        ItemScrollerMassCrafting.runMassCraft(cake, new ItemStack(Items.CAKE),
                container, container.getSlot(0), grid, player, world, clicker);
        assertGridEmpty(container, grid);
        assert countInventory(player, Items.BUCKET) == 3 : "Expected 3 empty buckets returned to inventory";
    }

    private static void testClearCursorFixesGetCurrentItemBug() throws Exception {
        // Hotbar has cobble, cursor is EMPTY, inventory is FULL with partial cobble stack.
        TestPlayer player = newPlayer();
        TestWorkbench container = new TestWorkbench(player.inventory, world);
        player.menu = container;
        player.inventory.selectedSlot = 0;
        player.inventory.setItem(0, new ItemStack(Blocks.COBBLESTONE, 10));
        for (int i = 1; i < 36; i++) {
            player.inventory.setItem(i, new ItemStack(Blocks.STONE, 64));
        }
        RecordingClicker clicker = new RecordingClicker(container, player, false);
        assert ItemScrollerMassCrafting.clearCursor(container, player, clicker);
        assert clicker.clicks == 0 : "clearCursor must inspect cursor, not selected hotbar item";
        assert player.dropped.isEmpty();

        // Cursor has 12 cobble, empty hotbar item, empty slot exists -> moved to empty slot.
        TestPlayer p2 = newPlayer();
        TestWorkbench c2 = new TestWorkbench(p2.inventory, world);
        p2.menu = c2;
        p2.inventory.setCursorItem(new ItemStack(Blocks.COBBLESTONE, 12));
        RecordingClicker k2 = new RecordingClicker(c2, p2, false);
        assert ItemScrollerMassCrafting.clearCursor(c2, p2, k2);
        assert p2.inventory.getCursorItem().isEmpty();
        assert countInventory(p2, Item.byBlock(Blocks.COBBLESTONE)) == 12;
        assert p2.dropped.isEmpty();

        // Cursor has 12 cobble, inventory full with partial cobble slot (limit 64) -> merged, never into grid.
        TestPlayer p3 = newPlayer();
        TestWorkbench c3 = new TestWorkbench(p3.inventory, world);
        p3.menu = c3;
        for (int i = 0; i < 35; i++) {
            p3.inventory.setItem(i, new ItemStack(Blocks.STONE, 64));
        }
        p3.inventory.setItem(35, new ItemStack(Blocks.COBBLESTONE, 60));
        p3.inventory.setCursorItem(new ItemStack(Blocks.COBBLESTONE, 12));
        RecordingClicker k3 = new RecordingClicker(c3, p3, false);
        assert ItemScrollerMassCrafting.clearCursor(c3, p3, k3);
        assert p3.inventory.getCursorItem().isEmpty();
        assert p3.inventory.getItem(35).getSize() == 64;
        assert countDropped(p3.dropped, Item.byBlock(Blocks.COBBLESTONE)) == 8;
        assertGridEmpty(c3, new IntRange(1, 9));
    }

    private static void testResyncGating() throws Exception {
        ItemScrollerMassCrafting.clearResyncState();
        TestPlayer player = newPlayer();
        TestWorkbench container = new TestWorkbench(player.inventory, world);
        player.menu = container;
        IntRange grid = new IntRange(1, 9);
        player.inventory.setItem(0, new ItemStack(Blocks.LOG, 1));
        RecordingClicker clicker = new RecordingClicker(container, player, true);
        ItemStack[] logRecipe = emptyGrid(9);
        logRecipe[0] = new ItemStack(Blocks.LOG);

        ItemScrollerMassCrafting.onTransactionRejected(container.networkId);
        ItemScrollerMassCrafting.runMassCraft(logRecipe, new ItemStack(Blocks.PLANKS, 4),
                container, container.getSlot(0), grid, player, world, clicker);
        assert clicker.clicks == 0 : "Must pause clicks while awaiting resync";

        ItemScrollerMassCrafting.onWindowItems(container.networkId);
        ItemScrollerMassCrafting.runMassCraft(logRecipe, new ItemStack(Blocks.PLANKS, 4),
                container, container.getSlot(0), grid, player, world, clicker);
        assert countDropped(player.dropped, Item.byBlock(Blocks.PLANKS)) == 4;

        // Timeout after 20 ticks.
        ItemScrollerMassCrafting.onTransactionRejected(container.networkId);
        for (int i = 0; i < ItemScrollerMassCrafting.MAX_RESYNC_WAIT_TICKS - 1; i++) {
            assert ItemScrollerMassCrafting.isAwaitingResync(container.networkId);
        }
        assert !ItemScrollerMassCrafting.isAwaitingResync(container.networkId);

        // Different window clears state.
        ItemScrollerMassCrafting.onTransactionRejected(99);
        assert !ItemScrollerMassCrafting.isAwaitingResync(container.networkId);

        // Explicit clear.
        ItemScrollerMassCrafting.onTransactionRejected(container.networkId);
        ItemScrollerMassCrafting.clearResyncState();
        assert !ItemScrollerMassCrafting.isAwaitingResync(container.networkId);
    }

    private static void testCraftAsManyItemsAsPossible() throws Exception {
        ItemScrollerMassCrafting.clearResyncState();
        TestPlayer player = newPlayer();
        TestWorkbench container = new TestWorkbench(player.inventory, world);
        player.menu = container;
        IntRange grid = new IntRange(1, 9);
        for (int i = 0; i < 7; i++) {
            player.inventory.setItem(i, new ItemStack(Blocks.COBBLESTONE, 64));
        }
        player.inventory.setItem(7, new ItemStack(Items.REDSTONE, 64));
        player.inventory.setItem(8, new ItemStack(Items.BOW, 1));
        player.inventory.setItem(9, new ItemStack(Items.BOW, 1));
        player.inventory.setItem(10, new ItemStack(Items.BOW, 1));
        RecordingClicker clicker = new RecordingClicker(container, player, true);
        ItemStack[] recipe = dispenserRecipe();
        ItemStack dispenser = new ItemStack(Blocks.DISPENSER);

        ItemScrollerMassCrafting.tryMoveItemsToCraftingGridSlots(
                recipe, dispenser, container, container.getSlot(0), grid, player, world, true, false, clicker);
        ItemScrollerMassCrafting.craftAsManyItemsAsPossible(
                recipe, dispenser, container, container.getSlot(0), grid, player, world, clicker);
        assert countInventory(player, Item.byBlock(Blocks.DISPENSER)) == 3 : "Expected 3 dispensers in inventory";
        assert countInventory(player, Item.byBlock(Blocks.DROPPER)) == 0 : "Crafted dropper!";

        // Stale output slot must be ignored.
        container.getSlot(0).setItem(new ItemStack(Blocks.DISPENSER));
        int before = clicker.clicks;
        ItemScrollerMassCrafting.craftAsManyItemsAsPossible(
                recipe, dispenser, container, container.getSlot(0), grid, player, world, clicker);
        assert clicker.clicks == before;
    }

    private static void testInventory2x2Crafting() throws Exception {
        ItemScrollerMassCrafting.clearResyncState();
        TestPlayer player = newPlayer();
        TestPlayerContainer container = new TestPlayerContainer(player.inventory, world);
        player.menu = container;
        IntRange grid = new IntRange(1, 4);
        player.inventory.setItem(0, new ItemStack(Blocks.PLANKS, 8));
        RecordingClicker clicker = new RecordingClicker(container, player, true);
        ItemStack[] table = new ItemStack[4];
        Arrays.fill(table, new ItemStack(Blocks.PLANKS));

        ItemScrollerMassCrafting.runMassCraft(table, new ItemStack(Blocks.CRAFTING_TABLE),
                container, container.getSlot(0), grid, player, world, clicker);
        assert countDropped(player.dropped, Item.byBlock(Blocks.CRAFTING_TABLE)) == 2;

        // 3x3 dispenser recipe safely returns false in 2x2 grid.
        assert !ItemScrollerMassCrafting.tryMoveItemsToCraftingGridSlots(
                dispenserRecipe(), new ItemStack(Blocks.DISPENSER), container, container.getSlot(0),
                grid, player, world, true, false, clicker);
    }
}
