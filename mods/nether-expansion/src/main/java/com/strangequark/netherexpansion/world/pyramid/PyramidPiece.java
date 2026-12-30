package com.strangequark.netherexpansion.world.pyramid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import static com.strangequark.netherexpansion.world.pyramid.PyramidLayout.CENTER;
import static com.strangequark.netherexpansion.world.pyramid.PyramidLayout.FLOOR_SPACING;
import static com.strangequark.netherexpansion.world.pyramid.PyramidLayout.HEIGHT;
import static com.strangequark.netherexpansion.world.pyramid.PyramidLayout.PORTAL_FRAME_HEIGHT;
import static com.strangequark.netherexpansion.world.pyramid.PyramidLayout.ROOM_HEIGHT;
import static com.strangequark.netherexpansion.world.pyramid.PyramidLayout.ROOM_RADIUS;
import static com.strangequark.netherexpansion.world.pyramid.PyramidLayout.ROOMS;
import static com.strangequark.netherexpansion.world.pyramid.PyramidLayout.WIDTH;

final class PyramidPiece extends StructurePiece {
    private static final BlockState OBSIDIAN = Blocks.OBSIDIAN.defaultBlockState();
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState STAIRS = Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState();
    private static final int UPDATE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private final long seed;
    private final PyramidLayout layout;

    PyramidPiece(int x, int y, int z, long seed) {
        super(ObsidianPyramid.PIECE, 0, new BoundingBox(x, y, z, x + WIDTH - 1, y + HEIGHT - 1, z + WIDTH - 1));
        this.seed = seed;
        layout = PyramidLayout.generate(seed);
    }

    PyramidPiece(CompoundTag tag) {
        super(ObsidianPyramid.PIECE, tag);
        seed = tag.getLongOr("LayoutSeed", 0L);
        layout = PyramidLayout.generate(seed);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putLong("LayoutSeed", seed);
    }

    @Override
    public BlockPos getLocatorPosition() {
        return new BlockPos(boundingBox.minX() + CENTER, boundingBox.maxY(), boundingBox.minZ() + CENTER);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox slice, ChunkPos chunk, BlockPos origin) {
        Section section = new Section(level, slice);
        section.shell();
        for (PyramidLayout.Floor floor : layout.floors()) {
            for (PyramidLayout.Room room : ROOMS) {
                section.room(room, floor.y());
            }
            for (PyramidLayout.Passage passage : floor.passages()) {
                section.passage(passage, floor.y());
            }
        }
        for (PyramidLayout.Floor floor : layout.floors()) {
            if (floor.staircase() != null) {
                section.staircase(floor.staircase(), floor.y());
            }
            if (floor.portal() != null) {
                section.portal(floor.portal(), floor.y());
            }
        }
        section.entranceShaft();
    }

    private final class Section {
        private final WorldGenLevel level;
        private final int minX;
        private final int minZ;
        private final int maxX;
        private final int maxZ;
        private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        Section(WorldGenLevel level, BoundingBox slice) {
            this.level = level;
            minX = Math.max(0, slice.minX() - boundingBox.minX());
            minZ = Math.max(0, slice.minZ() - boundingBox.minZ());
            maxX = Math.min(WIDTH - 1, slice.maxX() - boundingBox.minX());
            maxZ = Math.min(WIDTH - 1, slice.maxZ() - boundingBox.minZ());
        }

        void shell() {
            for (int z = minZ; z <= maxZ; z++) {
                for (int x = minX; x <= maxX; x++) {
                    int roof = PyramidLayout.roof(x, z);
                    for (int y = 0; y <= roof; y++) {
                        write(x, y, z, OBSIDIAN);
                    }
                }
            }
        }

        void room(PyramidLayout.Room room, int floor) {
            box(room.x() - ROOM_RADIUS, floor + 1, room.z() - ROOM_RADIUS,
                    room.x() + ROOM_RADIUS, floor + ROOM_HEIGHT, room.z() + ROOM_RADIUS, AIR);
        }

