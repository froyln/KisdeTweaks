import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Bootstrap;
import net.minecraft.block.Blocks;
import net.minecraft.client.render.block.BlockLayer;
import net.minecraft.client.render.vertex.BufferBuilder;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldView;
import xyz.kisde.kisdetweaks.util.CompleteSchematicSection;

public class CompleteSchematicSectionTest {
    public static void main(String[] args) throws Exception {
        Bootstrap.init();
        BlockPos sectionOrigin = new BlockPos(-32, 64, 16);
        BlockPos matchingWorldBlock = sectionOrigin;
        BlockPos second = sectionOrigin.add(1, 0, 0);
        WorldView schematic = (WorldView) Proxy.newProxyInstance(
                WorldView.class.getClassLoader(), new Class<?>[]{WorldView.class}, (proxy, method, values) -> {
                    if (method.getName().equals("getBlockState")) {
                        BlockPos pos = (BlockPos) values[0];
                        return pos.equals(matchingWorldBlock) || pos.equals(second)
                                ? Blocks.STONE.defaultState() : Blocks.AIR.defaultState();
                    }
                    throw new AssertionError(method);
                });
        List<BlockPos> drawn = new ArrayList<>();
        CompleteSchematicSection section = new CompleteSchematicSection(sectionOrigin, schematic, pos -> true,
                (state, pos, access, buffer) -> {
                    assert access == schematic;
                    drawn.add(pos.immutable());
                    quad(buffer, pos);
                    return true;
                }, 224, false);

        assert !section.advance(Long.MIN_VALUE);
        assert drawn.size() == 1 && drawn.get(0).equals(matchingWorldBlock);
        assert section.vertexBytes() == 112;
        assert section.advance(Long.MAX_VALUE);
        assert drawn.size() == 2 && drawn.get(1).equals(second);
        assert section.vertexBytes() == 224;

        CompleteSchematicSection overBudget = new CompleteSchematicSection(sectionOrigin, schematic, pos -> true,
                (state, pos, access, buffer) -> {
                    quad(buffer, pos);
                    return true;
                }, 111, true);
        assert overBudget.advance(Long.MAX_VALUE);
        java.lang.reflect.Field layers = CompleteSchematicSection.class.getDeclaredField("layers");
        layers.setAccessible(true);
        BufferBuilder[] opaqueLayers = (BufferBuilder[]) layers.get(section);
        BufferBuilder[] translucentLayers = (BufferBuilder[]) layers.get(overBudget);
        assert opaqueLayers[BlockLayer.SOLID.ordinal()] != null;
        assert translucentLayers[BlockLayer.SOLID.ordinal()] == null;
        assert translucentLayers[BlockLayer.TRANSLUCENT.ordinal()] != null;
        assert overBudget.upload(0, 0, 0) == null;
    }

    private static void quad(BufferBuilder buffer, BlockPos pos) {
        for (int i = 0; i < 4; i++) {
            buffer.vertex(pos.getX() + (i & 1), pos.getY(), pos.getZ() + (i >> 1))
                    .color(255, 255, 255, 255).texture(0.0, 0.0).texture(0, 0).nextVertex();
        }
    }
}
