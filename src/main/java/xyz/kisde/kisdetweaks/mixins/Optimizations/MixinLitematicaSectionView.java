package xyz.kisde.kisdetweaks.mixins.Optimizations;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import xyz.kisde.kisdetweaks.util.SchematicSectionView;

@Pseudo
@Mixin(targets = "fi.dy.masa.litematica.render.schematic.ChunkCacheSchematic", remap = false)
public abstract class MixinLitematicaSectionView implements SchematicSectionView {}
