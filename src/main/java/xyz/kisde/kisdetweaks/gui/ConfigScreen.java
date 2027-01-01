package xyz.kisde.kisdetweaks.gui;

import com.google.common.collect.ImmutableList;
import xyz.kisde.kisdetweaks.Reference;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.config.DisableToggle;
import xyz.kisde.kisdetweaks.config.Hotkeys;
import xyz.kisde.kisdetweaks.config.TweaksToggle;

import javax.annotation.Nullable;
import malilib.config.option.ConfigInfo;
import malilib.config.util.ConfigUtils;
import malilib.gui.BaseScreen;
import malilib.gui.config.BaseConfigScreen;
import malilib.gui.config.BaseConfigTab;
import malilib.gui.config.ConfigTab;
import malilib.gui.tab.ScreenTab;
import malilib.util.data.ModInfo;
import net.minecraft.client.gui.screen.Screen;
import java.util.ArrayList;

public class ConfigScreen {
    public static final ModInfo MOD_INFO = Reference.MOD_INFO;

    private static final BaseConfigTab GENERIC = new BaseConfigTab(MOD_INFO, "generic", 160, getGenericConfigs(), ConfigScreen::create);
    private static final BaseConfigTab FIXES = new BaseConfigTab(MOD_INFO, "fixes", 200, Configs.Fixes.OPTIONS, ConfigScreen::create);
    private static final BaseConfigTab OPTIMIZATIONS = new BaseConfigTab(MOD_INFO, "optimizations", 220, Configs.Optimizations.OPTIONS, ConfigScreen::create);
    private static final BaseConfigTab TWEAKS = new BaseConfigTab(MOD_INFO, "tweaks", 200, TweaksToggle.VALUES, ConfigScreen::create);
    private static final BaseConfigTab DISABLES = new BaseConfigTab(MOD_INFO, "disables", 200, DisableToggle.VALUES, ConfigScreen::create);
    private static final BaseConfigTab HOTKEYS =  new BaseConfigTab(MOD_INFO, "hotkeys", 160, getHotKeys(), ConfigScreen::create);

    private static final ImmutableList<ConfigTab> CONFIG_TABS = ImmutableList.of(
            GENERIC,
            FIXES,
            OPTIMIZATIONS,
            TWEAKS,
            DISABLES,
            HOTKEYS
    );

    private static final ImmutableList<ScreenTab> ALL_TABS = ImmutableList.of(
            GENERIC,
            FIXES,
            OPTIMIZATIONS,
            TWEAKS,
            DISABLES,
            HOTKEYS
    );

    public static void open() {
        BaseScreen.openScreen(create());
    }

    public static BaseConfigScreen create() {
        // The parent screen should not be set here, to prevent infinite recursion via
        // the call to the parent's setWorldAndResolution -> initScreen -> switch tab -> etc.
        return new BaseConfigScreen(MOD_INFO, ALL_TABS, GENERIC, "kisdetweaks.title.screen.configs", Reference.MOD_VERSION);
    }

    public static BaseConfigScreen create(@Nullable Screen currentScreen) {
        // The parent screen should not be set here, to prevent infinite recursion via
        // the call to the parent's setWorldAndResolution -> initScreen -> switch tab -> etc.
        return new BaseConfigScreen(MOD_INFO, ALL_TABS, GENERIC, "kisdetweaks.title.screen.configs", Reference.MOD_VERSION);
    }

    public static ImmutableList<ConfigTab> getConfigTabs() {
        return CONFIG_TABS;
    }

    private static ImmutableList<ConfigInfo> getGenericConfigs() {
        ArrayList<ConfigInfo> list = new ArrayList<>(Configs.Generic.OPTIONS);
        list.remove(Configs.Generic.SOUND_GAINS);
        list.add(Configs.Generic.SOUND_CONTROLLER_MENU);
        list.add(Configs.Generic.INVENTORY_TOOLS_MENU);
        list.add(Configs.Generic.DURABILITY_HUD_POSITION);

        ConfigUtils.sortConfigsInPlaceByDisplayName(list);

        return ImmutableList.copyOf(list);
    }

    private static ImmutableList<ConfigInfo> getHotKeys() {
        ArrayList<ConfigInfo> list = new ArrayList<>(Hotkeys.HOTKEY_LIST);

        ConfigUtils.sortConfigsInPlaceByDisplayName(list);

        return ImmutableList.copyOf(list);
    }
}
