package xyz.kisde.kisdetweaks.mixins.Optimizations;

import java.nio.ByteBuffer;
import net.minecraft.client.renderer.vertex.VertexBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.util.SchematicVertexRevision;

@Mixin(VertexBuffer.class)
public abstract class MixinVertexBufferRevision implements SchematicVertexRevision {
    @Unique private int kisdetweaks$revision;

    @Inject(method = "bufferData", at = @At("RETURN"))
    private void kisdetweaks$recordBufferUpload(ByteBuffer data, CallbackInfo ci) {
        kisdetweaks$revision++;
    }

    @Override
    public int kisdetweaks$vertexRevision() {
        return kisdetweaks$revision;
    }
}
