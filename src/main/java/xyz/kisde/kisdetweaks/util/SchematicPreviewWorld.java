package xyz.kisde.kisdetweaks.util;

import java.lang.reflect.Method;
import java.util.Set;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.GameType;
import net.minecraft.world.World;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;

/** An isolated window used only to read model state for unloaded preview sections. */
public final class SchematicPreviewWorld {
    private static final ThreadLocal<World> STAGING = new ThreadLocal<>();
    private final WorldClient world;
    private final Object placement;
    private final Method placeColumn;
    private final Object replaceAll;
    private final Set<ChunkPos> touched;
    private final ChunkPos center;
    private int nextColumn;

    SchematicPreviewWorld(WorldClient template, Object placement, Set<ChunkPos> touched, ChunkPos center)
            throws ReflectiveOperationException {
        Class<?> placementType = Class.forName("fi.dy.masa.litematica.schematic.placement.SchematicPlacement");
        Class<?> behavior = Class.forName("fi.dy.masa.litematica.util.ReplaceBehavior");
        Class<?> placing = Class.forName("fi.dy.masa.litematica.schematic.util.SchematicPlacingUtils");
        placeColumn = placing.getMethod("placeToWorldWithinChunk", placementType, ChunkPos.class,
                World.class, behavior, boolean.class);
        replaceAll = behavior.getField("ALL").get(null);
        world = create(template);
        this.placement = placement;
        this.touched = touched;
        this.center = center;
    }

    static WorldClient create(WorldClient template) throws ReflectiveOperationException {
        WorldSettings settings = new WorldSettings(0, GameType.CREATIVE, false, false, WorldType.FLAT);
        return (WorldClient) template.getClass().getConstructor(NetHandlerPlayClient.class, WorldSettings.class,
                int.class, EnumDifficulty.class, Profiler.class)
                .newInstance(null, settings, 1, EnumDifficulty.PEACEFUL, new Profiler());
    }

    public static boolean isStaging(World target) {
        return target != null && STAGING.get() == target;
    }

    boolean isCenteredAt(ChunkPos column) {
        return center.equals(column);
    }

    WorldClient advance() throws ReflectiveOperationException {
        while (nextColumn < 9) {
            ChunkPos column = new ChunkPos(center.x + nextColumn % 3 - 1, center.z + nextColumn / 3 - 1);
            nextColumn++;
            if (!touched.contains(column)) continue;
            world.getChunkProvider().loadChunk(column.x, column.z);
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
