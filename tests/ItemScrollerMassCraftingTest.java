import com.mojang.authlib.GameProfile;
import fi.dy.masa.malilib.util.data.IntRange;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.entity.player.PlayerCapabilities;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerPlayer;
import net.minecraft.inventory.ContainerWorkbench;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.stats.StatBase;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import sun.misc.Unsafe;
import xyz.kisde.kisdetweaks.util.ItemScrollerMassCrafting;

public class ItemScrollerMassCraftingTest {
    private static Unsafe unsafe;
    private static World world;

    private static final class TestPlayer extends EntityPlayer {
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
        public EntityItem dropItem(ItemStack droppedItem, boolean dropAround, boolean traceItem) {
            if (droppedItem != null && !droppedItem.isEmpty()) {
                dropped.add(droppedItem.copy());
            }
            return null;
        }

        @Override
        public void unlockRecipes(List<IRecipe> recipes) {}

        @Override
        public void addStat(StatBase stat, int amount) {}

        @Override
        public boolean canUseCommand(int permLevel, String commandName) {
            return false;
        }

        @Override
        public BlockPos getPosition() {
            return BlockPos.ORIGIN;
        }
    }

    private static final class TestWorkbench extends ContainerWorkbench {
        private final World testWorld;

        TestWorkbench(InventoryPlayer inv, World testWorld) {
            super(inv, testWorld, BlockPos.ORIGIN);
            this.testWorld = testWorld;
            this.windowId = 7;
        }

        @Override
        public void onCraftMatrixChanged(IInventory inventoryIn) {
            craftResult.setInventorySlotContents(0, CraftingManager.findMatchingResult(craftMatrix, testWorld));
        }
    }

    private static final class TestPlayerContainer extends ContainerPlayer {
        private final World testWorld;

        TestPlayerContainer(InventoryPlayer inv, World testWorld) {
            super(inv, true, inv.player);
            this.testWorld = testWorld;
            this.windowId = 0;
        }

        @Override
        public void onCraftMatrixChanged(IInventory inventoryIn) {
            craftResult.setInventorySlotContents(0, CraftingManager.findMatchingResult(craftMatrix, testWorld));
        }
    }

    private static final class RecordingClicker implements ItemScrollerMassCrafting.SlotClicker {
        final Container container;
        final EntityPlayer player;
        final boolean carpetCtrlQ;
        int clicks;
        int gridClicks;

        RecordingClicker(Container container, EntityPlayer player, boolean carpetCtrlQ) {
            this.container = container;
            this.player = player;
            this.carpetCtrlQ = carpetCtrlQ;
        }

        @Override
        public void click(int slotNum, int mouseButton, ClickType type) {
            clicks++;
            if (slotNum >= 1 && slotNum <= 9 && type != ClickType.THROW) {
                gridClicks++;
            }
            if (carpetCtrlQ && slotNum == 0 && mouseButton == 1 && type == ClickType.THROW) {
                Slot slot0 = container.getSlot(0);
                int guard = 0;
                while (slot0.getHasStack() && guard++ < 128) {
                    container.slotClick(0, 0, ClickType.THROW, player);
                }
                return;
            }
            container.slotClick(slotNum, mouseButton, type, player);
        }
    }

