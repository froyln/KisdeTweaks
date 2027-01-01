package xyz.kisde.kisdetweaks.util;

import net.minecraft.block.Blocks;
import net.minecraft.block.PistonBaseBlock;
import net.minecraft.block.piston.PistonMoveBehavior;
import net.minecraft.block.piston.PistonMoveStructureResolver;
import net.minecraft.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.text.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import xyz.kisde.kisdetweaks.config.Configs;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

public final class PistonPreview {
    private static final List<Display> DISPLAYS = new ArrayList<>();

    private PistonPreview() { }

    public static boolean handleRightClick(ClientWorld world, BlockPos pos, PlayerEntity player) {
        if (!Configs.Generic.PISTORDER_ENABLED.getBooleanValue() || player.isSneaking() || !player.getItemInMainHand().isEmpty()) return false;
        BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof PistonBaseBlock)) return false;
        boolean sticky = state.getBlock() == Blocks.STICKY_PISTON;
        boolean extended = state.get(PistonBaseBlock.EXTENDED);
        if (extended && !sticky) return false;

        Display display = find(world, pos);
        if (display == null) {
            DISPLAYS.add(new Display(world, pos, state));
        } else if (!display.indirect && display.canUseIndirectMode()) {
            display.indirect = true;
            display.refresh();
        } else {
            DISPLAYS.remove(display);
        }
        return true;
    }

    public static void clear() { DISPLAYS.clear(); }

    public static void render(float partialTicks) {
        if (!Configs.Generic.PISTORDER_ENABLED.getBooleanValue()) { clear(); return; }
        Minecraft mc = Minecraft.getInstance();
        if (mc.world == null || mc.player == null) { clear(); return; }
        EntityRenderDispatcher renderer = mc.getEntityRenderDispatcher();
        Iterator<Display> iterator = DISPLAYS.iterator();
        while (iterator.hasNext()) {
            Display display = iterator.next();
            if (display.world != mc.world || !display.world.getBlockState(display.pos).equals(display.state)) {
                iterator.remove();
                continue;
            }
            display.refresh();
            display.draw(mc, renderer, partialTicks);
        }
    }

    private static Display find(ClientWorld world, BlockPos pos) {
        for (Display display : DISPLAYS) if (display.world == world && display.pos.equals(pos)) return display;
        return null;
    }

    private static final class Display {
        private final ClientWorld world;
        private final BlockPos pos;
        private final BlockState state;
        private final Direction facing;
        private final boolean sticky;
        private final boolean extending;
        private final List<BlockPos> moved = new ArrayList<>();
        private final List<BlockPos> destroyed = new ArrayList<>();
        private boolean indirect;
        private boolean canMove;
        private BlockPos immovable;

        private Display(ClientWorld world, BlockPos pos, BlockState state) {
            this.world = world;
            this.pos = pos.immutable();
            this.state = state;
            this.facing = state.get(PistonBaseBlock.FACING);
            this.sticky = state.getBlock() == Blocks.STICKY_PISTON;
            this.extending = !state.get(PistonBaseBlock.EXTENDED);
            refresh();
        }

        private boolean canUseIndirectMode() {
            return world.isAir(pos.offset(facing)) && !world.isAir(pos.offset(facing, 2));
        }

        private void refresh() {
            BlockPos simulatedPiston = pos;
            boolean simulatedExtending = extending;
            if (indirect && !sticky) {
                simulatedPiston = pos.offset(facing);
                simulatedExtending = true;
            }
            PistonMoveStructureResolver helper = new PistonMoveStructureResolver(world, simulatedPiston, facing, simulatedExtending);
            canMove = helper.resolve();
            moved.clear();
            moved.addAll(helper.getToMove());
            Collections.reverse(moved);
            destroyed.clear();
            destroyed.addAll(helper.getToBreak());
            Collections.reverse(destroyed);
            immovable = null;
            if (!canMove && moved.size() < 12) {
                Direction moveDirection = simulatedExtending ? facing : facing.getOpposite();
                BlockPos candidate = simulatedExtending
                        ? simulatedPiston.offset(facing, moved.size() + 1)
                        : simulatedPiston.offset(facing, 2).offset(moveDirection, moved.size());
                BlockState candidateState = world.getBlockState(candidate);
                if (!candidateState.getMaterial().isReplaceable()
                        && candidateState.getPistonMoveBehavior() != PistonMoveBehavior.DESTROY
                        && !PistonBaseBlock.canMoveBlock(candidateState, world, candidate, moveDirection, false, moveDirection)) {
                    immovable = candidate;
                }
            }
        }

        private void draw(Minecraft mc, EntityRenderDispatcher renderer, float partialTicks) {
            if (mc.player.getSquaredDistanceTo(pos) > 64.0D * 64.0D) return;
            String mode = indirect ? " (Indirect)" : "";
            String action = (extending ? "Push" : "Retract") + mode + " "
                    + (canMove ? Formatting.GREEN + "√" : Formatting.RED + "×");
            drawLabel(mc, renderer, pos, 0.55D, action, partialTicks);
            drawLabel(mc, renderer, pos, 0.35D, Formatting.GOLD + "Blocks: " + Formatting.WHITE + moved.size(), partialTicks);
            for (int i = 0; i < moved.size(); i++) {
                drawLabel(mc, renderer, moved.get(i), 0.5D, Formatting.AQUA.toString() + (i + 1), partialTicks);
            }
            for (int i = 0; i < destroyed.size(); i++) {
                drawLabel(mc, renderer, destroyed.get(i), 0.5D, Formatting.RED.toString() + (i + 1), partialTicks);
            }
            if (immovable != null) drawLabel(mc, renderer, immovable, 0.5D, Formatting.DARK_RED + "×", partialTicks);
        }
    }

    private static void drawLabel(Minecraft mc, EntityRenderDispatcher renderer, BlockPos pos, double yOffset, String text, float partialTicks) {
        double x = pos.getX() + 0.5D - renderer.cameraX;
        double y = pos.getY() + yOffset - renderer.cameraY;
        double z = pos.getZ() + 0.5D - renderer.cameraZ;
        if (x * x + y * y + z * z > 64.0D * 64.0D) return;
        GameRenderer.renderNameTag(mc.textRenderer, text, (float)x, (float)y, (float)z, 0,
                renderer.cameraYaw, renderer.cameraPitch, mc.options.perspective == 2, false);
    }
}