        void passage(PyramidLayout.Passage passage, int floor) {
            Direction direction = passage.direction();
            int dx = direction.getStepX();
            int dz = direction.getStepZ();
            int startX = passage.from().x() + (ROOM_RADIUS + 1) * dx;
            int startZ = passage.from().z() + (ROOM_RADIUS + 1) * dz;
            int endX = passage.to().x() - (ROOM_RADIUS + 1) * dx;
            int endZ = passage.to().z() - (ROOM_RADIUS + 1) * dz;
            int halfX = 2 * Math.abs(dz);
            int halfZ = 2 * Math.abs(dx);
            box(Math.min(startX, endX) - halfX, floor + 1, Math.min(startZ, endZ) - halfZ,
                    Math.max(startX, endX) + halfX, floor + 5, Math.max(startZ, endZ) + halfZ, AIR);
        }

        void staircase(PyramidLayout.Staircase staircase, int floor) {
            Direction direction = staircase.direction();
            Direction side = direction.getClockWise();
            int startX = staircase.room().x() + 5 * side.getStepX();
            int startZ = staircase.room().z() + 5 * side.getStepZ();
            int halfX = Math.abs(side.getStepX());
            int halfZ = Math.abs(side.getStepZ());
            BlockState step = STAIRS.setValue(StairBlock.FACING, direction);
            for (int rise = 1; rise <= FLOOR_SPACING; rise++) {
                int x = startX + (rise - 9) * direction.getStepX();
                int y = floor + rise;
                int z = startZ + (rise - 9) * direction.getStepZ();
                box(x - halfX, y - 1, z - halfZ, x + halfX, y - 1, z + halfZ, OBSIDIAN);
                box(x - halfX, y, z - halfZ, x + halfX, y, z + halfZ, step);
                box(x - halfX, y + 1, z - halfZ, x + halfX, y + 3, z + halfZ, AIR);
            }
        }

        void entranceShaft() {
            // The midpoint of the even-width pyramid lies between these two blocks on both axes.
            int first = CENTER - 1;
            int last = CENTER;
            box(first - 1, 1, first - 1, last + 1, HEIGHT - 1, last + 1, OBSIDIAN);
            box(first, 1, first, last, HEIGHT - 1, last, AIR);
            box(first, 0, first, last, 0, last, Blocks.SLIME_BLOCK.defaultBlockState());
            box(first, 1, last + 1, last, 3, last + 1, AIR);
        }

        void portal(PyramidLayout.Portal portal, int floor) {
            int x = portal.room().x();
            int z = portal.room().z();
            if (x + ROOM_RADIUS >= minX && x - ROOM_RADIUS <= maxX && z + ROOM_RADIUS >= minZ && z - ROOM_RADIUS <= maxZ) {
                new PortalChamber(portal, floor).build();
            }
        }

        private final class PortalChamber {
            private final PyramidLayout.Room room;
            private final int floor;
            private final Direction forward;
            private final Direction right;

            PortalChamber(PyramidLayout.Portal portal, int floor) {
                room = portal.room();
                this.floor = floor;
                forward = portal.entrance().getOpposite();
                right = forward.getClockWise();
            }

