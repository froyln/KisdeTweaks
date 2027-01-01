package xyz.kisde.kisdetweaks.util;

import java.lang.reflect.Method;
import java.util.Set;
import net.minecraft.client.network.handler.ClientPlayNetworkHandler;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.profiler.Profiler;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameMode;
import net.minecraft.world.World;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.gen.WorldGeneratorType;

/** An isolated window used only to read model state for unloaded preview sections. */
public final class SchematicPreviewWorld {
    private static final ThreadLocal<World> STAGING = new ThreadLocal<>();
    private final ClientWorld world;
    private final Object placement;
    private final Method placeColumn;
    private final Object replaceAll;
    private final Set<ChunkPos> touched;
    private final ChunkPos center;
    private int nextColumn;

    SchematicPreviewWorld(ClientWorld template, Object placement, Set<ChunkPos> touched, ChunkPos center)
            throws ReflectiveOperationException {
        Class<?> placementType = Class.forName("litematica.schematic.placement.SchematicPlacement");
        Class<?> behavior = Class.forName("litematica.util.value.ReplaceBehavior");
        Class<?> placing = Class.forName("litematica.schematic.util.SchematicPlacingUtils");
        placeColumn = placing.getMethod("placeToWorldWithinChunk", placementType, ChunkPos.class,
                World.class, behavior, boolean.class);
        replaceAll = behavior.getField("ALL").get(null);
        world = create(template);
        this.placement = placement;
        this.touched = touched;
        this.center = center;
    }

    static ClientWorld create(ClientWorld template) throws ReflectiveOperationException {
        WorldSettings settings = new WorldSettings(0, GameMode.CREATIVE, false, false, WorldGeneratorType.FLAT);
        return (ClientWorld) template.getClass().getConstructor(ClientPlayNetworkHandler.class, WorldSettings.class,
                int.class, Difficulty.class, Profiler.class)
                .newInstance(null, settings, 1, Difficulty.PEACEFUL, new Profiler());
    }

    public static boolean isStaging(World target) {
        return target != null && STAGING.get() == target;
    }

    boolean isCenteredAt(ChunkPos column) {
        return center.equals(column);
    }

    ClientWorld advance() throws ReflectiveOperationException {
        while (nextColumn < 9) {
            ChunkPos column = new ChunkPos(center.x + nextColumn % 3 - 1, center.z + nextColumn / 3 - 1);
            nextColumn++;
            if (!touched.contains(column)) continue;
            world.getChunkSource().loadChunk(column.x, column.z);
            STAGING.set(world);
            try {
                if (!Boolean.TRUE.equals(placeColumn.invoke(null, placement, column, world, replaceAll, false))) {
                    throw new IllegalStateException("Unable to populate a schematic preview column");
                }
            } finally {
                STAGING.remove();
            }
            return nextColumn == 9 ? world : null;
        }
        return world;
    }
}
