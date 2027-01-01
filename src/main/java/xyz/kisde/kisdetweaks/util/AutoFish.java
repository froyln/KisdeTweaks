package xyz.kisde.kisdetweaks.util;

import malilib.overlay.message.MessageUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.living.player.LocalClientPlayerEntity;
import net.minecraft.item.FishingRodItem;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import xyz.kisde.kisdetweaks.config.TweaksToggle;

public class AutoFish {
    private static LocalClientPlayerEntity pendingPlayer;
    private static InteractionHand pendingHand;
    private static int recastTicks;

    public static void retractFishingRod(double x, double y, double z) {
        Minecraft mc = Minecraft.getInstance();
        LocalClientPlayerEntity player = mc.player;
        if (player == null || player.fishingBobber == null || mc.interactionManager == null) return;
        // Allow for sound packet quantization and bobber movement between updates.
        if (player.fishingBobber.squaredDistanceTo(x, y, z) > 1.0D) return;

        InteractionHand hand = player.getItemInMainHand().getItem() instanceof FishingRodItem
                ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        if (!(player.getItemInHand(hand).getItem() instanceof FishingRodItem)) return;

        if (mc.interactionManager.useItem(player, player.world, hand) == InteractionResult.SUCCESS) {
            pendingPlayer = player;
            pendingHand = hand;
            recastTicks = 20;
            MessageUtils.printCustomActionbarMessage("kisdetweaks.message.catch_fish");
        }
    }

    public static void autoReUseFishingRod(Minecraft minecraft, boolean inGame, boolean clock) {
        if (pendingPlayer == null) return;

        LocalClientPlayerEntity player = minecraft.player;
        if (!TweaksToggle.AUTO_FISH.getBooleanValue() || player != pendingPlayer
                || minecraft.interactionManager == null
                || !(player.getItemInHand(pendingHand).getItem() instanceof FishingRodItem)) {
            pendingPlayer = null;
            return;
        }

        if (!inGame || !clock || --recastTicks > 0) return;
        pendingPlayer = null;
        if (player.fishingBobber == null) {
            minecraft.interactionManager.useItem(player, player.world, pendingHand);
        }
    }
}
