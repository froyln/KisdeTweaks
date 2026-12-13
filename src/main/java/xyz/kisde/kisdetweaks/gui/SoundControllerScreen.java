package xyz.kisde.kisdetweaks.gui;

import com.google.common.collect.ImmutableList;
import fi.dy.masa.malilib.registry.Registry;
import xyz.kisde.kisdetweaks.Reference;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import org.lwjgl.input.Mouse;
import xyz.kisde.kisdetweaks.config.Configs;
import xyz.kisde.kisdetweaks.util.SoundGains;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class SoundControllerScreen extends GuiScreen {
    private final List<ResourceLocation> sounds = new ArrayList<>();
    private GuiTextField search;
    private int scroll;
    private final GuiScreen parent;

    public SoundControllerScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @Override public void initGui() {
        sounds.clear();
        sounds.addAll(SoundEvent.REGISTRY.getKeys());
        Collections.sort(sounds, (a, b) -> a.toString().compareToIgnoreCase(b.toString()));
        String query = search == null ? "" : search.getText();
        search = new GuiTextField(0, fontRenderer, width / 2 - 150, 25, 300, 18);
        int limit = Math.max(32, query.length());
        for (ResourceLocation id : sounds) limit = Math.max(limit, id.toString().length());
        search.setMaxStringLength(limit);
        search.setText(query);
        search.setFocused(true);
        setScroll(scroll);
    }

    @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(fontRenderer, "Sound volume controls", width / 2, 8, 0xFFFFFF);
        search.drawTextBox();
        int row = 0;
        for (ResourceLocation id : sounds) {
            if (!matches(id)) continue;
            int y = 50 + row++ * 18 - scroll;
            if (!rowVisible(y)) continue;
            int left = width - 160, right = width - 35;
            drawString(fontRenderer, fontRenderer.trimStringToWidth(id.toString(), left - 18), 12, y + 4, 0xFFFFFF);
            drawRect(left, y + 4, right, y + 14, 0xFF404040);
            int volume = Math.round(SoundGains.get(Configs.Generic.SOUND_GAINS.getValue(), id.toString()) * 100);
            drawRect(left, y + 4, left + (right - left) * volume / 100, y + 14, 0xFF55AA55);
            drawString(fontRenderer, volume + "%", right + 5, y + 4, 0xFFFFFF);
        }
        drawCenteredString(fontRenderer, "Click a bar to set volume; Esc to close", width / 2, height - 12, 0xAAAAAA);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override public void handleMouseInput() throws IOException {
        super.handleMouseInput();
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

    @Override protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseY >= 25 && mouseY < 43) search.mouseClicked(mouseX, mouseY, mouseButton);
        if (mouseButton == 0 && mouseY >= 46 && mouseY < height - 6) {
            int target = Math.floorDiv(mouseY - 50 + scroll, 18);
            int rowY = 50 + target * 18 - scroll;
            if (!rowVisible(rowY) || mouseY < rowY + 4 || mouseY >= rowY + 14) return;
            int index = 0;
            for (ResourceLocation id : sounds) {
                if (!matches(id)) continue;
                if (index++ != target) continue;
                int left = width - 160, right = width - 35;
                if (mouseX >= left && mouseX <= right) setGain(id, Math.max(0F, Math.min(1F, (mouseX - left) / (float) (right - left))));
                break;
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == 1) {
            mc.displayGuiScreen(parent);
            return;
        }
        if (search.textboxKeyTyped(typedChar, keyCode)) { scroll = 0; return; }
        super.keyTyped(typedChar, keyCode);
    }

    private boolean matches(ResourceLocation id) {
        return search == null || search.getText().isEmpty() || id.toString().toLowerCase(Locale.ROOT).contains(search.getText().toLowerCase(Locale.ROOT));
    }

    private int visibleCount() {
        int count = 0;
        for (ResourceLocation id : sounds) if (matches(id)) count++;
        return count;
    }

    @Override public void onGuiClosed() {
        Registry.CONFIG_MANAGER.saveConfigsIfChanged(Reference.MOD_INFO);
    }

    private void setGain(ResourceLocation id, float gain) {
        Configs.Generic.SOUND_GAINS.setValue(ImmutableList.copyOf(
                SoundGains.replace(Configs.Generic.SOUND_GAINS.getValue(), id.toString(), gain)));
    }
}
