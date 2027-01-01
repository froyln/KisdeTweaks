package xyz.kisde.kisdetweaks.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.client.render.block.BlockLayer;
import net.minecraft.client.render.block.RenderType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class BlockFakeBarrier extends Block {
    //no actual use, only to render vanilla barrier model
    public BlockFakeBarrier() {
        super(Material.BARRIER, MapColor.AIR);
        this.setUnbreakable();
        this.setBlastResistance(6000001.0F);
        this.disableStats();
        this.isTranslucent = true;
    }

    public RenderType getRenderType(BlockState state) {
        return RenderType.MODEL;
    }

    public boolean isSolidRender(BlockState state) {
        return false;
    }


    public float getAmbientOcclusionLightLevel(BlockState state) {
        return 1.0F;
    }

    public void dropItems(World worldIn, BlockPos pos, BlockState state, float chance, int fortune) {
    }

    /**
     * Gets the render layer this block will render on. SOLID for solid blocks, CUTOUT or CUTOUT_MIPPED for on-off
     * transparency (glass, reeds), TRANSLUCENT for fully blended transparency (stained glass)
     */
    @Override
    public BlockLayer getRenderLayer() {
        return BlockLayer.TRANSLUCENT;
    }
}
