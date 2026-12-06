package xyz.kisde.kisdetweaks.util;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexBuffer;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;

/** Builds model-only preview geometry directly from one schematic section. */
public final class CompleteSchematicSection {
    private static final int EDGE = 16;
    private static final int VOLUME = EDGE * EDGE * EDGE;
    private static final BlockRenderLayer[] LAYERS = BlockRenderLayer.values();

    private final BlockPos origin;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
    private final BufferBuilder[] layers = new BufferBuilder[LAYERS.length];
    private final IBlockAccess schematic;
    private final Predicate<BlockPos> include;
    private final ModelRenderer renderer;
    private final long byteBudget;
    private final boolean translucent;
    private int nextBlock;
    private long bytesUsed;
    private boolean rejected;
    private boolean transferred;

    public CompleteSchematicSection(BlockPos origin, IBlockAccess schematic, Predicate<BlockPos> include,
                                    ModelRenderer renderer, long byteBudget, boolean translucent) {
        this.origin = origin.toImmutable();
        this.schematic = schematic;
        this.include = include;
        this.renderer = renderer;
        this.byteBudget = byteBudget;
        this.translucent = translucent;
    }

    /** Advances the build for at least one block and yields when its frame deadline is reached. */
    public boolean advance(long deadline) {
        if (finished()) return true;
        do {
            cursor.setPos(origin.getX() + (nextBlock & 15), origin.getY() + (nextBlock >> 8),
                    origin.getZ() + ((nextBlock >> 4) & 15));
            nextBlock++;
            if (!include.test(cursor)) continue;
            IBlockState state = schematic.getBlockState(cursor);
            if (state.getMaterial() == Material.AIR) continue;
            state = state.getActualState(schematic, cursor);
            BlockRenderLayer layer = translucent ? BlockRenderLayer.TRANSLUCENT : state.getBlock().getRenderLayer();
            BufferBuilder buffer = layers[layer.ordinal()];
            if (buffer == null) {
                buffer = new BufferBuilder(4096);
                buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.BLOCK);
                buffer.setTranslation(-origin.getX(), -origin.getY(), -origin.getZ());
                layers[layer.ordinal()] = buffer;
            }
            int before = buffer.getVertexCount();
            renderer.render(state, cursor, schematic, buffer);
            bytesUsed += SchematicVertexSnapshot.byteSize(buffer.getVertexCount() - before,
                    DefaultVertexFormats.BLOCK.getSize());
            if (bytesUsed > byteBudget) rejected = true;
        } while (!finished() && System.nanoTime() < deadline);
        return finished();
    }

    private boolean finished() {
        return rejected || nextBlock == VOLUME;
    }

    public long vertexBytes() {
        return bytesUsed;
    }

    /** Transfers newly allocated VBOs to the caller. Returns null if the complete section cannot fit. */
    public List<SchematicMovingMesh.Part> upload(double cameraX, double cameraY, double cameraZ) {
        if (!finished() || rejected || transferred) return null;
        transferred = true;
        List<SchematicMovingMesh.Part> parts = new ArrayList<>();
        int previousBinding = GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);
        boolean complete = false;
        try {
            for (BlockRenderLayer layer : LAYERS) {
                BufferBuilder buffer = layers[layer.ordinal()];
                layers[layer.ordinal()] = null;
                if (buffer == null || buffer.getVertexCount() == 0) continue;
                if (layer == BlockRenderLayer.TRANSLUCENT) {
                    buffer.sortVertexData((float) cameraX, (float) cameraY, (float) cameraZ);
                }
                buffer.finishDrawing();
                VertexBuffer vbo = new VertexBuffer(DefaultVertexFormats.BLOCK);
                parts.add(new SchematicMovingMesh.Part(origin, layer, vbo));
                vbo.bufferData(buffer.getByteBuffer());
                vbo.bindBuffer();
                if (GL15.glGetBufferParameteri(GL15.GL_ARRAY_BUFFER, GL15.GL_BUFFER_SIZE)
                        < buffer.getByteBuffer().limit()) return null;
            }
            complete = true;
            return parts;
        } finally {
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, previousBinding);
            if (!complete) parts.forEach(part -> part.buffer.deleteGlBuffers());
        }
    }

    @FunctionalInterface
    public interface ModelRenderer {
        boolean render(IBlockState state, BlockPos position, IBlockAccess world, BufferBuilder buffer);
    }
}
