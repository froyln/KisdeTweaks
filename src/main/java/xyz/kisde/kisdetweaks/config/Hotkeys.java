package xyz.kisde.kisdetweaks.config;

import com.google.common.collect.ImmutableList;
import fi.dy.masa.malilib.config.option.HotkeyConfig;
import fi.dy.masa.malilib.input.KeyBindSettings;

import java.util.List;

public class Hotkeys {
    public static final KeyBindSettings INVENTORY_CONTEXT = new KeyBindSettings(fi.dy.masa.malilib.input.Context.ANY,
            fi.dy.masa.malilib.input.KeyAction.PRESS, false, false, fi.dy.masa.malilib.input.CancelCondition.ON_SUCCESS);
    public static final KeyBindSettings INVENTORY_MODIFIER = new KeyBindSettings(fi.dy.masa.malilib.input.Context.GUI,
            fi.dy.masa.malilib.input.KeyAction.PRESS, true, false, fi.dy.masa.malilib.input.CancelCondition.NEVER);
    public static final HotkeyConfig SORT_INVENTORY_COLUMNS = new HotkeyConfig("sortInventoryColumns", "", KeyBindSettings.GUI_DEFAULT);
    public static final HotkeyConfig SORT_INVENTORY_ROWS = new HotkeyConfig("sortInventoryRows", "", KeyBindSettings.GUI_DEFAULT);
    public static final HotkeyConfig SORT_CONTAINER_COLUMNS = new HotkeyConfig("sortContainerColumns", "", KeyBindSettings.GUI_DEFAULT);
    public static final HotkeyConfig SORT_CONTAINER_ROWS = new HotkeyConfig("sortContainerRows", "", KeyBindSettings.GUI_DEFAULT);
    public static final HotkeyConfig TAKE_ALL = new HotkeyConfig("takeAll", "", KeyBindSettings.GUI_DEFAULT);
    public static final HotkeyConfig TAKE_MATCHING = new HotkeyConfig("takeMatching", "", KeyBindSettings.GUI_DEFAULT);
    public static final HotkeyConfig INVENTORY_SORT_ORDER_NEXT = new HotkeyConfig("inventorySortOrderNext", "", KeyBindSettings.GUI_DEFAULT);
    public static final HotkeyConfig INVENTORY_SORT_ORDER_PREVIOUS = new HotkeyConfig("inventorySortOrderPrevious", "", KeyBindSettings.GUI_DEFAULT);
    public static final HotkeyConfig CANCEL_INVENTORY_OPERATION = new HotkeyConfig("cancelInventoryOperation", "", KeyBindSettings.GUI_DEFAULT);
    public static final HotkeyConfig INVENTORY_LOCK_MODIFIER = new HotkeyConfig("inventoryLockModifier", "", INVENTORY_MODIFIER);
    public static final HotkeyConfig INVENTORY_MOVE_ALL_MODIFIER = new HotkeyConfig("inventoryMoveAllModifier", "L_SHIFT", INVENTORY_MODIFIER);
    public static final HotkeyConfig INVENTORY_HOTBAR_MODIFIER = new HotkeyConfig("inventoryHotbarModifier", "L_ALT", INVENTORY_MODIFIER);
    public static final HotkeyConfig INVENTORY_TOOLS = new HotkeyConfig("inventoryTools", "", INVENTORY_CONTEXT);
    public static final HotkeyConfig SORT_INVENTORY = new HotkeyConfig("sortInventory", "", KeyBindSettings.GUI_DEFAULT);
    public static final HotkeyConfig SORT_CONTAINER = new HotkeyConfig("sortContainer", "", KeyBindSettings.GUI_DEFAULT);
    public static final HotkeyConfig DEPOSIT_ALL = new HotkeyConfig("depositAll", "", KeyBindSettings.GUI_DEFAULT);
    public static final HotkeyConfig DEPOSIT_MATCHING = new HotkeyConfig("depositMatching", "", KeyBindSettings.GUI_DEFAULT);
    public static final HotkeyConfig LOCK_INVENTORY_SLOT = new HotkeyConfig("lockInventorySlot", "", KeyBindSettings.GUI_DEFAULT);
    public static final HotkeyConfig SHOW_FULL_SCOREBOARD_NUMBERS = new HotkeyConfig("showFullScoreboardNumbers", "", KeyBindSettings.INGAME_MODIFIER);
    public static final HotkeyConfig CLEAR_GHOST_BLOCK = new HotkeyConfig("clearGhostBlock", "", KeyBindSettings.INGAME_MODIFIER);
    public static final HotkeyConfig CLEAR_GHOST_BLOCK_RC = new HotkeyConfig("clearGhostBlockRightClick", "", KeyBindSettings.INGAME_MODIFIER);

