package xyz.kisde.kisdetweaks.mixins.Optimizations;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.util.SchematicPreviewWorld;

@Pseudo
@Mixin(targets = "fi.dy.masa.litematica.schematic.util.SchematicPlacingUtils", remap = false)
public abstract class MixinLitematicaPreviewPlacement {
    @Inject(method = "placeEntitiesToWorldWithinChunk", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void kisdetweaks$skipScratchEntities(World target, ChunkPos column, @Coerce Object region,
                                                        BlockPos origin, @Coerce Object placement,
                                                        @Coerce Object subRegion, CallbackInfo ci) {
        if (SchematicPreviewWorld.isStaging(target)) ci.cancel();
    }
}
