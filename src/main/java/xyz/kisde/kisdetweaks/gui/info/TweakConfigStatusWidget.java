package xyz.kisde.kisdetweaks.gui.info;

import malilib.overlay.widget.sub.HotkeyedBooleanConfigStatusWidget;
import malilib.util.data.ConfigOnTab;
import xyz.kisde.kisdetweaks.config.TweaksToggle;

public class TweakConfigStatusWidget extends HotkeyedBooleanConfigStatusWidget {
    public TweakConfigStatusWidget(TweaksToggle config, ConfigOnTab configOnTab) {
        super(config.getBooleanConfig(), config::getKeyBind, configOnTab, "kisdetweaks:csi_value_tweak_toggle");
    }
}
