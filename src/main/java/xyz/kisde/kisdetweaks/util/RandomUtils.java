package xyz.kisde.kisdetweaks.util;

import com.google.gson.JsonElement;
import net.minecraft.block.AirBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.living.player.LocalClientPlayerEntity;
import net.minecraft.client.options.GameOptions;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.HitResult;
import net.minecraft.world.InteractionHand;
import org.lwjgl.opengl.Display;
import paulscode.sound.SoundSystemConfig;
import xyz.kisde.kisdetweaks.config.TweaksToggle;
import xyz.kisde.kisdetweaks.input.MouseInputHandlerImpl;
import xyz.kisde.kisdetweaks.mixins.Accessors.EntityAccessor;
import xyz.kisde.kisdetweaks.mixins.Accessors.MinecraftAccessor;
import xyz.kisde.kisdetweaks.mixins.Accessors.SoundHandlerAccessor;

import java.nio.file.Path;
import malilib.util.data.json.JsonUtils;

public class RandomUtils {
    //for some simple methods that does not deserve its own class
    public static final Minecraft mc = Minecraft.getInstance();

    public static void changeTitle(String title) {
        Display.setTitle(title);
    }

    public static void swapMainHand() {
        mc.options.set(GameOptions.Option.MAIN_HAND, 1);
    }

    public static void swapBlock() {
        LocalClientPlayerEntity playerSP = mc.player;

        HitResult target = mc.crosshairTarget;
        if (playerSP != null && playerSP.isCreative() && mc.world != null
                && mc.interactionManager != null && target != null && target.type == HitResult.Type.BLOCK) {
            BlockPos pos = target.getPos();

            if (!(mc.world.getBlockState(pos).getBlock() instanceof AirBlock)) {
                //mc.playerController.clickBlock(pos, mc.objectMouseOver.sideHit);
                ((MinecraftAccessor) mc).invokeDoAttack();
                mc.interactionManager.useBlock(playerSP, mc.world, pos, target.face, target.facePos, InteractionHand.MAIN_HAND);
            }
        }
    }

    //kinda buggy, deprecated for now
    public static void tryToSwap(boolean inGame, boolean clock) {
        if (inGame && clock && TweaksToggle.QUICK_BLOCK_SWAP.getBooleanValue()) {
            if (MouseInputHandlerImpl.isRightPressed && MouseInputHandlerImpl.isLeftPressed) {

                LocalClientPlayerEntity playerSP = mc.player;

                if (playerSP.isCreative()) {
                    BlockPos pos = mc.crosshairTarget.getPos();

                    if (!(mc.world.getBlockState(pos).getBlock() instanceof AirBlock)) {
                        mc.interactionManager.useBlock(playerSP, mc.world, pos, mc.crosshairTarget.face, mc.crosshairTarget.facePos, InteractionHand.MAIN_HAND);

                        MouseInputHandlerImpl.isRightPressed = false;
                        MouseInputHandlerImpl.isLeftPressed = false;
                    }
                }
            }
        }
    }

    public static void toggleElytraFlying() {
        LocalClientPlayerEntity playerSP = mc.player;
        if (playerSP == null) return;
        ((EntityAccessor) playerSP).invokeSetFlag(7, !playerSP.isFallFlying());
    }

    public static void cancelPlayerFall(Minecraft minecraft, boolean inGame, boolean clock) {
        LocalClientPlayerEntity playerSP = Minecraft.getInstance().player;

        if (inGame && clock && playerSP != null && TweaksToggle.NO_FALL.getBooleanValue() && playerSP.fallDistance > 2F && !playerSP.isFallFlying()) {
            playerSP.networkHandler.sendPacket(new PlayerMoveC2SPacket(true));
        }
    }

    public static void riseSoundChannel(boolean isEnabled, boolean isInit) {
        if (isEnabled) {
            SoundSystemConfig.setNumberNormalChannels(1024);
            SoundSystemConfig.setNumberStreamingChannels(32);
        } else {
            SoundSystemConfig.setNumberNormalChannels(28);
            SoundSystemConfig.setNumberStreamingChannels(4);
        }
        if (isInit) {
            return;
        }
        ((SoundHandlerAccessor) Minecraft.getInstance().getSoundManager()).getsSndManager().reload();
    }

    public static boolean readTweakValueFromConfig(String tweakName) {
        Path cfgDir = Minecraft.getInstance().gameDir.toPath();
        JsonElement json = JsonUtils.parseJsonFile(cfgDir.resolve("liteconfig/common/kisdetweaks.json"));
        boolean value = false;

        if (json != null) {
            try {
                value = json.getAsJsonObject()
                        .getAsJsonObject("Tweaks")
                        .get(tweakName)
                        .getAsBoolean();
            } catch (Exception ignored) {
            }
        }

        return value;
    }
}
