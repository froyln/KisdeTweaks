package xyz.kisde.kisdetweaks.util;

import net.minecraft.world.storage.WorldInfo;
import xyz.kisde.kisdetweaks.mixins.Accessors.WorldInfoAccessor;

public final class ClientTimeHelper {
    private ClientTimeHelper() {}

    public static long getStoredWorldTime(WorldInfo worldInfo) {
        return ((WorldInfoAccessor) worldInfo).kisdetweaks$getStoredTime();
    }
}
