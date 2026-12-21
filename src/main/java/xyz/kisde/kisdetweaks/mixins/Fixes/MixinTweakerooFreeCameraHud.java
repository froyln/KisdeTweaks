package xyz.kisde.kisdetweaks.mixins.Fixes;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.kisde.kisdetweaks.util.TweakerooFreeCameraHud;

@Mixin(GuiIngame.class)
public abstract class MixinTweakerooFreeCameraHud {
    @Shadow @Final private Minecraft mc;

    @Unique private Entity kisdetweaks$savedHotbarViewEntity;
    @Unique private Entity kisdetweaks$savedStatsViewEntity;
    @Unique private Entity kisdetweaks$savedMountViewEntity;

    @Inject(method = "renderGameOverlay(F)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiIngame;renderHotbar(Lnet/minecraft/client/gui/ScaledResolution;F)V",
                    shift = At.Shift.BEFORE))
    private void kisdetweaks$beginHotbarPlayerOverride(float partialTicks, CallbackInfo ci) {
        this.kisdetweaks$savedHotbarViewEntity = TweakerooFreeCameraHud.beginHudPlayerOverride(this.mc);
    }

    @Inject(method = "renderGameOverlay(F)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiIngame;renderHotbar(Lnet/minecraft/client/gui/ScaledResolution;F)V",
                    shift = At.Shift.AFTER))
    private void kisdetweaks$endHotbarPlayerOverride(float partialTicks, CallbackInfo ci) {
        Entity saved = this.kisdetweaks$savedHotbarViewEntity;
        this.kisdetweaks$savedHotbarViewEntity = null;
        TweakerooFreeCameraHud.endHudPlayerOverride(this.mc, saved);
    }

    @Inject(method = "renderGameOverlay(F)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiIngame;renderPlayerStats(Lnet/minecraft/client/gui/ScaledResolution;)V",
                    shift = At.Shift.BEFORE))
    private void kisdetweaks$beginPlayerStatsOverride(float partialTicks, CallbackInfo ci) {
        this.kisdetweaks$savedStatsViewEntity = TweakerooFreeCameraHud.beginHudPlayerOverride(this.mc);
    }

    @Inject(method = "renderGameOverlay(F)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiIngame;renderPlayerStats(Lnet/minecraft/client/gui/ScaledResolution;)V",
                    shift = At.Shift.AFTER))
    private void kisdetweaks$endPlayerStatsOverride(float partialTicks, CallbackInfo ci) {
        Entity saved = this.kisdetweaks$savedStatsViewEntity;
        this.kisdetweaks$savedStatsViewEntity = null;
        TweakerooFreeCameraHud.endHudPlayerOverride(this.mc, saved);
    }

    @Inject(method = "renderGameOverlay(F)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiIngame;renderMountHealth(Lnet/minecraft/client/gui/ScaledResolution;)V",
                    shift = At.Shift.BEFORE))
    private void kisdetweaks$beginMountHealthOverride(float partialTicks, CallbackInfo ci) {
        this.kisdetweaks$savedMountViewEntity = TweakerooFreeCameraHud.beginHudPlayerOverride(this.mc);
    }

    @Inject(method = "renderGameOverlay(F)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiIngame;renderMountHealth(Lnet/minecraft/client/gui/ScaledResolution;)V",
                    shift = At.Shift.AFTER))
    private void kisdetweaks$endMountHealthOverride(float partialTicks, CallbackInfo ci) {
        Entity saved = this.kisdetweaks$savedMountViewEntity;
        this.kisdetweaks$savedMountViewEntity = null;
        TweakerooFreeCameraHud.endHudPlayerOverride(this.mc, saved);
    }
}
