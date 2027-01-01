package xyz.kisde.kisdetweaks.gui;

import xyz.kisde.kisdetweaks.Reference;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.util.DurabilityViewer;

import malilib.registry.Registry;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.resource.language.I18n;

public class DurabilityHudPositionScreen extends Screen {
    private final Screen parent;
    private int[] bounds;
    private boolean dragging;
    private int lastX;
    private int lastY;

    public DurabilityHudPositionScreen(Screen parent) {
        this.parent = parent;
    }

    @Override public void render(int mouseX, int mouseY, float partialTicks) {
        renderBackground();
        bounds = DurabilityViewer.renderPreview();
        fill(bounds[0] - 2, bounds[1] - 2, bounds[2] + 2, bounds[1] - 1, 0xFF55FFFF);
        fill(bounds[0] - 2, bounds[3] + 1, bounds[2] + 2, bounds[3] + 2, 0xFF55FFFF);
        fill(bounds[0] - 2, bounds[1] - 2, bounds[0] - 1, bounds[3] + 2, 0xFF55FFFF);
        fill(bounds[2] + 1, bounds[1] - 2, bounds[2] + 2, bounds[3] + 2, 0xFF55FFFF);
        drawCenteredString(textRenderer, I18n.translate("kisdetweaks.message.move_durability_hud"), width / 2, 12, 0xFFFFFF);
    }

    @Override protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (button == 0 && bounds != null && mouseX >= bounds[0] - 2 && mouseX <= bounds[2] + 2
                && mouseY >= bounds[1] - 2 && mouseY <= bounds[3] + 2) {
            dragging = true;
            lastX = mouseX;
            lastY = mouseY;
        }
    }

    @Override protected void mouseDragged(int mouseX, int mouseY, int button, long elapsed) {
        if (!dragging || button != 0) return;
        int dx = Math.max(2 - bounds[0], Math.min(width - 2 - bounds[2], mouseX - lastX));
        int dy = Math.max(2 - bounds[1], Math.min(height - 2 - bounds[3], mouseY - lastY));
        String corner = Configs.Generic.DURABILITY_HUD_CORNER.getValue().getName();
        if (dx != 0) Configs.Generic.DURABILITY_HUD_X_OFFSET.setIntegerValue(
                corner.endsWith("left") ? bounds[0] + dx - 6 : width - 6 - bounds[2] - dx);
        if (dy != 0) Configs.Generic.DURABILITY_HUD_Y_OFFSET.setIntegerValue(
                corner.startsWith("top") ? bounds[1] + dy - 42 : height - 26 - bounds[3] - dy);
        lastX = mouseX;
        lastY = mouseY;
    }

    @Override protected void mouseReleased(int mouseX, int mouseY, int state) {
        dragging = false;
    }

    @Override protected void keyPressed(char typedChar, int keyCode) {
        if (keyCode == 1) minecraft.openScreen(parent);
        else super.keyPressed(typedChar, keyCode);
    }

    @Override public void removed() {
        Registry.CONFIG_MANAGER.saveConfigsIfChanged(Reference.MOD_INFO);
    }
}
