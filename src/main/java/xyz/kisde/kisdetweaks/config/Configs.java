package xyz.kisde.kisdetweaks.config;


import com.google.common.collect.ImmutableList;
import fi.dy.masa.malilib.config.category.BaseConfigOptionCategory;
import fi.dy.masa.malilib.config.category.ConfigOptionCategory;
import fi.dy.masa.malilib.config.option.*;
import fi.dy.masa.malilib.config.option.GenericButtonConfig;
import fi.dy.masa.malilib.config.option.list.BlackWhiteListConfig;
import fi.dy.masa.malilib.config.option.list.BlockListConfig;
import fi.dy.masa.malilib.config.option.list.ItemListConfig;
import fi.dy.masa.malilib.config.option.list.StringListConfig;
import fi.dy.masa.malilib.config.value.BlackWhiteList;
import fi.dy.masa.malilib.config.value.BaseOptionListConfigValue;
import fi.dy.masa.malilib.input.Hotkey;
import fi.dy.masa.malilib.util.game.BlockUtils;
import fi.dy.masa.malilib.util.game.ItemUtils;
import fi.dy.masa.malilib.util.restriction.UsageRestriction;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import xyz.kisde.kisdetweaks.Reference;
import xyz.kisde.kisdetweaks.util.autoInventoryProcess.AutoDropContainerType;
import xyz.kisde.kisdetweaks.config.option.EntityListConfig;
import xyz.kisde.kisdetweaks.gui.SoundControllerScreen;
import net.minecraft.client.Minecraft;

import java.sql.Ref;
import java.util.List;

public class Configs {

    //Generic and misc options goes here
    public static class Generic {
        public static final BooleanConfig INVENTORY_BOTH_SIDES = new BooleanConfig("inventoryButtonsBothSides", false);
        public static final BooleanConfig INVENTORY_INCLUDE_HOTBAR = new BooleanConfig("inventoryIncludeHotbar", false);
        public static final BooleanConfig INVENTORY_MOVE_ALL = new BooleanConfig("inventoryMoveAll", false);
        public static final IntegerConfig INVENTORY_CLICK_DELAY = new IntegerConfig("inventoryClickDelay", 0, 0, 10);
        public static final OptionListConfig<InventorySortOrder> INVENTORY_SORT_ORDER = new OptionListConfig<>("inventorySortOrder", InventorySortOrder.CREATIVE, InventorySortOrder.VALUES);
        public static final BooleanConfig INVENTORY_TOOLBAR = new BooleanConfig("inventoryToolbar", true);
        public static final BooleanConfig INVENTORY_TOOL_REPLACE = new BooleanConfig("inventoryToolReplace", false);
        public static final IntegerConfig INVENTORY_TOOL_THRESHOLD = new IntegerConfig("inventoryToolThreshold", 10, 1, 1500);
        public static final GenericButtonConfig INVENTORY_TOOLS_MENU = new GenericButtonConfig("inventoryToolsMenu", "Open", button -> {
            xyz.kisde.kisdetweaks.gui.InventoryToolsScreen.open(); return true;
        }, "kisdetweaks.config.comment.inventorytoolsmenu");

