package xyz.kisde.kisdetweaks.config;

import malilib.config.JsonModConfig;
import malilib.event.InitializationHandler;
import malilib.event.dispatch.InitializationDispatcherImpl;
import malilib.gui.config.ConfigSearchInfo;
import malilib.registry.Registry;
import xyz.kisde.kisdetweaks.Reference;
import xyz.kisde.kisdetweaks.config.option.EntityListConfig;
import xyz.kisde.kisdetweaks.config.option.EntityListConfigWidget;
import xyz.kisde.kisdetweaks.gui.ConfigScreen;
import xyz.kisde.kisdetweaks.gui.DisableToggleConfigWidget;
import xyz.kisde.kisdetweaks.gui.TweaksToggleConfigWidget;
import xyz.kisde.kisdetweaks.gui.info.DisableConfigStatusWidget;
import xyz.kisde.kisdetweaks.gui.info.TweakConfigStatusWidget;
import xyz.kisde.kisdetweaks.input.KeyboardInputHandlerImpl;
import xyz.kisde.kisdetweaks.input.KisdeTweaksHotkeyProvider;
import xyz.kisde.kisdetweaks.input.MouseInputHandlerImpl;

public class InitHandler implements InitializationHandler {
    private final xyz.kisde.kisdetweaks.LiteModKisdeTweaks mod;

    public InitHandler(xyz.kisde.kisdetweaks.LiteModKisdeTweaks mod) {
        this.mod = mod;
    }

    /**
     * This method will be called for any registered {@link InitializationHandler}
     * when the game has been initialized and the mods can register their keybinds and configs
     * to malilib without causing class loading issues.
     * <br><br>
     * So call all your (malilib-facing) mod init stuff inside this handler!
     * <br><br>
     * The classes implementing this method should be registered to {@link InitializationDispatcherImpl}
     */
    @Override
    public void registerModHandlers() {
        xyz.kisde.kisdetweaks.util.RawInput.init();
        ((net.minecraft.client.resource.manager.ReloadableResourceManager) net.minecraft.client.Minecraft.getInstance().getResourceManager())
                .addListener(new xyz.kisde.kisdetweaks.util.RedstoneColors());
        //cfgs
        Registry.CONFIG_MANAGER.registerConfigHandler(new JsonModConfig(Reference.MOD_INFO, Configs.CURRENT_VERSION, Configs.CATEGORIES));

        Registry.CONFIG_SCREEN.registerConfigScreenFactory(Reference.MOD_INFO, ConfigScreen::create);
        Registry.CONFIG_TAB.registerConfigTabSupplier(Reference.MOD_INFO, ConfigScreen::getConfigTabs);

        //widgets
        //tweaks
        Registry.CONFIG_WIDGET.registerConfigWidgetFactory(TweaksToggle.class, TweaksToggleConfigWidget::new);
        Registry.CONFIG_WIDGET.registerConfigSearchInfo(TweaksToggle.class, new ConfigSearchInfo<TweaksToggle>(true, true)
                .setBooleanStorageGetter(TweaksToggle::getBooleanConfig)
                .setKeyBindGetter(TweaksToggle::getKeyBind));
        Registry.CONFIG_STATUS_WIDGET.registerConfigStatusWidgetFactory(TweaksToggle.class, TweakConfigStatusWidget::new, "kisdetweaks:csi_value_tweak_toggle");
        //disables
        Registry.CONFIG_WIDGET.registerConfigWidgetFactory(DisableToggle.class, DisableToggleConfigWidget::new);
        Registry.CONFIG_WIDGET.registerConfigSearchInfo(DisableToggle.class, new ConfigSearchInfo<DisableToggle>(true, true)
                .setBooleanStorageGetter(DisableToggle::getBooleanConfig)
                .setKeyBindGetter(DisableToggle::getKeyBind));
        Registry.CONFIG_STATUS_WIDGET.registerConfigStatusWidgetFactory(DisableToggle.class, DisableConfigStatusWidget::new, "kisdetweaks:csi_value_disable_toggle");

        //EntityListConfig
        Registry.CONFIG_WIDGET.registerConfigWidgetFactory(EntityListConfig.class, EntityListConfigWidget::new);

        //input
        Registry.HOTKEY_MANAGER.registerHotkeyProvider(KisdeTweaksHotkeyProvider.INSTANCE);
        //Haven't use these two yet, so just leave them here?
        //Registry.INPUT_DISPATCHER.registerKeyboardInputHandler(KeyboardInputHandlerImpl.INSTANCE);
        Registry.INPUT_DISPATCHER.registerMouseClickHandler(new MouseInputHandlerImpl());

        Registry.TICK_EVENT_DISPATCHER.registerClientTickHandler(mod::onTick);
        // Client ticks stop outside a world, so leaving a world has to be handled here
        Registry.CLIENT_WORLD_CHANGE_EVENT_DISPATCHER.registerClientWorldChangeHandler(new malilib.event.ClientWorldChangeHandler() {
            @Override
            public void onPostClientWorldChange(net.minecraft.client.world.ClientWorld worldBefore, net.minecraft.client.world.ClientWorld worldAfter) {
                if (worldAfter == null) mod.onTick();
            }
        });
        Registry.RENDER_EVENT_DISPATCHER.registerWorldPostRenderer(new malilib.event.PostWorldRenderer() {
            @Override
            public void onPostWorldRender(malilib.render.RenderContext ctx, float partialTicks) {
                xyz.kisde.kisdetweaks.util.PistonPreview.render(partialTicks);
            }
        });

        //hotkey callback
        Actions.init();
        Callbacks.init();
    }
}
