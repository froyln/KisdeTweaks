package xyz.kisde.kisdetweaks.util;

import net.minecraft.block.AirBlock;
import net.minecraft.block.Block;
import net.minecraft.block.SnowLayerBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;
import java.util.ArrayList;
import java.util.List;
import malilib.config.value.BlackWhiteList;
import malilib.util.restriction.UsageRestriction;

public class BlockBlackListHelper {
    //perimeter wall helper
    private static final List<Block> periWall = new ArrayList<>();

    //disable block hit
    private static final UsageRestriction<Block> blockHitRestriction = new UsageRestriction<>();

    public static boolean checkTopBlockBlackListed(BlockPos pos) {
        ClientWorld world = Minecraft.getInstance().world;

        BlockPos topPos = findHighestNonAirBlockPos(pos, world);
        Block topBlock = world.getBlockState(topPos).getBlock();

        return topBlock instanceof SnowLayerBlock ? periWall.contains(world.getBlockState(topPos.offset(Direction.DOWN)).getBlock()) : periWall.contains(topBlock);
    }

    public static boolean checkBlackListed(BlockPos pos) {
        ClientWorld world = Minecraft.getInstance().world;

        boolean flag = true;

        try {
            flag = !blockHitRestriction.isAllowed(world.getBlockState(pos).getBlock());
        } catch (Exception e) {
            e.printStackTrace();
        }

        return flag;
    }

    public static BlockPos findHighestNonAirBlockPos(BlockPos pos, World world) {

        WorldChunk chunk = world.getChunk(pos);
        BlockPos pos1;

        for (pos1 = new BlockPos(pos.getX(), chunk.getHighestSectionOffset() + 16, pos.getZ()); pos1.getY() >= 0; pos1 = pos1.down())
        {
            if (!(chunk.getBlockState(pos1).getBlock() instanceof AirBlock)) {
                break;
            }
        }

        return pos1;
    }

    public static void updateBlockHitRestriction(BlackWhiteList<Block> list) {
        blockHitRestriction.setListContents(list);
    }

    public static void updatePeriWallHelper(List<Block> list) {
        periWall.clear();
        periWall.addAll(list);
    }
}
