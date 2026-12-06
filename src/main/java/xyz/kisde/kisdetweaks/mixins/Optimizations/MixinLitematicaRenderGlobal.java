package xyz.kisde.kisdetweaks.mixins.Optimizations;

import fi.dy.masa.malilib.config.option.HotkeyedBooleanConfig;
import fi.dy.masa.malilib.overlay.message.MessageDispatcher;
import java.lang.reflect.Field;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Blocks;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.IBlockAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import xyz.kisde.kisdetweaks.LiteModKisdeTweaks;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.util.SchematicMotionPreview;
import xyz.kisde.kisdetweaks.util.SchematicBatchCache;
import xyz.kisde.kisdetweaks.util.SchematicBuildStats;
import xyz.kisde.kisdetweaks.util.SchematicBuildRecovery;
import xyz.kisde.kisdetweaks.util.SchematicCompletePreviewCache;
import xyz.kisde.kisdetweaks.util.CompleteSchematicSection;
import xyz.kisde.kisdetweaks.util.SchematicShaderGate;
import xyz.kisde.kisdetweaks.util.SchematicWorkerLifecycle;
import xyz.kisde.kisdetweaks.util.SchematicPreviewRange;
import xyz.kisde.kisdetweaks.util.DeferredSchematicRebuilds;

@Pseudo
@Mixin(targets = "fi.dy.masa.litematica.render.schematic.RenderGlobalSchematic", remap = false)
public abstract class MixinLitematicaRenderGlobal implements CompleteSchematicSection.ModelRenderer {
    @Shadow(remap = false) private List<RenderChunk> renderInfos;
    @Shadow(remap = false) private boolean vboEnabled;
    @Shadow(remap = false) private WorldClient world;
    @Shadow(remap = false) public abstract boolean renderBlock(IBlockState state, BlockPos pos,
                                                               IBlockAccess schematic, BufferBuilder buffer);

    @Override
    public boolean render(IBlockState state, BlockPos pos, IBlockAccess schematic, BufferBuilder buffer) {
        return renderBlock(state, pos, schematic, buffer);
    }

    @Shadow(remap = false) private Set<RenderChunk> chunksToUpdate;
    @Unique private SchematicPreviewRange kisdetweaks$previewRange;
    @Unique private SchematicShaderGate kisdetweaks$shaders;
    @Unique private boolean kisdetweaks$canUseStockVbo;
    @Unique private boolean kisdetweaks$reportedShaderPause;
    @Unique private boolean kisdetweaks$hasBackgroundWorkers;
    @Unique private SchematicWorkerLifecycle.Dispatcher kisdetweaks$dispatcher;
    @Unique private HotkeyedBooleanConfig kisdetweaks$renderColliding;
    @Unique private boolean kisdetweaks$checkedCollisionSetting;

    @Inject(method = {"setupTerrain", "func_174970_a", "a(Lvg;DLbxy;IZ)V"},
            at = @At("HEAD"), remap = false, require = 0)
    private void kisdetweaks$beginMovingMeshFrame(Entity cameraEntity, double partialTicks, ICamera frustum,
                                                   int frameCount, boolean spectator, CallbackInfo ci) {
        if (world != null && kisdetweaks$dispatcher != null && kisdetweaks$dispatcher.kisdetweaks$tryRetire()) {
            WorldClient schematicWorld = world;
            RenderGlobal renderer = (RenderGlobal) (Object) this;
            renderer.setWorldAndLoadRenderers(null);
            renderer.setWorldAndLoadRenderers(schematicWorld);
        }
        boolean batches = Configs.Optimizations.isEnabled(Configs.Optimizations.LITEMATICA_BATCH_DRAWING);
        boolean preview = SchematicMotionPreview.enabled();
        kisdetweaks$canUseStockVbo = (batches || preview) && kisdetweaks$stockVbo();
        if (preview && kisdetweaks$canUseStockVbo) {
            kisdetweaks$previewRange = SchematicCompletePreviewCache.currentRange();
            SchematicMotionPreview.beginFrame(kisdetweaks$previewRange);
            SchematicMotionPreview.setFrustum(frustum);
        } else {
            SchematicMotionPreview.resetRenderer();
        }
        SchematicBatchCache.beginFrame(batches && kisdetweaks$canUseStockVbo);
    }

