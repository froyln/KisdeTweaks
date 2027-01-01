import java.lang.reflect.Field;
import java.util.Arrays;
import net.minecraft.Bootstrap;
import net.minecraft.block.Blocks;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.world.World;
import sun.misc.Unsafe;
import xyz.kisde.kisdetweaks.util.StoredCraftingRecipe;

public class StoredCraftingRecipeTest {
    public static void main(String[] args) throws Exception {
        Bootstrap.init();
        Field field = Unsafe.class.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        World world = (World) ((Unsafe) field.get(null)).allocateInstance(ClientWorld.class);

        ItemStack[] table = new ItemStack[9];
        Arrays.fill(table, ItemStack.EMPTY);
        table[4] = table[5] = table[7] = table[8] = new ItemStack(Blocks.PLANKS);
        StoredCraftingRecipe tableRecipe = recipe(table, new ItemStack(Blocks.CRAFTING_TABLE));
        ItemStack[] compacted = tableRecipe.getInventoryRecipeItems(world);
        assert compacted.length == 4;
        assert compacted[0] == table[4] && table[0].isEmpty();
        assert recipe(table, new ItemStack(Blocks.CHEST)).getInventoryRecipeItems(world) == table;

        Arrays.fill(table, ItemStack.EMPTY);
        table[0] = table[1] = table[2] = new ItemStack(Items.WHEAT);
        assert recipe(table, new ItemStack(Items.BREAD)).getInventoryRecipeItems(world) == table;

        Arrays.fill(table, ItemStack.EMPTY);
        table[0] = new ItemStack(Items.GUNPOWDER);
        table[8] = new ItemStack(Items.PAPER);
        ItemStack fireworks = new ItemStack(Items.FIREWORKS, 3);
        net.minecraft.nbt.NbtCompound tag = new net.minecraft.nbt.NbtCompound();
        net.minecraft.nbt.NbtCompound flight = new net.minecraft.nbt.NbtCompound();
        flight.putByte("Flight", (byte) 1);
        tag.put("Fireworks", flight);
        fireworks.setNbt(tag);
        assert recipe(table, fireworks).getInventoryRecipeItems(world).length == 4;
        System.out.println("StoredCraftingRecipeTest passed");
    }

    private static StoredCraftingRecipe recipe(ItemStack[] ingredients, ItemStack result) {
        return new StoredCraftingRecipe() {
            public ItemStack[] getRecipeItems() { return ingredients; }
            public ItemStack getResult() { return result; }
        };
    }
}
