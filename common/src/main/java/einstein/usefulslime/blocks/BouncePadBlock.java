package einstein.usefulslime.blocks;

import einstein.usefulslime.UsefulSlime;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;

import static net.minecraft.world.phys.shapes.Shapes.or;

public class BouncePadBlock extends Block implements SimpleWaterloggedBlock {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final IntegerProperty DIRECTION = IntegerProperty.create("direction", 0, 7);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    public static final VoxelShape BOTTOM = box(0, 0, 0, 16, 8, 16);
    public static final VoxelShape TOP = box(2, 8, 2, 14, 10, 14);
    public static final VoxelShape[] SHAPES = new VoxelShape[]{
            or(BOTTOM, TOP, box(6, 8, 1, 10, 11, 5)), // North
            or(BOTTOM, TOP, box(11, 8, 1, 15, 11, 5)), // North-east
            or(BOTTOM, TOP, box(11, 8, 6, 15, 11, 10)), // East
            or(BOTTOM, TOP, box(11, 8, 11, 15, 11, 15)), // South-east
            or(BOTTOM, TOP, box(6, 8, 11, 10, 11, 15)), // South
            or(BOTTOM, TOP, box(1, 8, 11, 5, 11, 15)), // South-west
            or(BOTTOM, TOP, box(1, 8, 6, 5, 11, 10)), // West
            or(BOTTOM, TOP, box(1, 8, 1, 5, 11, 5)), // North-west
    };

    public static final VoxelShape DOWN_SHAPE = Shapes.or(
            box(0, 0, 0, 16, 8, 16), // bottom
            box(2, 8, 2, 14, 10, 14) // top
    );
    public static final VoxelShape UP_SHAPE = Shapes.or(
            box(0, 8, 0, 16, 16, 16), // bottom
            box(2, 6, 2, 14, 8, 14) // top
    );
    public static final VoxelShape SIDE_STATE = Shapes.or(
            box(0, 0, 0, 16, 16, 8), // bottom
            box(2, 2, 8, 14, 14, 10) // top
    );
    public static final HashMap<Direction, VoxelShape[]> SHAPES2 = createShape();


    public static HashMap<Direction, VoxelShape[]> createShape() {
        var map = new HashMap<Direction, VoxelShape[]>();
        for (Direction dir : Direction.values()) {
            var array = new VoxelShape[8];
            for (int i = 0; i < DIRECTION.getPossibleValues().size(); i++) {
                array[i] = switch (dir) {
                    case UP -> SHAPES[i];
                    case DOWN -> UP_SHAPE;
                    default -> rotate(SIDE_STATE, dir.get2DDataValue());
                };
            }
            map.put(dir, array);
        }
        return map;
    }

    private static VoxelShape rotate(VoxelShape state, int times) {
        VoxelShape[] shapes = {state, Shapes.empty()};

        for (int i = 0; i < times; i++) {
            shapes[0].forAllBoxes((minX, minY, minZ, maxX, maxY, maxZ) ->
                    shapes[1] = Shapes.or(shapes[1], Shapes.box(
                            1 - maxZ, minY, minX,
                            1 - minZ, maxY, maxX
                    ))
            );
            shapes[0] = shapes[1];
            shapes[1] = Shapes.empty();
        }
        return shapes[0];
    }

    public BouncePadBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DIRECTION, 0).setValue(WATERLOGGED, false).setValue(FACING, Direction.SOUTH));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter getter, BlockPos pos, CollisionContext context) {
        return SHAPES2.get(state.getValue(FACING))[state.getValue(DIRECTION)];
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter getter, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        int i;
        Direction direction = context.getClickedFace();
        if (direction.getAxis().isHorizontal()) {
            Vec3 location = context.getClickLocation();
            BlockPos pos = context.getClickedPos();
            Vec3 relativePos = rotate(location.subtract(pos.getX(), pos.getY(), pos.getZ()), context.getClickedFace().get2DDataValue());
            double angle = (Mth.atan2(relativePos.y - 0.5, relativePos.x - 0.5) * Mth.RAD_TO_DEG) / 45;
            i = (int) (angle < 0 ? angle + 8 : angle);
        }
        else {
            i = Mth.floor(((180 + context.getRotation()) * 8 / 360) + 0.5F) & 7;
        }

        return defaultBlockState().setValue(FACING, direction).setValue(DIRECTION, i);
    }

    private static Vec3 rotate(Vec3 vec3, int times) {
        times = times % 4;
        if (times == 0) {
            return vec3;
        }

        for (int i = 0; i < times; ++i) {
            vec3 = new Vec3(vec3.z, vec3.y, 1 - vec3.x);
        }
        return vec3;
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DIRECTION, WATERLOGGED, FACING);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(DIRECTION, rotation.rotate(state.getValue(DIRECTION), 8));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(DIRECTION, mirror.mirror(state.getValue(DIRECTION), 8));
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        double moveX = 0;
        double moveZ = 0;
        double force = 0.25F;
        if (!entity.isCrouching()) {
            switch (state.getValue(DIRECTION)) {
                case 1 -> { // North-east
                    moveZ -= force;
                    moveX += force;
                }
                case 2 -> { // East
                    moveX += force;
                }
                case 3 -> { // South-east
                    moveZ += force;
                    moveX += force;
                }
                case 4 -> { // South
                    moveZ += force;
                }
                case 5 -> { // South-west
                    moveZ += force;
                    moveX -= force;
                }
                case 6 -> { // West
                    moveX -= force;
                }
                case 7 -> { // North-west
                    moveZ -= force;
                    moveX -= force;
                }
                default -> { // North
                    moveZ -= force;
                }
            }
            entity.push(moveX, 0.5F, moveZ);

            if (UsefulSlime.CONFIGS.bouncePadBounceSound) {
                level.playLocalSound(pos.getX() + 0.5F, pos.getY() + 0.5F, pos.getZ() + 0.5F,
                        soundType.getStepSound(), SoundSource.BLOCKS,
                        soundType.getVolume() / 2, soundType.getPitch() * 0.65F, false
                );
            }
        }

        if (entity instanceof ItemEntity) {
            ++entity.yOld;
            entity.push(moveX, 0.5F, moveZ);
        }
        entity.resetFallDistance();
    }
}