    @Redirect(method = {"setupTerrain", "func_174970_a", "a(Lvg;DLbxy;IZ)V"},
            at = @At(value = "INVOKE",
                    target = "Lfi/dy/masa/litematica/render/schematic/ChunkRenderDispatcherLitematica;updateChunkNow(Lfi/dy/masa/litematica/render/schematic/RenderChunkSchematicVbo;)Z"),
            remap = false, require = 0, allow = 1)
    private boolean kisdetweaks$deferImmediateMovingRebuild(@Coerce Object dispatcher, @Coerce RenderChunk chunk) {
        if (SchematicMotionPreview.queuesImmediate(chunk)) {
            // Terrain setup clears the dirty flag after this call, so retain the chunk in the renderer's queue.
            chunksToUpdate.add(chunk);
            SchematicMotionPreview.expect(chunk);
            return false;
        }
        return DeferredSchematicRebuilds.buildImmediately(dispatcher, chunk);
    }

    @Redirect(method = {"updateChunks", "func_174967_a", "a(J)V"},
            at = @At(value = "INVOKE",
                    target = "Lfi/dy/masa/litematica/render/schematic/ChunkRenderDispatcherLitematica;updateChunkNow(Lfi/dy/masa/litematica/render/schematic/RenderChunkSchematicVbo;)Z"),
            remap = false, require = 0, allow = 1)
    private boolean kisdetweaks$queueSettledMovingRebuild(@Coerce Object dispatcher, @Coerce RenderChunk chunk) {
        if (kisdetweaks$hasBackgroundWorkers && Configs.Optimizations.buildThreads() >= 0
                && SchematicMotionPreview.queuesImmediate(chunk) && !SchematicBuildRecovery.requiresClientRetry(chunk)) {
            return DeferredSchematicRebuilds.queueBuild(dispatcher, chunk);
        }
        return DeferredSchematicRebuilds.buildImmediately(dispatcher, chunk);
    }

    @Redirect(method = {"updateChunks", "func_174967_a", "a(J)V"},
            at = @At(value = "INVOKE", target = "Ljava/util/Set;iterator()Ljava/util/Iterator;"),
            remap = false, require = 0, allow = 1)
    private Iterator<RenderChunk> kisdetweaks$skipMovingRebuilds(Set<RenderChunk> pending) {
        return SchematicMotionPreview.move() == null ? pending.iterator()
                : DeferredSchematicRebuilds.ready(pending, chunk -> {
                    if (SchematicMotionPreview.queuesImmediate(chunk)) SchematicMotionPreview.expect(chunk);
                    return SchematicMotionPreview.defers(chunk);
                });
    }

    @Inject(method = {"updateChunks", "func_174967_a", "a(J)V"}, at = @At("RETURN"), remap = false, require = 0)
    private void kisdetweaks$finishMovingMeshFrame(CallbackInfo ci) {
        if (Configs.Optimizations.isEnabled(Configs.Optimizations.LITEMATICA_RENDER_STATS)) {
            SchematicBuildStats.sample(System.nanoTime());
        }
        SchematicMotionPreview.finishFrame(() -> chunksToUpdate.stream().anyMatch(SchematicMotionPreview::queuesImmediate));
    }

    @Inject(method = {"setupTerrain", "func_174970_a", "a(Lvg;DLbxy;IZ)V"},
            at = @At("RETURN"), remap = false, require = 0)
    private void kisdetweaks$publishMovingMeshSource(CallbackInfo ci) {
        if (SchematicMotionPreview.enabled() && kisdetweaks$canUseStockVbo) {
            SchematicMotionPreview.publish(world, renderInfos);
            SchematicCompletePreviewCache.advance(world, renderInfos, this, kisdetweaks$previewRange);
        }
    }

    @Inject(method = {"setWorldAndLoadRenderers", "func_72732_a", "a(Lbsb;)V",
            "loadRenderers", "func_72712_a", "a()V"}, at = @At("HEAD"), remap = false, require = 0)
    private void kisdetweaks$clearMovingMeshSource(CallbackInfo ci) {
        kisdetweaks$canUseStockVbo = false;
        kisdetweaks$dispatcher = null;
        kisdetweaks$hasBackgroundWorkers = false;
        SchematicMotionPreview.resetRenderer();
        SchematicBatchCache.clear();
        SchematicBuildStats.reset(System.nanoTime());
    }

