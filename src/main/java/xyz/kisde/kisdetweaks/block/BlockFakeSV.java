package xyz.kisde.kisdetweaks.block;

import net.minecraft.block.Block;
import net.minecraft.block.FaceShape;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.client.render.block.RenderType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.WorldView;
import javax.annotation.Nullable;

public class BlockFakeSV extends Block {
    //no actual use, only to render vanilla structure void model
    public BlockFakeSV() {
        super(Material.STRUCTURE_VOID, MapColor.AIR);
    }

    private static final Box STRUCTURE_VOID_AABB = new Box(0.3125D, 0.3125D, 0.3125D, 0.6875D, 0.6875D, 0.6875D);

    public RenderType getRenderType(BlockState state) {
        return RenderType.MODEL;
    }

    @Nullable
    public Box getCollisionShape(BlockState blockState, WorldView worldIn, BlockPos pos) {
        return EMPTY_BLOCK_SHAPE;
    }

    public Box getShape(BlockState state, WorldView source, BlockPos pos) {
        return STRUCTURE_VOID_AABB;
    }

    public boolean isSolidRender(BlockState state) {
        return false;
    }

    public boolean isCube(BlockState state) {
        return false;
    }

    public float getAmbientOcclusionLightLevel(BlockState state) {
        return 1.0F;
    }

    public FaceShape getFaceShape(WorldView worldIn, BlockState state, BlockPos pos, Direction face) {
        return FaceShape.UNDEFINED;
    }
}
