package xyz.kisde.kisdetweaks.util;

import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.imageio.ImageIO;
import net.minecraft.client.resource.Resource;
import net.minecraft.client.resource.manager.ResourceManager;
import net.minecraft.client.resource.manager.ResourceReloadListener;
import net.minecraft.resource.Identifier;
import xyz.kisde.kisdetweaks.config.Configs;

public final class RedstoneColors implements ResourceReloadListener {
    private static int[] colors;

    @Override
    public void reload(ResourceManager manager) {
        colors = null;
        for (String folder : new String[]{"optifine", "mcpatcher"}) {
            Identifier location = new Identifier("minecraft", folder + "/colormap/redstone.png");
            try (Resource resource = manager.getResource(location)) {
                BufferedImage image = ImageIO.read(resource.asStream());
                if (image != null && image.getWidth() == 16 && image.getHeight() == 1) {
                    colors = image.getRGB(0, 0, 16, 1, null, 0, 16);
                    return;
                }
            } catch (IOException ignored) {
                // Packs without this optional palette use vanilla colors.
            }
        }
    }

    public static int getColor(int power) {
        return Configs.Fixes.OPTIFINE_REDSTONE_COLORS.getBooleanValue() && colors != null
                && power >= 0 && power < 16 ? colors[power] & 0xFFFFFF : -1;
    }
}
