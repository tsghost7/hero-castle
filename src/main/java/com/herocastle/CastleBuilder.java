package com.herocastle;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.LadderBlock;
import net.minecraft.block.LanternBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * Builds "Castle Dawnspire" centred on the origin block.
 * +z is south (the gate side), +x is east. dy = 0 is the ground level you stand at.
 */
public final class CastleBuilder {
    private static final BlockState AIR = Blocks.AIR.getDefaultState();
    private static final BlockState BRICK = Blocks.STONE_BRICKS.getDefaultState();
    private static final BlockState MOSSY = Blocks.MOSSY_STONE_BRICKS.getDefaultState();
    private static final BlockState CRACKED = Blocks.CRACKED_STONE_BRICKS.getDefaultState();

    private final ServerWorld w;
    private final int ox, oy, oz;
    private final Random rnd = new Random(42);

    public CastleBuilder(ServerWorld world, BlockPos origin) {
        this.w = world;
        this.ox = origin.getX();
        this.oy = origin.getY();
        this.oz = origin.getZ();
    }

    private BlockPos pos(int dx, int dy, int dz) {
        return new BlockPos(ox + dx, oy + dy, oz + dz);
    }

    private void set(int dx, int dy, int dz, BlockState s) {
        w.setBlockState(pos(dx, dy, dz), s, Block.NOTIFY_LISTENERS);
    }

    /** Placement that also updates neighbours, so panes and bars connect. */
    private void setConnected(int dx, int dy, int dz, BlockState s) {
        w.setBlockState(pos(dx, dy, dz), s);
    }