    public static final HotkeyConfig DROP_INVENTORY = new HotkeyConfig("dropInventory", "", KeyBindSettings.INGAME_MODIFIER);
    public static final HotkeyConfig OPEN_CONFIG_GUI = new HotkeyConfig("openConfigGui", "END");
    public static final HotkeyConfig CLEAR_PISTORDER = new HotkeyConfig("clearPistorder", "P");
    public static final HotkeyConfig REFRESH_INVENTORY = new HotkeyConfig("refreshInventory", "", KeyBindSettings.INGAME_MODIFIER);
    public static final HotkeyConfig SWAP_BLOCK = new HotkeyConfig("swapBlock", "", KeyBindSettings.INGAME_MODIFIER);
    public static final HotkeyConfig TOGGLE_ELYTRA_FLYING = new HotkeyConfig("stopElytraFlying", "", KeyBindSettings.INGAME_MODIFIER);
    public static final HotkeyConfig TOGGLE_MAIN_HAND = new HotkeyConfig("toggleMainHand", "", KeyBindSettings.INGAME_MODIFIER);

    static {
        for (HotkeyConfig key : new HotkeyConfig[] {INVENTORY_TOOLS, SORT_INVENTORY, SORT_CONTAINER,
                DEPOSIT_ALL, DEPOSIT_MATCHING, LOCK_INVENTORY_SLOT,
                SORT_INVENTORY_COLUMNS, SORT_INVENTORY_ROWS, SORT_CONTAINER_COLUMNS, SORT_CONTAINER_ROWS, TAKE_ALL, TAKE_MATCHING, INVENTORY_SORT_ORDER_NEXT, INVENTORY_SORT_ORDER_PREVIOUS, CANCEL_INVENTORY_OPERATION, INVENTORY_LOCK_MODIFIER, INVENTORY_MOVE_ALL_MODIFIER, INVENTORY_HOTBAR_MODIFIER}) {
            String translation="kisdetweaks.hotkeys.name."+key.getName().toLowerCase(java.util.Locale.ROOT);
            key.setNameTranslationKey(translation);
            key.setPrettyNameTranslationKey(translation);
        }
        for (HotkeyConfig key : new HotkeyConfig[]{INVENTORY_LOCK_MODIFIER, INVENTORY_MOVE_ALL_MODIFIER, INVENTORY_HOTBAR_MODIFIER})
            key.setCommentTranslationKey("kisdetweaks.hotkeys.comment."+key.getName().toLowerCase(java.util.Locale.ROOT));
    }

    public static boolean isInventoryModifierHeld(HotkeyConfig key) {
        return key.getKeyBind().hasKeys() && key.getKeyBind().isKeyBindHeld();
    }

    public static final List<HotkeyConfig> HOTKEY_LIST = ImmutableList.of(
            INVENTORY_TOOLS, SORT_INVENTORY, SORT_CONTAINER, DEPOSIT_ALL, DEPOSIT_MATCHING, LOCK_INVENTORY_SLOT,
            SORT_INVENTORY_COLUMNS, SORT_INVENTORY_ROWS, SORT_CONTAINER_COLUMNS, SORT_CONTAINER_ROWS, TAKE_ALL, TAKE_MATCHING, INVENTORY_SORT_ORDER_NEXT, INVENTORY_SORT_ORDER_PREVIOUS, CANCEL_INVENTORY_OPERATION, INVENTORY_LOCK_MODIFIER, INVENTORY_MOVE_ALL_MODIFIER, INVENTORY_HOTBAR_MODIFIER,
            SHOW_FULL_SCOREBOARD_NUMBERS,
            CLEAR_GHOST_BLOCK,
            CLEAR_GHOST_BLOCK_RC,
            DROP_INVENTORY,
            OPEN_CONFIG_GUI,
            CLEAR_PISTORDER,
            REFRESH_INVENTORY,
            SWAP_BLOCK,
            TOGGLE_ELYTRA_FLYING,
            TOGGLE_MAIN_HAND
    );
}
