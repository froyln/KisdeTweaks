package xyz.kisde.kisdetweaks.util;

import net.minecraft.entity.Entity;

public interface SchematicOutlineList {
    void kisdetweaks$hideMovingOverlays();

    void kisdetweaks$filterOutlines(Entity camera, float partialTicks, double range);
}
