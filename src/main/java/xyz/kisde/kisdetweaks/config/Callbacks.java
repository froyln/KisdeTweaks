package xyz.kisde.kisdetweaks.config;

import xyz.kisde.kisdetweaks.util.BlockBlackListHelper;
import xyz.kisde.kisdetweaks.util.RandomUtils;
import xyz.kisde.kisdetweaks.util.RawInput;
import xyz.kisde.kisdetweaks.util.autoInventoryProcess.DropPlayerInventory;

public class Callbacks {
    public static void init() {
        Hotkeys.SORT_INVENTORY_COLUMNS.createCallbackForAction(Actions.SORT_INVENTORY_COLUMNS);
        Hotkeys.SORT_INVENTORY_ROWS.createCallbackForAction(Actions.SORT_INVENTORY_ROWS);
        Hotkeys.SORT_CONTAINER_COLUMNS.createCallbackForAction(Actions.SORT_CONTAINER_COLUMNS);
        Hotkeys.SORT_CONTAINER_ROWS.createCallbackForAction(Actions.SORT_CONTAINER_ROWS);
        Hotkeys.TAKE_ALL.createCallbackForAction(Actions.TAKE_ALL);
        Hotkeys.TAKE_MATCHING.createCallbackForAction(Actions.TAKE_MATCHING);
        Hotkeys.INVENTORY_SORT_ORDER_NEXT.createCallbackForAction(Actions.INVENTORY_SORT_ORDER_NEXT);
        Hotkeys.INVENTORY_SORT_ORDER_PREVIOUS.createCallbackForAction(Actions.INVENTORY_SORT_ORDER_PREVIOUS);
        Hotkeys.CANCEL_INVENTORY_OPERATION.createCallbackForAction(Actions.CANCEL_INVENTORY_OPERATION);

        Hotkeys.INVENTORY_TOOLS.createCallbackForAction(Actions.INVENTORY_TOOLS);
        Hotkeys.SORT_INVENTORY.createCallbackForAction(Actions.SORT_INVENTORY);
        Hotkeys.SORT_CONTAINER.createCallbackForAction(Actions.SORT_CONTAINER);
        Hotkeys.DEPOSIT_ALL.createCallbackForAction(Actions.DEPOSIT_ALL);
        Hotkeys.DEPOSIT_MATCHING.createCallbackForAction(Actions.DEPOSIT_MATCHING);
        Hotkeys.LOCK_INVENTORY_SLOT.createCallbackForAction(Actions.LOCK_INVENTORY_SLOT);

        Configs.Fixes.OPTIFINE_REDSTONE_COLORS.setValueChangeCallback((newValue, oldValue) -> {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
            if (mc.renderGlobal != null) mc.renderGlobal.loadRenderers();
        });
        Hotkeys.OPEN_CONFIG_GUI.createCallbackForAction(Actions.OPEN_CONFIG_GUI);
        Hotkeys.CLEAR_PISTORDER.createCallbackForAction(Actions.CLEAR_PISTORDER);
        Hotkeys.CLEAR_GHOST_BLOCK.createCallbackForAction(Actions.CLEAR_GHOST_BLOCK);
        Hotkeys.REFRESH_INVENTORY.createCallbackForAction(Actions.REFRESH_INVENTORY);
        Hotkeys.TOGGLE_MAIN_HAND.createCallbackForAction(Actions.TOGGLE_MAIN_HAND);
        Hotkeys.CLEAR_GHOST_BLOCK_RC.createCallbackForAction(Actions.CLEAR_GHOST_BLOCK_RC);
        Hotkeys.SWAP_BLOCK.createCallbackForAction(Actions.SWAP_BLOCK);
        Hotkeys.TOGGLE_ELYTRA_FLYING.createCallbackForAction(Actions.TOGGLE_ELYTRA_FLYING);
        Hotkeys.DROP_INVENTORY.createCallbackForAction(Actions.DROP_INVENTORY);

        Configs.Generic.CUSTOM_TITLE.setValueLoadCallback(RandomUtils::changeTitle);
        Configs.Generic.CUSTOM_TITLE.setValueChangeCallback((newValue, oldValue) -> RandomUtils.changeTitle(newValue));

        Configs.Generic.PERIMETER_WALL_LIST.setValueLoadCallback(BlockBlackListHelper::updatePeriWallHelper);
        Configs.Generic.PERIMETER_WALL_LIST.setValueChangeCallback(((newValue, oldValue) -> BlockBlackListHelper.updatePeriWallHelper(newValue)));

        Configs.Generic.BLOCK_HIT_LIST.setValueLoadCallback(BlockBlackListHelper::updateBlockHitRestriction);
        Configs.Generic.BLOCK_HIT_LIST.setValueChangeCallback((newValue, oldValue) -> BlockBlackListHelper.updateBlockHitRestriction(newValue));

        Configs.Generic.ITEM_DROP_LIST.setValueLoadCallback(DropPlayerInventory::updateItemDropList);
        Configs.Generic.ITEM_DROP_LIST.setValueChangeCallback(((newValue, oldValue) -> DropPlayerInventory.updateItemDropList(newValue)));

        TweaksToggle.RAW_INPUT.getBooleanConfig().setValueLoadCallback(RawInput::setEnabled);
        TweaksToggle.RAW_INPUT.getBooleanConfig().setValueChangeCallback((value, previous) -> RawInput.setEnabled(value));

        TweaksToggle.RISE_SOUND_CHANNEL.getBooleanConfig().setValueLoadCallback(newValue -> RandomUtils.riseSoundChannel(newValue, true));
        TweaksToggle.RISE_SOUND_CHANNEL.getBooleanConfig().setValueChangeCallback((newValue, oldValue) -> RandomUtils.riseSoundChannel(newValue, false));

        //Configs.Generic.ENTITY_HIT_LIST.setValueLoadCallback(EntityUtils::updateEntityHitRestriction);
        //Configs.Generic.ENTITY_HIT_LIST.setValueChangeCallback(((newValue, oldValue) -> EntityUtils.updateEntityHitRestriction(newValue)));
    }
}
