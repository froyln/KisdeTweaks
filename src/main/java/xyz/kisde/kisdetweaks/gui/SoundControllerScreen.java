package xyz.kisde.kisdetweaks.gui;

import com.google.common.collect.ImmutableList;
import xyz.kisde.kisdetweaks.Reference;
import org.lwjgl.input.Mouse;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.util.SoundGains;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import malilib.registry.Registry;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.resource.Identifier;
import net.minecraft.sound.SoundEvent;

public class SoundControllerScreen extends Screen {
    private final List<Identifier> sounds = new ArrayList<>();
    private TextFieldWidget search;
    private int scroll;
    private final Screen parent;

    public SoundControllerScreen(Screen parent) {
        this.parent = parent;
    }

    @Override public void init() {
        sounds.clear();
        sounds.addAll(SoundEvent.REGISTRY.keySet());
        Collections.sort(sounds, (a, b) -> a.toString().compareToIgnoreCase(b.toString()));
        String query = search == null ? "" : search.getText();
        search = new TextFieldWidget(0, textRenderer, width / 2 - 150, 25, 300, 18);
        int limit = Math.max(32, query.length());
        for (Identifier id : sounds) limit = Math.max(limit, id.toString().length());
        search.setMaxLength(limit);
        search.setText(query);
        search.setFocused(true);
        setScroll(scroll);
    }

    @Override public void render(int mouseX, int mouseY, float partialTicks) {
        renderBackground();
        drawCenteredString(textRenderer, "Sound volume controls", width / 2, 8, 0xFFFFFF);
        search.render();
        int row = 0;
        for (Identifier id : sounds) {
            if (!matches(id)) continue;
            int y = 50 + row++ * 18 - scroll;
            if (!rowVisible(y)) continue;
            int left = width - 160, right = width - 35;
            drawString(textRenderer, textRenderer.trim(id.toString(), left - 18), 12, y + 4, 0xFFFFFF);
            fill(left, y + 4, right, y + 14, 0xFF404040);
            int volume = Math.round(SoundGains.get(Configs.Generic.SOUND_GAINS.getValue(), id.toString()) * 100);
            fill(left, y + 4, left + (right - left) * volume / 100, y + 14, 0xFF55AA55);
            drawString(textRenderer, volume + "%", right + 5, y + 4, 0xFFFFFF);
        }
        drawCenteredString(textRenderer, "Click a bar to set volume; Esc to close", width / 2, height - 12, 0xAAAAAA);
        super.render(mouseX, mouseY, partialTicks);
    }

    @Override public void handleMouse() {
        super.handleMouse();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) setScroll(scroll - Integer.signum(wheel) * 54);
    }

    private int rowCapacity() {
        return Math.max(0, (height - 50 - 12) / 18);
    }

    private boolean rowVisible(int y) {
        return y >= 50 && y < 50 + rowCapacity() * 18;
    }

    private void setScroll(int offset) {
        int maxScroll = Math.max(0, visibleCount() - rowCapacity()) * 18;
        scroll = Math.max(0, Math.min(maxScroll, offset));
    }

    @Override protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
        if (mouseY >= 25 && mouseY < 43) search.mouseClicked(mouseX, mouseY, mouseButton);
        if (mouseButton == 0 && mouseY >= 46 && mouseY < height - 6) {
            int target = Math.floorDiv(mouseY - 50 + scroll, 18);
            int rowY = 50 + target * 18 - scroll;
            if (!rowVisible(rowY) || mouseY < rowY + 4 || mouseY >= rowY + 14) return;
            int index = 0;
            for (Identifier id : sounds) {
                if (!matches(id)) continue;
                if (index++ != target) continue;
                int left = width - 160, right = width - 35;
                if (mouseX >= left && mouseX <= right) setGain(id, Math.max(0F, Math.min(1F, (mouseX - left) / (float) (right - left))));
                break;
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override protected void keyPressed(char typedChar, int keyCode) {
        if (keyCode == 1) {
            minecraft.openScreen(parent);
            return;
        }
        if (search.keyPressed(typedChar, keyCode)) { scroll = 0; return; }
        super.keyPressed(typedChar, keyCode);
    }

    private boolean matches(Identifier id) {
        return search == null || search.getText().isEmpty() || id.toString().toLowerCase(Locale.ROOT).contains(search.getText().toLowerCase(Locale.ROOT));
    }

    private int visibleCount() {
        int count = 0;
        for (Identifier id : sounds) if (matches(id)) count++;
        return count;
    }

    @Override public void removed() {
        Registry.CONFIG_MANAGER.saveConfigsIfChanged(Reference.MOD_INFO);
    }

    private void setGain(Identifier id, float gain) {
        Configs.Generic.SOUND_GAINS.setValue(ImmutableList.copyOf(
                SoundGains.replace(Configs.Generic.SOUND_GAINS.getValue(), id.toString(), gain)));
    }
}
