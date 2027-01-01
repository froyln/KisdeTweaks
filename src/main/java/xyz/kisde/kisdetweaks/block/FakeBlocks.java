package xyz.kisde.kisdetweaks.block;

import net.minecraft.Bootstrap;
import net.minecraft.block.Block;
import xyz.kisde.kisdetweaks.mixins.Accessors.BlocksAccessor;

public class FakeBlocks {
    public static final Block FAKE_BARRIER;
    public static final Block FAKE_STRUCTURE_VOID;

    static {
        if (!Bootstrap.isInitialized()) {
            throw new RuntimeException("Accessed Blocks before Bootstrap! but why?");
        } else {
            FAKE_BARRIER = BlocksAccessor.invokeGetOrThrow("fakebarrier");
            FAKE_STRUCTURE_VOID = BlocksAccessor.invokeGetOrThrow("fakesv");
        }
    }
}
