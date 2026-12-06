package xyz.kisde.kisdetweaks.mixins.Optimizations;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import xyz.kisde.kisdetweaks.util.SchematicPlacementMotionSource;

@Pseudo
@Mixin(targets = "fi.dy.masa.litematica.schematic.placement.SchematicPlacement", remap = false)
public abstract class MixinLitematicaPlacementOrigin implements SchematicPlacementMotionSource.Origin {}