        public static final BooleanConfig DURABILITY_SHOW_EMPTY = new BooleanConfig("durabilityShowEmpty", true);
        public static final IntegerConfig DURABILITY_HUD_X_OFFSET = new IntegerConfig("durabilityHudXOffset", 12, 0, 4096);
        public static final IntegerConfig DURABILITY_HUD_Y_OFFSET = new IntegerConfig("durabilityHudYOffset", 0, 0, 4096);
        public static final GenericButtonConfig DURABILITY_HUD_POSITION = new GenericButtonConfig(
                "durabilityHudPosition", "Move HUD", button -> {
                    Minecraft mc = Minecraft.getMinecraft();
                    mc.displayGuiScreen(new xyz.kisde.kisdetweaks.gui.DurabilityHudPositionScreen(mc.currentScreen));
                    return true;
                }, "kisdetweaks.config.comment.durabilityhudposition");
        public static final BooleanConfig DURABILITY_PERCENTAGES = new BooleanConfig("durabilityPercentages", false);
        public static final IntegerConfig DURABILITY_SHOW_DAMAGE_AT_PERCENT = new IntegerConfig("durabilityShowDamageAtPercent", 80, 0, 100);
        public static final IntegerConfig DURABILITY_HIDE_OVER_PERCENT = new IntegerConfig("durabilityHideOverPercent", 100, 0, 100);
        public static final IntegerConfig DURABILITY_WARNING_AMOUNT = new IntegerConfig("durabilityWarningAmount", 100, 1, 1500);
        public static final IntegerConfig DURABILITY_WARNING_PERCENT = new IntegerConfig("durabilityWarningPercent", 10, 1, 100);
        public static final OptionListConfig<DurabilityHudCorner> DURABILITY_HUD_CORNER = new OptionListConfig<>("durabilityHudCorner", DurabilityHudCorner.BOTTOM_RIGHT, DurabilityHudCorner.VALUES);
        public static final OptionListConfig<DurabilityWarningMode> DURABILITY_WARNING_MODE = new OptionListConfig<>("durabilityWarningMode", DurabilityWarningMode.SOUND, DurabilityWarningMode.VALUES);
        public static final HotkeyedBooleanConfig CALCULATOR_ENABLED = new HotkeyedBooleanConfig("calculatorEnabled", true, "");
        public static final OptionListConfig<CommandCompletionMode> COMMAND_COMPLETION_MODE = new OptionListConfig<>("commandCompletionMode", CommandCompletionMode.LOOSE, CommandCompletionMode.VALUES);
        public static final BooleanConfig COMMAND_COMPLETION_CASE_SENSITIVE = new BooleanConfig("commandCompletionCaseSensitive", false);
        public static final StringConfig COMMAND_COMPLETION_HIDDEN_PREFIX = new StringConfig("commandCompletionHiddenPrefix", "");
        public static final BooleanConfig COMMAND_COMPLETION_NBT = new BooleanConfig("commandCompletionNbt", true);
        public static final HotkeyedBooleanConfig COMMAND_COMPLETION_ENABLED = new HotkeyedBooleanConfig("commandCompletionEnabled", true, "");
        public static final HotkeyedBooleanConfig BETTER_BOOKS_ENABLED = new HotkeyedBooleanConfig("betterBooksEnabled", true, "");
        public static final HotkeyedBooleanConfig INFINITE_SAVED_HOTBARS_ENABLED = new HotkeyedBooleanConfig("infiniteSavedHotbarsEnabled", true, "");
        public static final HotkeyedBooleanConfig LITEMATICA_SHULKER_PICK_ENABLED = new HotkeyedBooleanConfig("litematicaShulkerPickEnabled", true, "");
        public static final HotkeyedBooleanConfig PISTORDER_ENABLED = new HotkeyedBooleanConfig("pistorderEnabled", true, "");
        public static final HotkeyedBooleanConfig SOUND_CONTROLLER_ENABLED = new HotkeyedBooleanConfig("soundControllerEnabled", true, "");
        public static final HotkeyedBooleanConfig ENTITY_RENDER_DISABLER = new HotkeyedBooleanConfig("entityRenderDisabler", false, "");
        public static final EntityListConfig HIDDEN_ENTITIES = EntityListConfig.create("hiddenEntities", ImmutableList.<Class<? extends Entity>>of());
        public static final HotkeyedBooleanConfig PORTAL_PLACEMENT_SAFETY = new HotkeyedBooleanConfig("portalPlacementSafety", true, "");
        public static final StringListConfig SOUND_GAINS = new StringListConfig("soundGains", ImmutableList.of());
        public static final GenericButtonConfig SOUND_CONTROLLER_MENU = new GenericButtonConfig(
                "soundControllerMenu", "Open", button -> {
                    Minecraft mc = Minecraft.getMinecraft();
                    mc.displayGuiScreen(new SoundControllerScreen(mc.currentScreen));
                    return true;
                }, "kisdetweaks.config.comment.soundcontrollermenu");
        public static final HotkeyedBooleanConfig ADDITIONAL_BLOCK_BREAKING_COOLDOWN = new HotkeyedBooleanConfig("additionalBlockBreakingCooldown", false,"");
        public static final IntegerConfig ADDITIONAL_DELAY = new IntegerConfig("additionalDelay", 2, 0, 20);
        public static final HotkeyedBooleanConfig AUTO_CLEAR_GHOST_BLOCK = new HotkeyedBooleanConfig("autoClearGhostBlock", false, "");
        public static final IntegerConfig AUTO_CLEAR_GHOST_BLOCK_INTERVAL = new IntegerConfig("autoClearGhostBlockInterval", 100, 1, 1000);
        public static final HotkeyedBooleanConfig AUTO_DROP_CONTAINER = new HotkeyedBooleanConfig("autoDropContainer", false, "");
        public static final OptionListConfig<AutoDropContainerType> AUTO_DROP_CONTAINER_TYPE = new OptionListConfig<>("autoDropContainerType", AutoDropContainerType.SHULKER, AutoDropContainerType.VALUES);
        public static final HotkeyedBooleanConfig AUTO_FILL_CONTAINER = new HotkeyedBooleanConfig("autoFillContainer", false, "");
        public static final IntegerConfig AUTO_FILL_CONTAINER_LIMIT = new IntegerConfig("autoFillContainerLimit", 3, 1, 36);
        public static final HotkeyedBooleanConfig AUTO_REFRESH_INVENTORY = new HotkeyedBooleanConfig("autoRefreshInventory", false, "");
        public static final IntegerConfig AUTO_REFRESH_INVENTORY_INTERVAL = new IntegerConfig("autoRefreshInventoryInterval", 100, 1, 1000);
        public static final HotkeyedBooleanConfig AUTO_DROP_INVENTORY = new HotkeyedBooleanConfig("autoDropInventory", false, "");
        public static final IntegerConfig AUTO_DROP_INVENTORY_INTERVAL = new IntegerConfig("autoDropInventoryInterval", 100, 1, 12000);