            void build() {
                BlockState bricks = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
                BlockState redBricks = Blocks.RED_NETHER_BRICKS.defaultBlockState();
                BlockState basalt = Blocks.POLISHED_BASALT.defaultBlockState();
                BlockState chiseled = Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState();
                BlockState lantern = Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
                BlockState grate = bars(true, true);
                BlockState window = bars(forward.getAxis() == Direction.Axis.Z, forward.getAxis() == Direction.Axis.X);

                fill(-3, 0, -9, 3, 0, 8, redBricks);
                fill(-2, 0, -9, 2, 0, 8, bricks);
                fill(-8, 1, 9, 8, 8, 9, bricks);
                fill(-4, 3, 9, 4, 7, 9, redBricks);
                for (int side : new int[]{-1, 1}) {
                    fill(side * 2, 4, 8, side * 2, 6, 8, Blocks.CRYING_OBSIDIAN.defaultBlockState());
                    int basin = side * 6;
                    fill(basin - 1, 1, -7, basin + 1, 1, 4, bricks);
                    fill(basin, 1, -6, basin, 1, 3, Blocks.LAVA.defaultBlockState());
                    fill(basin, 2, -6, basin, 2, 3, grate);
                    fill(side * 9, 2, 1, side * 9, 5, 5, redBricks);
                    fill(side * 8, 2, 1, side * 8, 5, 5, window);
                    for (int depth : new int[]{-7, 0, 7}) {
                        fill(side * 8, 1, depth, side * 8, 1, depth, chiseled);
                        fill(side * 8, 2, depth, side * 8, 6, depth, basalt);
                        fill(side * 8, 7, depth, side * 8, 7, depth, chiseled);
                        Direction inward = side < 0 ? right : right.getOpposite();
                        fill(side * 7, 7, depth, side * 7, 7, depth,
                                STAIRS.setValue(StairBlock.FACING, inward.getOpposite()).setValue(StairBlock.HALF, Half.TOP));
                    }
                }
                for (int depth : new int[]{-7, 0, 7}) {
                    fill(-8, 8, depth, 8, 8, depth, bricks);
                    fill(0, 7, depth, 0, 7, depth, lantern);
                }

                fill(-3, 1, 1, 3, 2, 8, bricks);
                fill(-3, 2, 1, 3, 2, 1, chiseled);
                BlockState stairs = STAIRS.setValue(StairBlock.FACING, forward);
                fill(-2, 1, -1, 2, 1, -1, stairs);
                fill(-2, 1, 0, 2, 1, 0, bricks);
                fill(-2, 2, 0, 2, 2, 0, stairs);

                frame(-1, 2, 1, 2, forward);
                frame(-1, 6, 1, 6, forward.getOpposite());
                frame(-2, 3, -2, 5, right);
                frame(2, 3, 2, 5, right.getOpposite());
            }

            private BlockState bars(boolean northSouth, boolean eastWest) {
                return Blocks.IRON_BARS.defaultBlockState()
                        .setValue(CrossCollisionBlock.NORTH, northSouth).setValue(CrossCollisionBlock.SOUTH, northSouth)
                        .setValue(CrossCollisionBlock.EAST, eastWest).setValue(CrossCollisionBlock.WEST, eastWest);
            }

            private void frame(int left, int near, int right, int far, Direction facing) {
                fill(left, PORTAL_FRAME_HEIGHT, near, right, PORTAL_FRAME_HEIGHT, far,
                        Blocks.END_PORTAL_FRAME.defaultBlockState().setValue(EndPortalFrameBlock.FACING, facing));
            }

            private void fill(int left, int bottom, int near, int rightEdge, int top, int far, BlockState state) {
                int x1 = room.x() + right.getStepX() * left + forward.getStepX() * near;
                int z1 = room.z() + right.getStepZ() * left + forward.getStepZ() * near;
                int x2 = room.x() + right.getStepX() * rightEdge + forward.getStepX() * far;
                int z2 = room.z() + right.getStepZ() * rightEdge + forward.getStepZ() * far;
                box(Math.min(x1, x2), floor + bottom, Math.min(z1, z2),
                        Math.max(x1, x2), floor + top, Math.max(z1, z2), state);
            }
        }

        private void box(int x1, int y1, int z1, int x2, int y2, int z2, BlockState state) {
            for (int z = Math.max(z1, minZ); z <= Math.min(z2, maxZ); z++) {
                for (int x = Math.max(x1, minX); x <= Math.min(x2, maxX); x++) {
                    for (int y = y1; y <= y2; y++) {
                        write(x, y, z, state);
                    }
                }
            }
        }

        private void write(int x, int y, int z, BlockState state) {
            pos.set(boundingBox.minX() + x, boundingBox.minY() + y, boundingBox.minZ() + z);
            level.setBlock(pos, state, UPDATE_FLAGS);
        }
    }
}
