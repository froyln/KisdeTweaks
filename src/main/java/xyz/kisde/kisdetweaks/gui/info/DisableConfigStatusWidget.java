package xyz.kisde.kisdetweaks.gui.info;

import malilib.overlay.widget.sub.HotkeyedBooleanConfigStatusWidget;
import malilib.util.data.ConfigOnTab;
import xyz.kisde.kisdetweaks.config.DisableToggle;

public class DisableConfigStatusWidget extends HotkeyedBooleanConfigStatusWidget {
    public DisableConfigStatusWidget(DisableToggle config, ConfigOnTab configOnTab) {
        super(config.getBooleanConfig(), config::getKeyBind, configOnTab, "kisdetweaks:csi_value_disable_toggle");
    }
}
