package xyz.kisde.kisdetweaks;

import malilib.registry.Registry;
import net.minecraft.client.Minecraft;
import net.ornithemc.osl.entrypoints.api.client.ClientModInitializer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import xyz.kisde.kisdetweaks.config.InitHandler;
import xyz.kisde.kisdetweaks.util.*;
import xyz.kisde.kisdetweaks.util.autoInventoryProcess.DropPlayerInventory;

/** Keeps the LiteLoader version's class name, so the two source trees stay easy to compare. */
public class LiteModKisdeTweaks implements ClientModInitializer {
    public static final Logger LOGGER = LogManager.getLogger(Reference.MOD_NAME);
    private boolean wasInWorld;

    @Override
    public void initClient() {
        Registry.INITIALIZATION_DISPATCHER.registerInitializationHandler(new InitHandler(this));
    }

    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.world == null) {
            if (this.wasInWorld) {
                this.wasInWorld = false;
                DurabilityViewer.clear();
                InventoryManager.cancel();
                SchematicCompletePreviewCache.clear();
                SchematicMotionPreview.clear();
                SchematicBatchCache.clear();
            }
        } else if (!this.wasInWorld) {
            this.wasInWorld = true;
            RawInput.getMouse();
        }
        boolean inGame = minecraft.world != null && minecraft.getCamera() != null;
        if (inGame) SchematicMixinCompatibility.reportInGame();
        AntiGhostBlock.autoClearGhostBlock(inGame, true);
        RefreshInventory.autoRefreshInv(inGame, true);
        AutoFish.autoReUseFishingRod(minecraft, inGame, true);
        RandomUtils.cancelPlayerFall(minecraft, inGame, true);
        DropPlayerInventory.autoDropInventory(inGame, true);
        InventoryManager.tick();
    }
}