        public static final IntegerConfig BACKGROUND_FPS_LIMIT = new IntegerConfig("backgroundFPSLimit", -1, -1, 999);
        public static final IntegerConfig CLIENT_TIME = new IntegerConfig("clientTime", 6000, 0, 24000);
        public static final StringConfig CUSTOM_TITLE  = new StringConfig("customTitle", "Minecraft 1.12.2");
        public static final IntegerConfig MAX_CHAT_HEIGHT = new IntegerConfig("maxChatHeight", 180, 180, 1000);
        public static final IntegerConfig MAX_CHAT_WIDTH = new IntegerConfig("maxChatWidth", 280, 280, 1000);

        public static final BlackWhiteListConfig<Block> BLOCK_HIT_LIST = new BlackWhiteListConfig<>("blockHitList", BlackWhiteList.blocks(UsageRestriction.ListType.BLACKLIST, ImmutableList.of(Blocks.DRAGON_EGG), ImmutableList.of())) ;
        public static final StringListConfig ENTITY_HIT_LIST = new StringListConfig("entityHitList", ImmutableList.of("EntityEnderCrystal"));
        //not usable cuz forge messing with registry
        //public static final BlackWhiteListConfig<Class <? extends Entity>> ENTITY_HIT_LIST = new BlackWhiteListConfig<>("entityHitList", EntityListConfig.entities(UsageRestriction.ListType.BLACKLIST, ImmutableList.of(EntityEnderCrystal.class), ImmutableList.of()));
        public static final BlockListConfig PERIMETER_WALL_LIST = new BlockListConfig("perimeterWallList", ImmutableList.of(Blocks.SANDSTONE, Blocks.NETHERRACK), BlockUtils::getBlockRegistryName, BlockUtils::getBlockByRegistryName);
        public static final BlackWhiteListConfig<Item> ITEM_DROP_LIST = new BlackWhiteListConfig<>("itemDropList", BlackWhiteList.itemNames((UsageRestriction.ListType.WHITELIST),ImmutableList.of(), ImmutableList.of("minecraft:stone")));

