package xyz.kisde.kisdetweaks.util;

import com.google.common.collect.Lists;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.DefaultedList;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.StandardCopyOption;
import java.util.List;

public final class HotbarStore {
    private static final int MAX_ROWS = 10000;
    private static final List<DefaultedList<ItemStack>> ROWS = Lists.newArrayList();
    private static boolean loaded;
    private static boolean failed;

    private HotbarStore() { }

    private static File file() {
        return new File(Minecraft.getInstance().gameDir, "config/kisdetweaks-hotbars.dat");
    }

    private static void load() {
        if (loaded) return;
        loaded = true;
        File file = file();
        if (!file.isFile()) return;
        try {
            NbtCompound root = NbtIo.read(file);
            if (root == null || !root.contains("Version", 3) || root.getInt("Version") != 1) {
                throw new IllegalStateException("unsupported saved hotbar version");
            }
            if (!root.contains("Rows", 9)) throw new IllegalStateException("missing saved hotbar rows");
            NbtList rows = (NbtList) root.get("Rows");
            if (rows.size() > 0 && rows.getElementType() != 10) throw new IllegalStateException("invalid saved hotbar rows");
            if (rows.size() > MAX_ROWS) throw new IllegalStateException("saved hotbar file exceeds 10000 rows");
            for (int i = 0; i < rows.size(); i++) {
                NbtList items = rows.getCompound(i).getList("Items", 10);
                if (items.size() != 9) throw new IllegalStateException("invalid saved hotbar width");
                DefaultedList<ItemStack> row = DefaultedList.of(9, ItemStack.EMPTY);
                for (int j = 0; j < 9; j++) row.set(j, new ItemStack(items.getCompound(j)));
                ROWS.add(row);
            }
        } catch (Exception e) {
            ROWS.clear();
            failed = true;
            System.err.println("KisdeTweaks could not read saved hotbars; preserving the file: " + e.getMessage());
        }
    }

    public static int size() { load(); return ROWS.size(); }

    public static DefaultedList<ItemStack> get(int index) { load(); return ROWS.get(index); }

    public static void saveCurrent(int index) {
        load();
        if (failed) return;
        if (index == ROWS.size() && ROWS.size() >= MAX_ROWS) {
            InventoryManager.message("Maximum " + MAX_ROWS + " saved hotbars");
            return;
        }
        DefaultedList<ItemStack> row = DefaultedList.of(9, ItemStack.EMPTY);
        for (int i = 0; i < 9; i++) row.set(i, Minecraft.getInstance().player.inventory.getItem(i).copy());
        if (index == ROWS.size()) {
            ROWS.add(row);
            if (!write()) ROWS.remove(index);
        } else {
            DefaultedList<ItemStack> previous = ROWS.set(index, row);
            if (!write()) ROWS.set(index, previous);
        }
    }

    public static void loadToPlayer(int index) {
        load();
        Minecraft mc = Minecraft.getInstance();
        if (failed || mc.player == null || mc.interactionManager == null || !mc.interactionManager.hasCreativeInventory()) return;
        DefaultedList<ItemStack> row = ROWS.get(index);
        for (int i = 0; i < 9; i++) {
            ItemStack stack = row.get(i).copy();
            mc.player.inventory.setItem(i, stack);
            mc.interactionManager.addItemToCreativeMenu(stack, 36 + i);
        }
        mc.player.playerMenu.updateListeners();
    }

    public static void delete(int index) {
        load();
        if (failed) return;
        DefaultedList<ItemStack> previous = ROWS.remove(index);
        if (!write()) ROWS.add(index, previous);
    }

    private static boolean write() {
        try {
            NbtList rows = new NbtList();
            for (DefaultedList<ItemStack> row : ROWS) {
                NbtCompound rowTag = new NbtCompound();
                NbtList items = new NbtList();
                for (ItemStack stack : row) items.addElement(stack.writeNbt(new NbtCompound()));
                rowTag.put("Items", items);
                rows.addElement(rowTag);
            }
            NbtCompound root = new NbtCompound();
            root.putInt("Version", 1);
            root.put("Rows", rows);
            File file = file();
            File parent = file.getParentFile();
            if (!parent.isDirectory() && !parent.mkdirs()) throw new IllegalStateException("cannot create config directory");
            File temp = new File(parent, file.getName() + ".tmp");
            NbtIo.write(root, temp);
            if (file.isFile()) Files.copy(file.toPath(), new File(parent, file.getName() + ".bak").toPath(), StandardCopyOption.REPLACE_EXISTING);
            try {
                Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (Exception e) {
            InventoryManager.message("Could not save hotbars: " + e.getMessage());
            return false;
        }
    }
}