    @Inject(method = {"loadRenderers", "func_72712_a", "a()V"}, at = @At("RETURN"), remap = false, require = 0)
    private void kisdetweaks$readWorkerAvailability(CallbackInfo ci) {
        kisdetweaks$hasBackgroundWorkers = false;
        if (world == null) return;
        try {
            Field dispatcherField = getClass().getDeclaredField("renderDispatcher");
            dispatcherField.setAccessible(true);
            Object dispatcher = dispatcherField.get(this);
            if (dispatcher instanceof SchematicWorkerLifecycle.Dispatcher) {
                kisdetweaks$dispatcher = (SchematicWorkerLifecycle.Dispatcher) dispatcher;
                kisdetweaks$hasBackgroundWorkers = kisdetweaks$dispatcher.kisdetweaks$hasWorkers();
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            // Unknown dispatcher implementations retain Litematica's immediate rebuild policy.
        }
    }

    @Redirect(method = {"renderEntities", "func_180446_a", "a(Lvg;Lbxy;F)V"},
            at = @At(value = "INVOKE", target = "Lbwx;a(Lavj;FI)V"),
            remap = false, require = 0, allow = 2)
    private void kisdetweaks$skipStaleBlockEntity(TileEntityRendererDispatcher dispatcher, TileEntity tile,
                                                  float partialTicks, int destroyStage) {
        if (SchematicMotionPreview.move() == null || !SchematicMotionPreview.replaces(new ChunkPos(tile.getPos()))) {
            dispatcher.render(tile, partialTicks, destroyStage);
        }
    }

    @Inject(method = {"renderEntities", "func_180446_a", "a(Lvg;Lbxy;F)V"},
            at = @At(value = "INVOKE", shift = At.Shift.AFTER,
                    target = "Lfi/dy/masa/malilib/render/RenderUtils;enableItemLighting()V"),
            remap = false, require = 0)
    private void kisdetweaks$drawDestinationBlockEntities(Entity camera, ICamera frustum, float partialTicks,
                                                          CallbackInfo ci) {
        if (SchematicMotionPreview.move() == null || world == null) return;
        WorldClient clientWorld = Minecraft.getMinecraft().world;
        if (clientWorld == null) return;

        boolean showMatching = SchematicMotionPreview.showsMatchingBlockEntities();
        boolean renderColliding = !showMatching && kisdetweaks$renderCollidingBlockEntities();
        try {
            kisdetweaks$drawPendingBlockEntities(frustum, partialTicks, clientWorld, showMatching, renderColliding);
        } catch (RuntimeException | LinkageError e) {
            SchematicMotionPreview.discardBlockEntities();
            LiteModKisdeTweaks.LOGGER.warn("Unable to render moving schematic block-entity snapshots", e);
        }
        for (RenderChunk section : renderInfos) {
            BlockPos origin = section.getPosition();
            if (!SchematicMotionPreview.hasDestinationBlockEntities(new ChunkPos(origin))
                    || !world.isBlockLoaded(origin, false)) continue;
            for (TileEntity tile : world.getChunk(origin).getTileEntityMap().values()) {
                BlockPos pos = tile.getPos();
                if (pos.getY() >> 4 != origin.getY() >> 4 || !SchematicMotionPreview.includesBlockEntity(pos)
                        || tile.isInvalid()) continue;
                IBlockState real = clientWorld.getBlockState(pos);
                if (showMatching || real.getBlock() == Blocks.AIR
                        || renderColliding && real.getActualState(clientWorld, pos)
                        != world.getBlockState(pos).getActualState(world, pos)) {
                    TileEntityRendererDispatcher.instance.render(tile, partialTicks, -1);
                }
            }
        }
    }

    @Unique
    private void kisdetweaks$drawPendingBlockEntities(ICamera frustum, float partialTicks, WorldClient clientWorld,
                                                     boolean showMatching, boolean renderColliding) {
        TileEntityRendererDispatcher dispatcher = TileEntityRendererDispatcher.instance;
        for (TileEntity tile : SchematicMotionPreview.blockEntities()) {
            BlockPos pos = SchematicMotionPreview.pendingBlockEntityPosition(tile.getPos(),
                    destination -> world.isBlockLoaded(destination, false));
            if (pos == null || !frustum.isBoundingBoxInFrustum(new AxisAlignedBB(pos).grow(1.0))
                    || pos.distanceSqToCenter(dispatcher.entityX, dispatcher.entityY, dispatcher.entityZ)
                    >= tile.getMaxRenderDistanceSquared()) continue;
            IBlockState real = clientWorld.getBlockState(pos);
            if (showMatching || real.getBlock() == Blocks.AIR
                    || renderColliding && real.getActualState(clientWorld, pos)
                    != tile.getWorld().getBlockState(tile.getPos()).getActualState(tile.getWorld(), tile.getPos())) {
                int light = world.getCombinedLight(pos, 0);
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 65535, light >>> 16);
                GlStateManager.color(1F, 1F, 1F, 1F);
                dispatcher.render(tile, pos.getX() - TileEntityRendererDispatcher.staticPlayerX,
                        pos.getY() - TileEntityRendererDispatcher.staticPlayerY,
                        pos.getZ() - TileEntityRendererDispatcher.staticPlayerZ, partialTicks);
            }
        }
    }