        public static final ImmutableList<ConfigOption<?>> OPTIONS = ImmutableList.of(
                INVENTORY_TOOLBAR, INVENTORY_BOTH_SIDES, INVENTORY_INCLUDE_HOTBAR, INVENTORY_MOVE_ALL, INVENTORY_CLICK_DELAY, INVENTORY_SORT_ORDER, INVENTORY_TOOL_REPLACE, INVENTORY_TOOL_THRESHOLD,
                DURABILITY_SHOW_EMPTY,
                DURABILITY_HUD_X_OFFSET,
                DURABILITY_HUD_Y_OFFSET,
                DURABILITY_PERCENTAGES,
                DURABILITY_SHOW_DAMAGE_AT_PERCENT,
                DURABILITY_HIDE_OVER_PERCENT,
                DURABILITY_WARNING_AMOUNT,
                DURABILITY_WARNING_PERCENT,
                DURABILITY_HUD_CORNER,
                DURABILITY_WARNING_MODE,
                CALCULATOR_ENABLED,
                COMMAND_COMPLETION_ENABLED,
                COMMAND_COMPLETION_MODE, COMMAND_COMPLETION_CASE_SENSITIVE, COMMAND_COMPLETION_HIDDEN_PREFIX, COMMAND_COMPLETION_NBT,
                BETTER_BOOKS_ENABLED,
                INFINITE_SAVED_HOTBARS_ENABLED,
                LITEMATICA_SHULKER_PICK_ENABLED,
                PISTORDER_ENABLED,
                SOUND_CONTROLLER_ENABLED,
                ENTITY_RENDER_DISABLER,
                HIDDEN_ENTITIES,
                PORTAL_PLACEMENT_SAFETY,
                SOUND_GAINS,
                ADDITIONAL_BLOCK_BREAKING_COOLDOWN,
                ADDITIONAL_DELAY,
                AUTO_CLEAR_GHOST_BLOCK,
                AUTO_CLEAR_GHOST_BLOCK_INTERVAL,
                AUTO_DROP_CONTAINER,
                AUTO_DROP_CONTAINER_TYPE,
                AUTO_DROP_INVENTORY,
                AUTO_DROP_INVENTORY_INTERVAL,
                AUTO_FILL_CONTAINER,
                AUTO_FILL_CONTAINER_LIMIT,
                AUTO_REFRESH_INVENTORY,
                AUTO_REFRESH_INVENTORY_INTERVAL,
                BACKGROUND_FPS_LIMIT,
                BLOCK_HIT_LIST,
                CLIENT_TIME,
                CUSTOM_TITLE,
                ENTITY_HIT_LIST,
                ITEM_DROP_LIST,
                MAX_CHAT_HEIGHT,
                MAX_CHAT_WIDTH,
                PERIMETER_WALL_LIST
        );

        public static final List<Hotkey> OPTIONS_HOTKEY = ImmutableList.of(
                CALCULATOR_ENABLED,
                COMMAND_COMPLETION_ENABLED,
                BETTER_BOOKS_ENABLED,
                INFINITE_SAVED_HOTBARS_ENABLED,
                LITEMATICA_SHULKER_PICK_ENABLED,
                PISTORDER_ENABLED,
                SOUND_CONTROLLER_ENABLED,
                ENTITY_RENDER_DISABLER,
                PORTAL_PLACEMENT_SAFETY,
                ADDITIONAL_BLOCK_BREAKING_COOLDOWN,
                AUTO_CLEAR_GHOST_BLOCK,
                AUTO_DROP_CONTAINER,
                AUTO_FILL_CONTAINER,
                AUTO_REFRESH_INVENTORY,
                AUTO_DROP_INVENTORY
        );
    }

    public static class CommandCompletionMode extends BaseOptionListConfigValue {
        public static final CommandCompletionMode STRICT = new CommandCompletionMode("strict", xyz.kisde.kisdetweaks.util.SuggestionMatching.Mode.STRICT);
        public static final CommandCompletionMode SLIGHTLY_LOOSE = new CommandCompletionMode("slightly_loose", xyz.kisde.kisdetweaks.util.SuggestionMatching.Mode.SLIGHTLY_LOOSE);
        public static final CommandCompletionMode LOOSE = new CommandCompletionMode("loose", xyz.kisde.kisdetweaks.util.SuggestionMatching.Mode.LOOSE);
        public static final CommandCompletionMode VERY_LOOSE = new CommandCompletionMode("very_loose", xyz.kisde.kisdetweaks.util.SuggestionMatching.Mode.VERY_LOOSE);
        public static final ImmutableList<CommandCompletionMode> VALUES = ImmutableList.of(STRICT, SLIGHTLY_LOOSE, LOOSE, VERY_LOOSE);
        public final xyz.kisde.kisdetweaks.util.SuggestionMatching.Mode mode;
        private CommandCompletionMode(String name, xyz.kisde.kisdetweaks.util.SuggestionMatching.Mode mode) {
            super(name, "kisdetweaks.label.commandcompletion." + name);
            this.mode = mode;
        }
    }