    public static void main(String[] args) throws Exception {
        Bootstrap.register();
        Field f = Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        unsafe = (Unsafe) f.get(null);
        world = (World) unsafe.allocateInstance(WorldClient.class);
        Field remote = World.class.getDeclaredField("isRemote");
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
        player.inventory = new InventoryPlayer(player);
        player.capabilities = new PlayerCapabilities();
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
            if (s.getItem() == item) total += s.getCount();
        }
        return total;
    }

    private static int countInventory(EntityPlayer player, Item item) {
        int total = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack s = player.inventory.getStackInSlot(i);
            if (!s.isEmpty() && s.getItem() == item) total += s.getCount();
        }
        return total;
    }

    private static void assertGridEmpty(Container container, IntRange range) {
        for (int i = range.getFirst(); i <= range.getLast(); i++) {
            assert !container.getSlot(i).getHasStack() : "Expected empty grid slot " + i + ", got " + container.getSlot(i).getStack();
        }
    }

    private static void testDispenserMassCraftCarpet() throws Exception {
        ItemScrollerMassCrafting.clearResyncState();
        TestPlayer player = newPlayer();
        TestWorkbench container = new TestWorkbench(player.inventory, world);
        player.openContainer = container;
        IntRange grid = new IntRange(1, 9);
        for (int i = 0; i < 7; i++) {
            player.inventory.setInventorySlotContents(i, new ItemStack(Blocks.COBBLESTONE, 64));
        }
        player.inventory.setInventorySlotContents(7, new ItemStack(Items.REDSTONE, 64));
        for (int i = 8; i < 13; i++) {
            player.inventory.setInventorySlotContents(i, new ItemStack(Items.BOW, 1));
        }
        RecordingClicker clicker = new RecordingClicker(container, player, true);
        ItemStack[] recipe = dispenserRecipe();
        ItemStack dispenser = new ItemStack(Blocks.DISPENSER);
        ItemScrollerMassCrafting.runMassCraft(recipe, dispenser, container, container.getSlot(0), grid, player, world, clicker);

        assert countDropped(player.dropped, Item.getItemFromBlock(Blocks.DISPENSER)) == 5 : "Expected 5 dispensers, got " + player.dropped;
        assert countDropped(player.dropped, Item.getItemFromBlock(Blocks.DROPPER)) == 0 : "Crafted dropper!";
        assert container.getSlot(1).getStack().getCount() == 59;
        assert container.getSlot(8).getStack().getCount() == 59;
        assert !container.getSlot(5).getHasStack();
        // Cobble & redstone should NOT have been topped up after initial fill.
        int clicksAfterFirst = clicker.gridClicks;
        player.inventory.setInventorySlotContents(8, new ItemStack(Items.BOW, 1));
        ItemScrollerMassCrafting.runMassCraft(recipe, dispenser, container, container.getSlot(0), grid, player, world, clicker);
        assert clicker.gridClicks - clicksAfterFirst == 1 : "Expected single bow click without churning cobble/redstone, got " + (clicker.gridClicks - clicksAfterFirst);
        assert countDropped(player.dropped, Item.getItemFromBlock(Blocks.DISPENSER)) == 6;
        assert countDropped(player.dropped, Item.getItemFromBlock(Blocks.DROPPER)) == 0;
    }

    private static void testDispenserOutOfBowsEmptyGrid() throws Exception {
        ItemScrollerMassCrafting.clearResyncState();
        TestPlayer player = newPlayer();
        TestWorkbench container = new TestWorkbench(player.inventory, world);
        player.openContainer = container;
        IntRange grid = new IntRange(1, 9);
        player.inventory.setInventorySlotContents(0, new ItemStack(Blocks.COBBLESTONE, 64));
        player.inventory.setInventorySlotContents(1, new ItemStack(Items.REDSTONE, 64));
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
        player.openContainer = container;
        IntRange grid = new IntRange(1, 9);
        for (int s : new int[]{1, 2, 3, 4, 6, 7, 9}) {
            container.getSlot(s).putStack(new ItemStack(Blocks.COBBLESTONE, 64));
        }
        container.getSlot(8).putStack(new ItemStack(Items.REDSTONE, 64));
        // Simulate stale SPacketSetSlot(0, Dispenser) after bow is gone.
        container.getSlot(0).putStack(new ItemStack(Blocks.DISPENSER));
        RecordingClicker clicker = new RecordingClicker(container, player, true);
        ItemStack[] recipe = dispenserRecipe();
        ItemStack dispenser = new ItemStack(Blocks.DISPENSER);

        assert !ItemScrollerMassCrafting.isCraftingOutputValid(recipe, dispenser, container, container.getSlot(0), grid, world);
        ItemScrollerMassCrafting.runMassCraft(recipe, dispenser, container, container.getSlot(0), grid, player, world, clicker);
        assert countDropped(player.dropped, Item.getItemFromBlock(Blocks.DROPPER)) == 0;
        assert countDropped(player.dropped, Item.getItemFromBlock(Blocks.DISPENSER)) == 0;
        assert clicker.clicks == 0;
    }

    private static void testDispenserMidStreamBowArrival() throws Exception {
        ItemScrollerMassCrafting.clearResyncState();
        TestPlayer player = newPlayer();
        TestWorkbench container = new TestWorkbench(player.inventory, world);
        player.openContainer = container;
        IntRange grid = new IntRange(1, 9);
        for (int i = 0; i < 7; i++) {
            player.inventory.setInventorySlotContents(i, new ItemStack(Blocks.COBBLESTONE, 64));
        }
        player.inventory.setInventorySlotContents(7, new ItemStack(Items.REDSTONE, 64));
        player.inventory.setInventorySlotContents(8, new ItemStack(Items.BOW, 1));
        RecordingClicker clicker = new RecordingClicker(container, player, true);
        ItemStack[] recipe = dispenserRecipe();
        ItemStack dispenser = new ItemStack(Blocks.DISPENSER);

        ItemScrollerMassCrafting.runMassCraft(recipe, dispenser, container, container.getSlot(0), grid, player, world, clicker);
        assert countDropped(player.dropped, Item.getItemFromBlock(Blocks.DISPENSER)) == 1;
        assert countDropped(player.dropped, Item.getItemFromBlock(Blocks.DROPPER)) == 0;

        // Add two more bows and tick mass craft again.
        player.inventory.setInventorySlotContents(8, new ItemStack(Items.BOW, 1));
        player.inventory.setInventorySlotContents(9, new ItemStack(Items.BOW, 1));
        ItemScrollerMassCrafting.runMassCraft(recipe, dispenser, container, container.getSlot(0), grid, player, world, clicker);
        assert countDropped(player.dropped, Item.getItemFromBlock(Blocks.DISPENSER)) == 3;
        assert countDropped(player.dropped, Item.getItemFromBlock(Blocks.DROPPER)) == 0;
    }

    private static void testIronBlockWith64IronCarpet() throws Exception {
        ItemScrollerMassCrafting.clearResyncState();
        TestPlayer player = newPlayer();
        TestWorkbench container = new TestWorkbench(player.inventory, world);
        player.openContainer = container;
        IntRange grid = new IntRange(1, 9);
        player.inventory.setInventorySlotContents(0, new ItemStack(Items.IRON_INGOT, 64));
        RecordingClicker clicker = new RecordingClicker(container, player, true);

        ItemScrollerMassCrafting.runMassCraft(ironBlockRecipe(), new ItemStack(Blocks.IRON_BLOCK),
                container, container.getSlot(0), grid, player, world, clicker);

        assert countDropped(player.dropped, Item.getItemFromBlock(Blocks.IRON_BLOCK)) == 7 : "Expected 7 iron blocks, got " + player.dropped;
        assert countDropped(player.dropped, Items.IRON_NUGGET) == 0 : "Crafted iron nuggets!";
        assert countInventory(player, Items.IRON_INGOT) == 1 : "Expected 1 iron left in inventory";
        assertGridEmpty(container, grid);
    }

    private static void testChestInsufficientAndExcessPlanks() throws Exception {
        ItemScrollerMassCrafting.clearResyncState();
        TestPlayer player = newPlayer();
        TestWorkbench container = new TestWorkbench(player.inventory, world);
        player.openContainer = container;
        IntRange grid = new IntRange(1, 9);
        player.inventory.setInventorySlotContents(0, new ItemStack(Blocks.PLANKS, 5));
        RecordingClicker clicker = new RecordingClicker(container, player, true);

        ItemScrollerMassCrafting.runMassCraft(chestRecipe(), new ItemStack(Blocks.CHEST),
                container, container.getSlot(0), grid, player, world, clicker);
        assert player.dropped.isEmpty();
        assertGridEmpty(container, grid);

        player.inventory.setInventorySlotContents(0, new ItemStack(Blocks.PLANKS, 64));
        player.inventory.setInventorySlotContents(1, new ItemStack(Blocks.PLANKS, 3));
        ItemScrollerMassCrafting.runMassCraft(chestRecipe(), new ItemStack(Blocks.CHEST),
                container, container.getSlot(0), grid, player, world, clicker);
        assert countDropped(player.dropped, Item.getItemFromBlock(Blocks.CHEST)) == 8 : "Expected 8 chests, got " + player.dropped;
        assert countDropped(player.dropped, Item.getItemFromBlock(Blocks.WOODEN_SLAB)) == 0;
        assert countDropped(player.dropped, Item.getItemFromBlock(Blocks.WOODEN_BUTTON)) == 0;
        assert countInventory(player, Item.getItemFromBlock(Blocks.PLANKS)) == 3;
    }

    private static void testHopperWithExcessIronAndTwoChests() throws Exception {
        ItemScrollerMassCrafting.clearResyncState();
        TestPlayer player = newPlayer();
        TestWorkbench container = new TestWorkbench(player.inventory, world);
        player.openContainer = container;
        IntRange grid = new IntRange(1, 9);
        player.inventory.setInventorySlotContents(0, new ItemStack(Items.IRON_INGOT, 64));
        player.inventory.setInventorySlotContents(1, new ItemStack(Blocks.CHEST, 2));
        RecordingClicker clicker = new RecordingClicker(container, player, true);

        ItemScrollerMassCrafting.runMassCraft(hopperRecipe(), new ItemStack(Blocks.HOPPER),
                container, container.getSlot(0), grid, player, world, clicker);
        assert countDropped(player.dropped, Item.getItemFromBlock(Blocks.HOPPER)) == 2 : "Expected 2 hoppers, got " + player.dropped;
        assert countDropped(player.dropped, Items.IRON_HELMET) == 0;
        assert countDropped(player.dropped, Items.MINECART) == 0;
    }

    private static void testMultiOutputPlanksAndTorches() throws Exception {
        ItemScrollerMassCrafting.clearResyncState();
        TestPlayer player = newPlayer();
        TestWorkbench container = new TestWorkbench(player.inventory, world);
        player.openContainer = container;
        IntRange grid = new IntRange(1, 9);
        player.inventory.setInventorySlotContents(0, new ItemStack(Blocks.LOG, 2));
        RecordingClicker clicker = new RecordingClicker(container, player, true);
        ItemStack[] logRecipe = emptyGrid(9);
        logRecipe[0] = new ItemStack(Blocks.LOG);
        ItemScrollerMassCrafting.runMassCraft(logRecipe, new ItemStack(Blocks.PLANKS, 4),
                container, container.getSlot(0), grid, player, world, clicker);
        assert countDropped(player.dropped, Item.getItemFromBlock(Blocks.PLANKS)) == 8 : "Expected 8 planks from 2 logs, got " + player.dropped;
        assert player.dropped.size() == 2 : "Expected 2 batch drops of 4 planks, got " + player.dropped.size();

        player.dropped.clear();
        player.inventory.setInventorySlotContents(0, new ItemStack(Items.COAL, 3));
        player.inventory.setInventorySlotContents(1, new ItemStack(Items.STICK, 3));
        ItemStack[] torchRecipe = emptyGrid(9);
        torchRecipe[0] = new ItemStack(Items.COAL);
        torchRecipe[3] = new ItemStack(Items.STICK);
        ItemScrollerMassCrafting.runMassCraft(torchRecipe, new ItemStack(Blocks.TORCH, 4),
                container, container.getSlot(0), grid, player, world, clicker);
        assert countDropped(player.dropped, Item.getItemFromBlock(Blocks.TORCH)) == 12 : "Expected 12 torches, got " + player.dropped;
    }

    private static void testPartialStacksAssembly() throws Exception {
        ItemScrollerMassCrafting.clearResyncState();
        TestPlayer player = newPlayer();
        TestWorkbench container = new TestWorkbench(player.inventory, world);
        player.openContainer = container;
        IntRange grid = new IntRange(1, 9);
        player.inventory.setInventorySlotContents(0, new ItemStack(Items.IRON_INGOT, 5));
        player.inventory.setInventorySlotContents(1, new ItemStack(Items.IRON_INGOT, 5));
        RecordingClicker clicker = new RecordingClicker(container, player, true);
        boolean ready = ItemScrollerMassCrafting.tryMoveItemsToCraftingGridSlots(
                ironBlockRecipe(), new ItemStack(Blocks.IRON_BLOCK), container, container.getSlot(0),
                grid, player, world, true, false, clicker);
        assert ready;
        assert ItemScrollerMassCrafting.isCraftingOutputValid(ironBlockRecipe(), new ItemStack(Blocks.IRON_BLOCK),
                container, container.getSlot(0), grid, world);

        TestPlayer player2 = newPlayer();
        TestWorkbench container2 = new TestWorkbench(player2.inventory, world);
        player2.openContainer = container2;
        container2.getSlot(1).putStack(new ItemStack(Items.IRON_INGOT, 1));
        player2.inventory.setInventorySlotContents(0, new ItemStack(Items.IRON_INGOT, 8));
        RecordingClicker clicker2 = new RecordingClicker(container2, player2, true);
        ItemScrollerMassCrafting.runMassCraft(ironBlockRecipe(), new ItemStack(Blocks.IRON_BLOCK),
                container2, container2.getSlot(0), grid, player2, world, clicker2);
        assert countDropped(player2.dropped, Item.getItemFromBlock(Blocks.IRON_BLOCK)) == 1;
        assert countDropped(player2.dropped, Items.IRON_NUGGET) == 0;
    }

    private static void testCakeContainerRemainders() throws Exception {
        ItemScrollerMassCrafting.clearResyncState();
        TestPlayer player = newPlayer();
        TestWorkbench container = new TestWorkbench(player.inventory, world);
        player.openContainer = container;
        IntRange grid = new IntRange(1, 9);
        ItemStack[] cake = emptyGrid(9);
        cake[0] = cake[1] = cake[2] = new ItemStack(Items.MILK_BUCKET);
        cake[3] = cake[5] = new ItemStack(Items.SUGAR);
        cake[4] = new ItemStack(Items.EGG);
        cake[6] = cake[7] = cake[8] = new ItemStack(Items.WHEAT);

        player.inventory.setInventorySlotContents(0, new ItemStack(Items.MILK_BUCKET));
        player.inventory.setInventorySlotContents(1, new ItemStack(Items.MILK_BUCKET));
        player.inventory.setInventorySlotContents(2, new ItemStack(Items.MILK_BUCKET));
        player.inventory.setInventorySlotContents(3, new ItemStack(Items.SUGAR, 2));
        player.inventory.setInventorySlotContents(4, new ItemStack(Items.EGG, 1));
        player.inventory.setInventorySlotContents(5, new ItemStack(Items.WHEAT, 3));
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
        player.openContainer = container;
        player.inventory.currentItem = 0;
        player.inventory.setInventorySlotContents(0, new ItemStack(Blocks.COBBLESTONE, 10));
        for (int i = 1; i < 36; i++) {
            player.inventory.setInventorySlotContents(i, new ItemStack(Blocks.STONE, 64));
        }
        RecordingClicker clicker = new RecordingClicker(container, player, false);
        assert ItemScrollerMassCrafting.clearCursor(container, player, clicker);
        assert clicker.clicks == 0 : "clearCursor must inspect cursor, not selected hotbar item";
        assert player.dropped.isEmpty();

        // Cursor has 12 cobble, empty hotbar item, empty slot exists -> moved to empty slot.
        TestPlayer p2 = newPlayer();
        TestWorkbench c2 = new TestWorkbench(p2.inventory, world);
        p2.openContainer = c2;
        p2.inventory.setItemStack(new ItemStack(Blocks.COBBLESTONE, 12));
        RecordingClicker k2 = new RecordingClicker(c2, p2, false);
        assert ItemScrollerMassCrafting.clearCursor(c2, p2, k2);
        assert p2.inventory.getItemStack().isEmpty();
        assert countInventory(p2, Item.getItemFromBlock(Blocks.COBBLESTONE)) == 12;
        assert p2.dropped.isEmpty();

        // Cursor has 12 cobble, inventory full with partial cobble slot (limit 64) -> merged, never into grid.
        TestPlayer p3 = newPlayer();
        TestWorkbench c3 = new TestWorkbench(p3.inventory, world);
        p3.openContainer = c3;
        for (int i = 0; i < 35; i++) {
            p3.inventory.setInventorySlotContents(i, new ItemStack(Blocks.STONE, 64));
        }
        p3.inventory.setInventorySlotContents(35, new ItemStack(Blocks.COBBLESTONE, 60));
        p3.inventory.setItemStack(new ItemStack(Blocks.COBBLESTONE, 12));
        RecordingClicker k3 = new RecordingClicker(c3, p3, false);
        assert ItemScrollerMassCrafting.clearCursor(c3, p3, k3);
        assert p3.inventory.getItemStack().isEmpty();
        assert p3.inventory.getStackInSlot(35).getCount() == 64;
        assert countDropped(p3.dropped, Item.getItemFromBlock(Blocks.COBBLESTONE)) == 8;
        assertGridEmpty(c3, new IntRange(1, 9));
    }

    private static void testResyncGating() throws Exception {
        ItemScrollerMassCrafting.clearResyncState();
        TestPlayer player = newPlayer();
        TestWorkbench container = new TestWorkbench(player.inventory, world);
        player.openContainer = container;
        IntRange grid = new IntRange(1, 9);
        player.inventory.setInventorySlotContents(0, new ItemStack(Blocks.LOG, 1));
        RecordingClicker clicker = new RecordingClicker(container, player, true);
        ItemStack[] logRecipe = emptyGrid(9);
        logRecipe[0] = new ItemStack(Blocks.LOG);

        ItemScrollerMassCrafting.onTransactionRejected(container.windowId);
        ItemScrollerMassCrafting.runMassCraft(logRecipe, new ItemStack(Blocks.PLANKS, 4),
                container, container.getSlot(0), grid, player, world, clicker);
        assert clicker.clicks == 0 : "Must pause clicks while awaiting resync";

        ItemScrollerMassCrafting.onWindowItems(container.windowId);
        ItemScrollerMassCrafting.runMassCraft(logRecipe, new ItemStack(Blocks.PLANKS, 4),
                container, container.getSlot(0), grid, player, world, clicker);
        assert countDropped(player.dropped, Item.getItemFromBlock(Blocks.PLANKS)) == 4;

        // Timeout after 20 ticks.
        ItemScrollerMassCrafting.onTransactionRejected(container.windowId);
        for (int i = 0; i < ItemScrollerMassCrafting.MAX_RESYNC_WAIT_TICKS - 1; i++) {
            assert ItemScrollerMassCrafting.isAwaitingResync(container.windowId);
        }
        assert !ItemScrollerMassCrafting.isAwaitingResync(container.windowId);

        // Different window clears state.
        ItemScrollerMassCrafting.onTransactionRejected(99);
        assert !ItemScrollerMassCrafting.isAwaitingResync(container.windowId);

        // Explicit clear.
        ItemScrollerMassCrafting.onTransactionRejected(container.windowId);
        ItemScrollerMassCrafting.clearResyncState();
        assert !ItemScrollerMassCrafting.isAwaitingResync(container.windowId);
    }

    private static void testCraftAsManyItemsAsPossible() throws Exception {
        ItemScrollerMassCrafting.clearResyncState();
        TestPlayer player = newPlayer();
        TestWorkbench container = new TestWorkbench(player.inventory, world);
        player.openContainer = container;
        IntRange grid = new IntRange(1, 9);
        for (int i = 0; i < 7; i++) {
            player.inventory.setInventorySlotContents(i, new ItemStack(Blocks.COBBLESTONE, 64));
        }
        player.inventory.setInventorySlotContents(7, new ItemStack(Items.REDSTONE, 64));
        player.inventory.setInventorySlotContents(8, new ItemStack(Items.BOW, 1));
        player.inventory.setInventorySlotContents(9, new ItemStack(Items.BOW, 1));
        player.inventory.setInventorySlotContents(10, new ItemStack(Items.BOW, 1));
        RecordingClicker clicker = new RecordingClicker(container, player, true);
        ItemStack[] recipe = dispenserRecipe();
        ItemStack dispenser = new ItemStack(Blocks.DISPENSER);

        ItemScrollerMassCrafting.tryMoveItemsToCraftingGridSlots(
                recipe, dispenser, container, container.getSlot(0), grid, player, world, true, false, clicker);
        ItemScrollerMassCrafting.craftAsManyItemsAsPossible(
                recipe, dispenser, container, container.getSlot(0), grid, player, world, clicker);
        assert countInventory(player, Item.getItemFromBlock(Blocks.DISPENSER)) == 3 : "Expected 3 dispensers in inventory";
        assert countInventory(player, Item.getItemFromBlock(Blocks.DROPPER)) == 0 : "Crafted dropper!";

        // Stale output slot must be ignored.
        container.getSlot(0).putStack(new ItemStack(Blocks.DISPENSER));
        int before = clicker.clicks;
        ItemScrollerMassCrafting.craftAsManyItemsAsPossible(
                recipe, dispenser, container, container.getSlot(0), grid, player, world, clicker);
        assert clicker.clicks == before;
    }

    private static void testInventory2x2Crafting() throws Exception {
        ItemScrollerMassCrafting.clearResyncState();
        TestPlayer player = newPlayer();
        TestPlayerContainer container = new TestPlayerContainer(player.inventory, world);
        player.openContainer = container;
        IntRange grid = new IntRange(1, 4);
        player.inventory.setInventorySlotContents(0, new ItemStack(Blocks.PLANKS, 8));
        RecordingClicker clicker = new RecordingClicker(container, player, true);
        ItemStack[] table = new ItemStack[4];
        Arrays.fill(table, new ItemStack(Blocks.PLANKS));

        ItemScrollerMassCrafting.runMassCraft(table, new ItemStack(Blocks.CRAFTING_TABLE),
                container, container.getSlot(0), grid, player, world, clicker);
        assert countDropped(player.dropped, Item.getItemFromBlock(Blocks.CRAFTING_TABLE)) == 2;

        // 3x3 dispenser recipe safely returns false in 2x2 grid.
        assert !ItemScrollerMassCrafting.tryMoveItemsToCraftingGridSlots(
                dispenserRecipe(), new ItemStack(Blocks.DISPENSER), container, container.getSlot(0),
                grid, player, world, true, false, clicker);
    }
}