    @Unique
    private boolean kisdetweaks$renderCollidingBlockEntities() {
        if (!kisdetweaks$checkedCollisionSetting) {
            kisdetweaks$checkedCollisionSetting = true;
            try {
                Class<?> visuals = Class.forName("fi.dy.masa.litematica.config.Configs$Visuals");
                kisdetweaks$renderColliding = (HotkeyedBooleanConfig) visuals
                        .getField("RENDER_COLLIDING_SCHEMATIC_BLOCKS").get(null);
            } catch (ReflectiveOperationException | LinkageError | ClassCastException ignored) {
                // An unknown Visuals config cannot authorize drawing over real blocks.
            }
        }
        return kisdetweaks$renderColliding != null && kisdetweaks$renderColliding.getBooleanValue();
    }

    @Inject(method = "markBlocksForUpdate(IIIIIIZ)V", at = @At("HEAD"), remap = false, require = 0)
    private void kisdetweaks$invalidatePreparedSections(int minX, int minY, int minZ,
                                                        int maxX, int maxY, int maxZ, boolean immediate,
                                                        CallbackInfo ci) {
        SchematicCompletePreviewCache.invalidate(minX, minY, minZ, maxX, maxY, maxZ);
    }

    @Unique
    private boolean kisdetweaks$stockVbo() {
        if (!vboEnabled) return false;
        if (kisdetweaks$shaders == null) {
            kisdetweaks$shaders = new SchematicShaderGate(getClass().getClassLoader());
        }
        SchematicShaderGate.State shaders = kisdetweaks$shaders.state();
        boolean supported = shaders == SchematicShaderGate.State.OFF && DefaultVertexFormats.BLOCK.getSize() == 28;
        if (shaders != SchematicShaderGate.State.OFF && !kisdetweaks$reportedShaderPause) {
            kisdetweaks$reportedShaderPause = true;
            MessageDispatcher.generic(shaders == SchematicShaderGate.State.ACTIVE
                    ? "kisdetweaks.message.litematica_shader_pause" : "kisdetweaks.message.litematica_shader_unknown");
        } else if (supported && kisdetweaks$reportedShaderPause) {
            kisdetweaks$reportedShaderPause = false;
            MessageDispatcher.generic("kisdetweaks.message.litematica_shader_resume");
        }
        return supported;
    }

    @ModifyConstant(method = {"setupTerrain", "func_174970_a", "a(Lvg;DLbxy;IZ)V"},
            constant = @Constant(doubleValue = 1024.0), remap = false, require = 0, allow = 1)
    private double kisdetweaks$queueNearbyRebuilds(double immediateDistanceSquared) {
        // A zero threshold sends ordinary rebuilds through the existing queue. Explicit immediate updates still bypass it.
        return kisdetweaks$hasBackgroundWorkers
                && Configs.Optimizations.isEnabled(Configs.Optimizations.LITEMATICA_QUEUED_NEAR_REBUILDS)
                && Configs.Optimizations.buildThreads() >= 0 ? 0.0 : immediateDistanceSquared;
    }
}
