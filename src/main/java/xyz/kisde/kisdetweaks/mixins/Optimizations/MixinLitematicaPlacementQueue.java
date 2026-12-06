package xyz.kisde.kisdetweaks.mixins.Optimizations;

import java.lang.reflect.Method;
import java.util.Iterator;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.util.FrameTimer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.util.DeferredSchematicRebuilds;

@Pseudo
@Mixin(targets = "fi.dy.masa.litematica.schematic.placement.SchematicPlacementManager", remap = false)
public abstract class MixinLitematicaPlacementQueue {
    @Unique private static final String PLACEMENT_MANAGER =
            "Lfi/dy/masa/litematica/schematic/placement/SchematicPlacementManager;";

    @Unique private long kisdetweaks$adaptiveStarted;
    @Unique private long kisdetweaks$adaptiveBudget;
    @Unique private boolean kisdetweaks$budgetedUnload;
    @Unique private boolean kisdetweaks$rebuildAfterUnload;
    @Unique private Method kisdetweaks$tickStart;

    @Inject(method = "processQueuedChunks", at = @At("HEAD"), remap = false, require = 0)
    private void kisdetweaks$resetAdaptiveClock(CallbackInfoReturnable<Boolean> cir) {
        kisdetweaks$adaptiveBudget = 0;
        kisdetweaks$budgetedUnload = false;
        kisdetweaks$rebuildAfterUnload = false;
    }

    @Redirect(method = "processQueuedChunks", at = @At(value = "INVOKE",
            target = "Ljava/util/Set;iterator()Ljava/util/Iterator;"), slice = @Slice(
                    from = @At(value = "FIELD", target = PLACEMENT_MANAGER + "chunksToUnload:Ljava/util/Set;", ordinal = 0),
                    to = @At(value = "FIELD", target = PLACEMENT_MANAGER + "chunksToRebuild:Ljava/util/Set;", ordinal = 0)),
            remap = false, require = 0, allow = 1)
    private Iterator<?> kisdetweaks$budgetUnload(Set<?> pending) {
        Iterator<?> original = pending.iterator();
        if (!Configs.Optimizations.ENABLED.getBooleanValue()) return original;
        boolean adaptive = Configs.Optimizations.isEnabled(Configs.Optimizations.LITEMATICA_ADAPTIVE_PLACEMENT_BUDGET);
        int millis = Configs.Optimizations.LITEMATICA_CATCH_UP_BUDGET.getIntegerValue();
        if (!adaptive && millis == 0) return original;

        long started;
        long budget;
        if (adaptive) {
            kisdetweaks$placementBudget(45000000L);
            started = kisdetweaks$adaptiveStarted;
            budget = kisdetweaks$adaptiveBudget;
        } else {
            try {
                if (kisdetweaks$tickStart == null) {
                    kisdetweaks$tickStart = Class.forName("fi.dy.masa.litematica.data.DataManager")
                            .getMethod("getClientTickStartTime");
                }
                started = (Long) kisdetweaks$tickStart.invoke(null);
            } catch (ReflectiveOperationException | LinkageError e) {
                return original;
            }
            budget = millis * 1000000L;
        }

        kisdetweaks$budgetedUnload = true;
        return DeferredSchematicRebuilds.consumeWithin(original, started, budget);
    }

    @Redirect(method = "processQueuedChunks", at = @At(value = "INVOKE",
            target = "Ljava/util/Set;clear()V"), slice = @Slice(
                    from = @At(value = "FIELD", target = PLACEMENT_MANAGER + "chunksToUnload:Ljava/util/Set;", ordinal = 0),
                    to = @At(value = "FIELD", target = PLACEMENT_MANAGER + "chunksToRebuild:Ljava/util/Set;", ordinal = 0)),
            remap = false, require = 0, allow = 1)
    private void kisdetweaks$retainDeferredUnloads(Set<?> pending) {
        if (kisdetweaks$budgetedUnload) {
            kisdetweaks$rebuildAfterUnload = true;
        } else {
            pending.clear();
        }
    }

    @ModifyConstant(method = "processQueuedChunks", constant = @Constant(longValue = 45000000L),
            remap = false, require = 0, allow = 1)
    private long kisdetweaks$placementBudget(long originalNanos) {
        if (!Configs.Optimizations.ENABLED.getBooleanValue()) return originalNanos;
        if (kisdetweaks$rebuildAfterUnload) {
            // A stream of costly unloads must not block the destination rebuild queue.
            kisdetweaks$rebuildAfterUnload = false;
            return Long.MAX_VALUE;
        }
        int millis = Configs.Optimizations.LITEMATICA_CATCH_UP_BUDGET.getIntegerValue();
        if (!Configs.Optimizations.isEnabled(Configs.Optimizations.LITEMATICA_ADAPTIVE_PLACEMENT_BUDGET)) {
            return millis == 0 ? originalNanos : millis * 1000000L;
        }

        long now = System.nanoTime();
        if (kisdetweaks$adaptiveBudget == 0) {
            Minecraft mc = Minecraft.getMinecraft();
            FrameTimer timer = mc.getFrameTimer();
            long recentFrame = kisdetweaks$recentFrameCost(timer);
            long target = 1000000000L / Math.max(1, Math.min(60, mc.getLimitFramerate()));
            long ceiling = (millis == 0 ? 8 : millis) * 1000000L;
            kisdetweaks$adaptiveBudget = Math.min(ceiling, Math.max(2000000L, target - recentFrame));
            kisdetweaks$adaptiveStarted = now;
        }

        // The original comparison uses the start of the whole tick. Adaptive mode budgets this queue's own work.
        return now - kisdetweaks$adaptiveStarted < kisdetweaks$adaptiveBudget ? Long.MAX_VALUE : 0;
    }

    @Unique
    private static long kisdetweaks$recentFrameCost(FrameTimer timer) {
        long[] frames = timer.getFrames();
        int next = timer.getIndex();
        long cost = 0;
        for (int offset = 1; offset <= 4; offset++) {
            cost = Math.max(cost, frames[Math.floorMod(next - offset, frames.length)]);
        }
        return cost;
    }

}