    public static class InventorySortOrder extends BaseOptionListConfigValue {
        public static final InventorySortOrder CREATIVE = new InventorySortOrder("creative");
        public static final InventorySortOrder NAME = new InventorySortOrder("name");
        public static final InventorySortOrder IDENTIFIER = new InventorySortOrder("identifier");
        public static final InventorySortOrder RAW_ID = new InventorySortOrder("raw_id");
        public static final ImmutableList<InventorySortOrder> VALUES = ImmutableList.of(CREATIVE, NAME, IDENTIFIER, RAW_ID);
        private InventorySortOrder(String name) { super(name, "kisdetweaks.label.inventory.sort." + name); }
    }

    public static class DurabilityHudCorner extends BaseOptionListConfigValue {
        public static final DurabilityHudCorner TOP_LEFT = new DurabilityHudCorner("top_left");
        public static final DurabilityHudCorner TOP_RIGHT = new DurabilityHudCorner("top_right");
        public static final DurabilityHudCorner BOTTOM_LEFT = new DurabilityHudCorner("bottom_left");
        public static final DurabilityHudCorner BOTTOM_RIGHT = new DurabilityHudCorner("bottom_right");
        public static final ImmutableList<DurabilityHudCorner> VALUES = ImmutableList.of(TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT);
        private DurabilityHudCorner(String name) { super(name, "kisdetweaks.label.durability.corner." + name); }
    }

    public static class DurabilityWarningMode extends BaseOptionListConfigValue {
        public static final DurabilityWarningMode NONE = new DurabilityWarningMode("none");
        public static final DurabilityWarningMode SOUND = new DurabilityWarningMode("sound");
        public static final DurabilityWarningMode VISUAL = new DurabilityWarningMode("visual");
        public static final DurabilityWarningMode BOTH = new DurabilityWarningMode("both");
        public static final ImmutableList<DurabilityWarningMode> VALUES = ImmutableList.of(NONE, SOUND, VISUAL, BOTH);
        private DurabilityWarningMode(String name) { super(name, "kisdetweaks.label.durability.warning." + name); }
    }

    public static class Fixes {
        public static final BooleanConfig MALILIB_MENU_HOTKEY_FIX = new BooleanConfig("malilibMenuHotkeyFix", true);
        public static final BooleanConfig MALILIB_HOTKEY_RECOVERY = new BooleanConfig("malilibHotkeyRecovery", true);
        public static final BooleanConfig INVENTORY_OFFHAND_SWAP_FIX = new BooleanConfig("inventoryOffhandSwapFix", true);
        public static final BooleanConfig ITEM_SCROLLER_CRAFTING_FIX = new BooleanConfig("itemScrollerCraftingFix", false);
        public static final BooleanConfig ITEM_SCROLLER_MASS_CRAFTING_FIX = new BooleanConfig("itemScrollerMassCraftingFix", true);
        public static final BooleanConfig TWEAKEROO_COMPARATOR_PLACEMENT_FIX = new BooleanConfig("tweakerooComparatorPlacementFix", false);
        public static final BooleanConfig TWEAKEROO_FREE_CAMERA_HUD_FIX = new BooleanConfig("tweakerooFreeCameraHudFix", true);
        public static final BooleanConfig FAST_OBSERVER_PLACEMENT_FIX = new BooleanConfig("fastObserverPlacementFix", false);
        public static final BooleanConfig HOTBAR_HOTKEYS_FIX = new BooleanConfig("hotbarHotkeysFix", true);
        public static final BooleanConfig OPTIFINE_REDSTONE_COLORS = new BooleanConfig("optifineRedstoneColors", true);
        public static final ImmutableList<ConfigOption<?>> OPTIONS = ImmutableList.of(MALILIB_MENU_HOTKEY_FIX, MALILIB_HOTKEY_RECOVERY, INVENTORY_OFFHAND_SWAP_FIX, HOTBAR_HOTKEYS_FIX, OPTIFINE_REDSTONE_COLORS, FAST_OBSERVER_PLACEMENT_FIX,
                ITEM_SCROLLER_CRAFTING_FIX, ITEM_SCROLLER_MASS_CRAFTING_FIX, TWEAKEROO_COMPARATOR_PLACEMENT_FIX,
                TWEAKEROO_FREE_CAMERA_HUD_FIX);
    }

