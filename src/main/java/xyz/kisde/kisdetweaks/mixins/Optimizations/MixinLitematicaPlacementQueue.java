package xyz.kisde.kisdetweaks.mixins.Optimizations;

import it.unimi.dsi.fastutil.longs.AbstractLongIterator;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.lang.reflect.Method;
import java.util.Iterator;
import net.minecraft.client.FrameTimeLogger;
import net.minecraft.client.Minecraft;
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
@Mixin(targets = "litematica.schematic.placement.SchematicPlacementManager", remap = false)
public abstract class MixinLitematicaPlacementQueue {
    @Unique private static final String PLACEMENT_MANAGER =
            "Llitematica/schematic/placement/SchematicPlacementManager;";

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
            target = "Lit/unimi/dsi/fastutil/longs/LongSet;iterator()Lit/unimi/dsi/fastutil/longs/LongIterator;"), slice = @Slice(
                    from = @At(value = "FIELD", target = "Llitematica/schematic/placement/SchematicPlacementManager;chunksToUnload:Lit/unimi/dsi/fastutil/longs/LongSet;", ordinal = 0),
                    to = @At(value = "FIELD", target = "Llitematica/schematic/placement/SchematicPlacementManager;chunksToRebuild:Lit/unimi/dsi/fastutil/longs/LongSet;", ordinal = 0)),
            remap = false, require = 0, allow = 1)
    private LongIterator kisdetweaks$budgetUnload(LongSet pending) {
        LongIterator original = pending.iterator();
        if (!Configs.Optimizations.ENABLED.getBooleanValue()) return original;
        boolean adaptive = Configs.Optimizations.isEnabled(Configs.Optimizations.LITEMATICA_ADAPTIVE_PLACEMENT_BUDGET);
        int millis = Configs.Optimizations.LITEMATICA_CATCH_UP_BUDGET.getIntegerValue();
        if (!adaptive && millis == 0) return original;

        long started;
        long budget;
        if (adaptive) {
            kisdetweaks$placementBudget(50000000L);
            started = kisdetweaks$adaptiveStarted;
            budget = kisdetweaks$adaptiveBudget;
        } else {
            try {
                if (kisdetweaks$tickStart == null) {
                    kisdetweaks$tickStart = Class.forName("litematica.data.DataManager")
                            .getMethod("getClientTickStartTime");
                }
                started = (Long) kisdetweaks$tickStart.invoke(null);
            } catch (ReflectiveOperationException | LinkageError e) {
                return original;
            }
            budget = millis * 1000000L;
        }

        kisdetweaks$budgetedUnload = true;
        Iterator<?> budgeted = DeferredSchematicRebuilds.consumeWithin(original, started, budget);
        return new AbstractLongIterator() {
            @Override public boolean hasNext() { return budgeted.hasNext(); }
            @Override public long nextLong() { return (Long) budgeted.next(); }
        };
    }

    @Redirect(method = "processQueuedChunks", at = @At(value = "INVOKE",
            target = "Lit/unimi/dsi/fastutil/longs/LongSet;clear()V"), slice = @Slice(
                    from = @At(value = "FIELD", target = "Llitematica/schematic/placement/SchematicPlacementManager;chunksToUnload:Lit/unimi/dsi/fastutil/longs/LongSet;", ordinal = 0),
                    to = @At(value = "FIELD", target = "Llitematica/schematic/placement/SchematicPlacementManager;chunksToRebuild:Lit/unimi/dsi/fastutil/longs/LongSet;", ordinal = 0)),
            remap = false, require = 0, allow = 1)
    private void kisdetweaks$retainDeferredUnloads(LongSet pending) {
        if (kisdetweaks$budgetedUnload) {
            kisdetweaks$rebuildAfterUnload = true;
        } else {
            pending.clear();
        }
    }

    @ModifyConstant(method = "processQueuedChunks", constant = @Constant(longValue = 50000000L),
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
            Minecraft mc = Minecraft.getInstance();
            FrameTimeLogger timer = mc.getFrameTimeLogger();
            long recentFrame = kisdetweaks$recentFrameCost(timer);
            long target = 1000000000L / Math.max(1, Math.min(60, mc.getMaxFramerate()));
            long ceiling = (millis == 0 ? 8 : millis) * 1000000L;
            kisdetweaks$adaptiveBudget = Math.min(ceiling, Math.max(2000000L, target - recentFrame));
            kisdetweaks$adaptiveStarted = now;
        }

        // The original comparison uses the start of the whole tick. Adaptive mode budgets this queue's own work.
        return now - kisdetweaks$adaptiveStarted < kisdetweaks$adaptiveBudget ? Long.MAX_VALUE : 0;
    }

    @Unique
    private static long kisdetweaks$recentFrameCost(FrameTimeLogger timer) {
        long[] frames = timer.getFrameTimes();
        int next = timer.getEndTime();
        long cost = 0;
        for (int offset = 1; offset <= 4; offset++) {
            cost = Math.max(cost, frames[Math.floorMod(next - offset, frames.length)]);
        }
        return cost;
    }

}
