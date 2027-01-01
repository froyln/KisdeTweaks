package xyz.kisde.kisdetweaks.util;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;
import java.util.*;

/** Local templates only; applying a profile never creates items. */
public final class InventoryProfiles {
    private static final Map<String, List<ItemStack>> PROFILES = new TreeMap<>();
    private static final Set<Integer> LOCKED = new HashSet<>();
    private static boolean loaded, failed;
    public static final int[] GEAR_SLOTS = {36,37,38,39,40,41,42,43,44,5,6,7,8,45};
    private InventoryProfiles() {}
    private static File file() { return new File(Minecraft.getInstance().gameDir, "config/kisdetweaks-inventory.dat"); }
    private static void load() {
        if (loaded) return;
        loaded = true;
        if (!file().isFile()) return;
        try {
            NbtCompound root = NbtIo.read(file());
            if (root == null || root.getInt("Version") != 1) throw new IllegalStateException("Unknown inventory data version");
            if (!root.contains("Locked", 11) || !root.contains("Profiles", 9)) {
                throw new IllegalStateException("Invalid inventory data");
            }
            for (int index : root.getIntArray("Locked")) {
                if (index < 0 || index >= 41) throw new IllegalStateException("Invalid locked slot");
                LOCKED.add(index);
            }
            NbtList profiles = (NbtList) root.get("Profiles");
            if (profiles.size() > 0 && profiles.getElementType() != 10) {
                throw new IllegalStateException("Invalid profile list");
            }
            if (profiles.size() > 64) throw new IllegalStateException("Too many profiles");
            for (int i = 0; i < profiles.size(); i++) {
                NbtCompound tag = profiles.getCompound(i);
                String name = tag.getString("Name");
                NbtList items = tag.getList("Items", 10);
                if (name.isEmpty() || name.length() > 64 || PROFILES.containsKey(name) || items.size() != GEAR_SLOTS.length) throw new IllegalStateException("Invalid profile");
                List<ItemStack> gear = new ArrayList<>();
                for (int j = 0; j < items.size(); j++) gear.add(new ItemStack(items.getCompound(j)));
                PROFILES.put(name, gear);
            }
        } catch (Exception e) {
            PROFILES.clear();
            LOCKED.clear();
            failed = true;
            InventoryManager.message("Cannot read inventory profiles; original file preserved: " + e.getMessage());
        }
    }
    public static boolean locked(int index) { load(); return failed || LOCKED.contains(index); }
    public static void toggleLock(int index) { setLocked(index,!locked(index)); }
    public static void setLocked(int index,boolean locked) {
        load();
        if (failed || index<0 || index>=41) return;
        boolean changed=locked?LOCKED.add(index):LOCKED.remove(index);
        if (changed && !write()) {
            if (locked) LOCKED.remove(index);
            else LOCKED.add(index);
        }
    }
    public static List<String> names() { load(); return failed ? new ArrayList<>() : new ArrayList<>(PROFILES.keySet()); }
    public static List<ItemStack> get(String name) {
        load();
        if (failed) return null;
        List<ItemStack> items = PROFILES.get(name);
        if (items == null) return null;
        List<ItemStack> copy = new ArrayList<>();
        for (ItemStack stack : items) copy.add(stack.copy());
        return copy;
    }
    public static void save(String name) {
        load();
        name = name.trim();
        Minecraft mc = Minecraft.getInstance();
        if (failed || mc.player == null || name.isEmpty() || name.length() > 64) return;
        if (!PROFILES.containsKey(name) && PROFILES.size() >= 64) { InventoryManager.message("Maximum 64 profiles"); return; }
        List<ItemStack> gear = new ArrayList<>();
        for (int slot : GEAR_SLOTS) gear.add(mc.player.playerMenu.getSlot(slot).getItem().copy());
        List<ItemStack> previous = PROFILES.put(name, gear);
        if (write()) InventoryManager.message("Saved gear profile: " + name);
        else if (previous == null) PROFILES.remove(name);
        else PROFILES.put(name, previous);
    }
    public static boolean delete(String name) {
        load();
        if (failed) return false;
        List<ItemStack> previous = PROFILES.remove(name);
        if (previous == null) return false;
        if (write()) return true;
        PROFILES.put(name, previous);
        return false;
    }
    private static boolean write() {
        if (failed) return false;
        try {
            NbtCompound root = new NbtCompound();
            root.putInt("Version", 1);
            root.putIntArray("Locked", LOCKED.stream().mapToInt(Integer::intValue).sorted().toArray());
            NbtList profiles = new NbtList();
            for (Map.Entry<String,List<ItemStack>> entry : PROFILES.entrySet()) {
                NbtCompound tag = new NbtCompound();
                tag.putString("Name", entry.getKey());
                NbtList items = new NbtList();
                for (ItemStack stack : entry.getValue()) items.addElement(stack.writeNbt(new NbtCompound()));
                tag.put("Items", items);
                profiles.addElement(tag);
            }
            root.put("Profiles", profiles);
            File target = file(), parent = target.getParentFile();
            if (!parent.isDirectory() && !parent.mkdirs()) throw new IllegalStateException("Cannot create config directory");
            File temp = new File(parent, target.getName() + ".tmp");
            NbtIo.write(root, temp);
            if (target.isFile()) Files.copy(target.toPath(), new File(parent, target.getName()+".bak").toPath(), StandardCopyOption.REPLACE_EXISTING);
            try { Files.move(temp.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException e) { Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING); }
            return true;
        } catch (Exception e) { InventoryManager.message("Could not save inventory profiles: " + e.getMessage()); return false; }
    }
}