    public static class Optimizations {
        public static final BooleanConfig ENABLED = new BooleanConfig("litematicaOptimizationsEnabled", true);
        public static final BooleanConfig LITEMATICA_QUEUED_NEAR_REBUILDS =
                new BooleanConfig("litematicaQueuedNearRebuilds", true);
        public static final BooleanConfig LITEMATICA_SKIP_EMPTY_SECTIONS =
                new BooleanConfig("litematicaSkipEmptySections", true);
        public static final IntegerConfig LITEMATICA_BUILD_THREADS =
                new IntegerConfig("litematicaBuildThreads", 0, -1, 32);
        public static final BooleanConfig LITEMATICA_ADAPTIVE_PLACEMENT_BUDGET =
                new BooleanConfig("litematicaAdaptivePlacementBudget", true);
        public static final IntegerConfig LITEMATICA_CATCH_UP_BUDGET =
                new IntegerConfig("litematicaCatchUpBudget", 8, 0, 45);
        public static final BooleanConfig LITEMATICA_REDUCE_DISTANT_OUTLINES =
                new BooleanConfig("litematicaReduceDistantOutlines", true);
        public static final BooleanConfig LITEMATICA_BATCH_DRAWING =
                new BooleanConfig("litematicaBatchDrawing", true);
        public static final BooleanConfig LITEMATICA_SMOOTH_MOVING =
                new BooleanConfig("litematicaSmoothMoving", true);
        public static final BooleanConfig LITEMATICA_COMPLETE_MOVING_COPY =
                new BooleanConfig("litematicaCompleteMovingCopy", true);
        public static final IntegerConfig LITEMATICA_MOVE_DELAY =
                new IntegerConfig("litematicaMoveDelay", 250, 0, 2000);
        public static final BooleanConfig LITEMATICA_COMPACT_STORAGE =
                new BooleanConfig("litematicaCompactStorage", true);
        public static final BooleanConfig LITEMATICA_LOAD_MEMORY_LIMIT =
                new BooleanConfig("litematicaLoadMemoryLimit", false);
        public static final BooleanConfig LITEMATICA_RENDER_STATS =
                new BooleanConfig("litematicaRenderStats", true);
        public static final ImmutableList<ConfigOption<?>> OPTIONS = ImmutableList.of(ENABLED,
                LITEMATICA_QUEUED_NEAR_REBUILDS, LITEMATICA_SKIP_EMPTY_SECTIONS, LITEMATICA_BUILD_THREADS,
                LITEMATICA_ADAPTIVE_PLACEMENT_BUDGET, LITEMATICA_CATCH_UP_BUDGET,
                LITEMATICA_REDUCE_DISTANT_OUTLINES, LITEMATICA_BATCH_DRAWING, LITEMATICA_SMOOTH_MOVING,
                LITEMATICA_COMPLETE_MOVING_COPY, LITEMATICA_MOVE_DELAY,
                LITEMATICA_COMPACT_STORAGE,
                LITEMATICA_LOAD_MEMORY_LIMIT, LITEMATICA_RENDER_STATS);

        public static boolean isEnabled(BooleanConfig option) {
            return ENABLED.getBooleanValue() && option.getBooleanValue();
        }

        public static boolean wantsBackgroundRebuilds() {
            return isEnabled(LITEMATICA_QUEUED_NEAR_REBUILDS) || isEnabled(LITEMATICA_SMOOTH_MOVING);
        }

        public static int buildThreads() {
            return ENABLED.getBooleanValue() ? LITEMATICA_BUILD_THREADS.getIntegerValue() : 0;
        }
    }

    public static final int CURRENT_VERSION = 1;

    public static final List<ConfigOptionCategory> CATEGORIES = ImmutableList.of(
            BaseConfigOptionCategory.normal(Reference.MOD_INFO, "Generic", Generic.OPTIONS),
            BaseConfigOptionCategory.normal(Reference.MOD_INFO, "Fixes", Fixes.OPTIONS),
            BaseConfigOptionCategory.normal(Reference.MOD_INFO, "Optimizations", Optimizations.OPTIONS),
            BaseConfigOptionCategory.normal(Reference.MOD_INFO, "Tweaks", TweaksToggle.TOGGLE_CONFIGS),
            BaseConfigOptionCategory.normal(Reference.MOD_INFO, "TweakHotkeys", TweaksToggle.TOGGLE_HOTKEYS),
            BaseConfigOptionCategory.normal(Reference.MOD_INFO, "Disables", DisableToggle.TOGGLE_CONFIGS),
            BaseConfigOptionCategory.normal(Reference.MOD_INFO, "DisableHotKeys", DisableToggle.TOGGLE_HOTKEYS),
            BaseConfigOptionCategory.normal(Reference.MOD_INFO, "Hotkeys", Hotkeys.HOTKEY_LIST)
    );
}