    private void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
        for (int x = x1; x <= x2; x++) {
            for (int y = y1; y <= y2; y++) {
                for (int z = z1; z <= z2; z++) {
                    set(x, y, z, s);
                }
            }
        }
    }

    private BlockState brick() {
        int r = rnd.nextInt(10);
        return r < 6 ? BRICK : (r < 8 ? MOSSY : CRACKED);
    }

    public void build() {
        clearAndGround();
        moat();
        walls();
        gate();
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                tower(13 * sx, 13 * sz, sx);
            }
        }
        keep();
        courtyard();
    }

    private void clearAndGround() {
        fill(-18, 0, -18, 18, 22, 18, AIR);
        fill(-18, -4, -18, 18, -2, 18, Blocks.DIRT.getDefaultState());
        fill(-18, -1, -18, 18, -1, 18, Blocks.GRASS_BLOCK.getDefaultState());
        fill(-15, -4, -15, 15, -1, 15, BRICK);
        fill(-13, -1, -13, 13, -1, 13, Blocks.GRASS_BLOCK.getDefaultState());
    }

    private void moat() {
        BlockState water = Blocks.WATER.getDefaultState();
        for (int dx = -18; dx <= 18; dx++) {
            for (int dz = -18; dz <= 18; dz++) {
                int m = Math.max(Math.abs(dx), Math.abs(dz));
                if (m >= 16) {
                    fill(dx, -3, dz, dx, -1, dz, water);
                }
            }
        }
        // Drawbridge on the south side.
        fill(-1, -1, 16, 1, -1, 18, Blocks.OAK_PLANKS.getDefaultState());
    }

    private void walls() {
        for (int dx = -15; dx <= 15; dx++) {
            for (int dz = -15; dz <= 15; dz++) {
                int m = Math.max(Math.abs(dx), Math.abs(dz));
                if (m >= 14) {
                    for (int dy = 0; dy <= 6; dy++) {
                        set(dx, dy, dz, brick());
                    }
                    if (m == 15 && ((dx + dz) & 1) == 0) {
                        set(dx, 7, dz, brick());
                    }
                }
            }
        }
    }

    private void gate() {
        fill(-1, 0, 14, 1, 3, 15, AIR);
        for (int dx = -1; dx <= 1; dx++) {
            setConnected(dx, 4, 15, Blocks.IRON_BARS.getDefaultState());
        }
        BlockState lantern = Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, true);
        set(-1, 3, 14, lantern);
        set(1, 3, 14, lantern);
    }

    private void tower(int cx, int cz, int sx) {
        for (int dx = cx - 2; dx <= cx + 2; dx++) {
            for (int dz = cz - 2; dz <= cz + 2; dz++) {
                for (int dy = 0; dy <= 11; dy++) {
                    set(dx, dy, dz, brick());
                }
                boolean ring = Math.abs(dx - cx) == 2 || Math.abs(dz - cz) == 2;
                if (ring && ((dx + dz) & 1) == 0) {
                    set(dx, 12, dz, brick());
                }
            }
        }
        fill(cx - 1, 0, cz - 1, cx + 1, 10, cz + 1, AIR);
        fill(cx - 1, -1, cz - 1, cx + 1, -1, cz + 1, BRICK);
        // Door on the courtyard-facing side.
        int doorX = sx > 0 ? cx - 2 : cx + 2;
        set(doorX, 0, cz, AIR);
        set(doorX, 1, cz, AIR);
        // Ladder to the roof.
        BlockState ladder = Blocks.LADDER.getDefaultState().with(LadderBlock.FACING, sx > 0 ? Direction.WEST : Direction.EAST);
        int lx = cx + sx;
        for (int dy = 0; dy <= 11; dy++) {
            set(lx, dy, cz, ladder);
        }
        set(cx - sx, 0, cz - Integer.signum(cz), Blocks.LANTERN.getDefaultState());
    }

    private void keep() {
        BlockState planks = Blocks.SPRUCE_PLANKS.getDefaultState();
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                boolean edge = Math.abs(dx) == 6 || Math.abs(dz) == 6;
                for (int dy = 0; dy <= 12; dy++) {
                    set(dx, dy, dz, edge ? brick() : AIR);
                }
                set(dx, 13, dz, brick());
                set(dx, -1, dz, edge ? BRICK : Blocks.POLISHED_ANDESITE.getDefaultState());
                if (edge && ((dx + dz) & 1) == 0) {
                    set(dx, 14, dz, brick());
                }
                if (!edge) {
                    set(dx, 7, dz, planks);
                }
            }
        }
        // Main doors (south).
        fill(-1, 0, 6, 1, 3, 6, AIR);
        // Windows.
        BlockState pane = Blocks.GLASS_PANE.getDefaultState();
        for (int dy : new int[] {3, 4, 9, 10}) {
            for (int d : new int[] {-3, 0, 3}) {
                setConnected(-6, dy, d, pane);
                setConnected(6, dy, d, pane);
                setConnected(d, dy, -6, pane);
                if (dy >= 9) {
                    setConnected(d, dy, 6, pane);
                }
            }
        }
        // Ladder to the upper floor and roof.
        BlockState ladder = Blocks.LADDER.getDefaultState().with(LadderBlock.FACING, Direction.EAST);
        for (int dy = 0; dy <= 13; dy++) {
            set(-5, dy, 4, ladder);
        }

        // Throne room.
        BlockState carpet = Blocks.RED_CARPET.getDefaultState();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -2; dz <= 5; dz++) {
                set(dx, 0, dz, carpet);
            }
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -5; dz <= -3; dz++) {
                set(dx, 0, dz, Blocks.QUARTZ_SLAB.getDefaultState());
            }
        }
        set(0, 0, -4, Blocks.QUARTZ_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.NORTH));
        for (int dy = 0; dy <= 2; dy++) {
            set(0, dy, -5, Blocks.GOLD_BLOCK.getDefaultState());
        }
        BlockState lantern = Blocks.LANTERN.getDefaultState();
        set(-5, 0, -5, lantern);
        set(5, 0, -5, lantern);
        set(5, 0, 5, lantern);
        set(-5, 0, 5, lantern);

        // Upper floor: library, workbench and a treasure chest.
        for (int dx = -4; dx <= 5; dx++) {
            set(dx, 8, -5, Blocks.BOOKSHELF.getDefaultState());
            set(dx, 9, -5, Blocks.BOOKSHELF.getDefaultState());
        }
        set(-3, 8, 4, Blocks.CRAFTING_TABLE.getDefaultState());
        set(5, 8, 5, lantern);
        set(-5, 8, 5, lantern);
        set(4, 8, 4, Blocks.CHEST.getDefaultState().with(ChestBlock.FACING, Direction.WEST));
        BlockEntity be = w.getBlockEntity(pos(4, 8, 4));
        if (be instanceof ChestBlockEntity chest) {
            chest.setStack(0, new ItemStack(Items.GOLDEN_APPLE, 8));
            chest.setStack(1, new ItemStack(Items.DIAMOND, 5));
            chest.setStack(2, new ItemStack(Items.COOKED_BEEF, 32));
            chest.setStack(3, new ItemStack(Items.ENDER_PEARL, 8));
        }
    }

    private boolean isAir(int dx, int dy, int dz) {
        return w.getBlockState(pos(dx, dy, dz)).isAir();
    }

    private void courtyard() {
        // Stone path from the gate to the keep doors.
        fill(-1, -1, 7, 1, -1, 15, BRICK);
        BlockState torch = Blocks.TORCH.getDefaultState();
        for (int z = 8; z <= 14; z += 3) {
            set(-2, 0, z, torch);
            set(2, 0, z, torch);
        }

        // Well.
        for (int dx = -9; dx <= -7; dx++) {
            for (int dz = 8; dz <= 10; dz++) {
                set(dx, 0, dz, Blocks.COBBLESTONE.getDefaultState());
            }
        }
        set(-8, 0, 9, AIR);
        set(-8, -1, 9, Blocks.WATER.getDefaultState());

        // Forge (east).
        set(10, 0, 3, Blocks.ANVIL.getDefaultState());
        set(11, 0, 3, Blocks.BLAST_FURNACE.getDefaultState());

        // Market (west).
        set(-11, 0, -1, Blocks.BARREL.getDefaultState());
        set(-11, 0, 1, Blocks.BARREL.getDefaultState());
        set(-12, 0, 0, Blocks.HAY_BLOCK.getDefaultState());

        // A few flowers.
        BlockState[] flowers = {
            Blocks.POPPY.getDefaultState(),
            Blocks.DANDELION.getDefaultState(),
            Blocks.CORNFLOWER.getDefaultState()
        };
        for (int dx = -13; dx <= 13; dx++) {
            for (int dz = -13; dz <= 13; dz++) {
                if (Math.abs(dx) <= 7 && Math.abs(dz) <= 7) continue;
                if (Math.abs(dx) >= 11 && Math.abs(dz) >= 11) continue;
                if (Math.abs(dx) <= 2 && dz >= 7) continue;
                if (dx >= 8 && dx <= 12 && dz >= 2 && dz <= 6) continue;
                if (dx <= -9 && Math.abs(dz) <= 2) continue;
                if (rnd.nextInt(100) < 4 && isAir(dx, 0, dz)) {
                    set(dx, 0, dz, flowers[rnd.nextInt(flowers.length)]);
                }
            }
        }
    }
}
