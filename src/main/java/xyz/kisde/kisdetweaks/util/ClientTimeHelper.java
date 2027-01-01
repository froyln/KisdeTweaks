package xyz.kisde.kisdetweaks.util;

import net.minecraft.world.WorldData;
import xyz.kisde.kisdetweaks.mixins.Accessors.WorldInfoAccessor;

public final class ClientTimeHelper {
    private ClientTimeHelper() {}

    public static long getStoredWorldTime(WorldData worldInfo) {
        return ((WorldInfoAccessor) worldInfo).kisdetweaks$getStoredTime();
    }
}
