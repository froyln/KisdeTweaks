package xyz.kisde.kisdetweaks.util;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.mixins.Accessors.MinecraftAccessor;

public final class TweakerooFreeCameraHud {
    public static final String TWEAKEROO_CAMERA_ENTITY_CLASS = "fi.dy.masa.tweakeroo.util.CameraEntity";

    private TweakerooFreeCameraHud() { }

    public static boolean isTweakerooCameraEntity(Entity entity) {
        if (entity == null) {
            return false;
        }
        Class<?> type = entity.getClass();
        while (type != null && type != Object.class) {
            if (TWEAKEROO_CAMERA_ENTITY_CLASS.equals(type.getName())) {
                return true;
            }
            type = type.getSuperclass();
        }
        return false;
    }

    public static boolean shouldUseRealPlayer(boolean fixEnabled, Entity renderViewEntity, Entity player) {
        return fixEnabled
                && player != null
                && renderViewEntity != null
                && renderViewEntity != player
                && isTweakerooCameraEntity(renderViewEntity);
    }

    public static Entity beginHudPlayerOverride(boolean fixEnabled, MinecraftAccessor accessor, Entity player) {
        if (!fixEnabled || accessor == null || player == null) {
            return null;
        }
        Entity current = accessor.kisdetweaks$getRenderViewEntity();
        if (!shouldUseRealPlayer(true, current, player)) {
            return null;
        }
        accessor.kisdetweaks$setRenderViewEntity(player);
        return current;
    }

    public static void endHudPlayerOverride(MinecraftAccessor accessor, Entity player, Entity savedRenderViewEntity) {
        if (accessor == null || player == null || savedRenderViewEntity == null) {
            return;
        }
        if (accessor.kisdetweaks$getRenderViewEntity() == player) {
            accessor.kisdetweaks$setRenderViewEntity(savedRenderViewEntity);
        }
    }

    public static Entity beginHudPlayerOverride(Minecraft mc) {
        if (mc == null) {
            return null;
        }
        return beginHudPlayerOverride(
                Configs.Fixes.TWEAKEROO_FREE_CAMERA_HUD_FIX.getBooleanValue(),
                (MinecraftAccessor) mc,
                mc.player);
    }

    public static void endHudPlayerOverride(Minecraft mc, Entity savedRenderViewEntity) {
        if (mc == null || savedRenderViewEntity == null) {
            return;
        }
        endHudPlayerOverride((MinecraftAccessor) mc, mc.player, savedRenderViewEntity);
    }
}
