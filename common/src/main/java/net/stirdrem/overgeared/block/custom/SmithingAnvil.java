package net.stirdrem.overgeared.block.custom;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.stirdrem.overgeared.AnvilTier;
import net.stirdrem.overgeared.block.entity.ModBlockEntities;
import net.stirdrem.overgeared.block.entity.SmithingAnvilBlockEntity;
import net.stirdrem.overgeared.config.ServerConfig;
import org.jetbrains.annotations.Nullable;

/**
 * The smithing anvil of a configured {@link AnvilTier}; one block is registered per tier. Everything that differs
 * between tiers comes from the tier file, except the block's shape, which follows its model.
 */
public class SmithingAnvil extends AbstractSmithingAnvil {

    /** A block shape for each horizontal axis. */
    public record Shape(VoxelShape x, VoxelShape z) {
    }

    /** The metal anvil shape. */
    public static final Shape ANVIL_SHAPE = new Shape(
            Shapes.or(Block.box(0, 9, 3, 16, 16, 13), Block.box(1, 0, 3, 15, 3, 13), Block.box(4, 0, 4, 12, 3, 12),
                    Block.box(3, 3, 5, 13, 4, 11), Block.box(4, 4, 6, 12, 9, 10)),
            Shapes.or(Block.box(3, 9, 0, 13, 16, 16), Block.box(3, 0, 1, 13, 3, 15), Block.box(4, 0, 4, 12, 3, 12),
                    Block.box(5, 3, 3, 11, 4, 13), Block.box(6, 4, 4, 10, 9, 12)));

    /** The stone block anvil shape. */
    public static final Shape STONE_SHAPE = stoneShape();

    private final Shape shape;

    public SmithingAnvil(AnvilTier tier, Properties properties, Shape shape) {
        super(tier, properties);
        this.shape = shape;
    }

    private static Shape stoneShape() {
        VoxelShape top = Block.box(2, 2, 0, 14, 16, 16);
        VoxelShape base = Block.box(1, 0, 0, 15, 2, 16);
        return new Shape(
                Shapes.or(rotateShape(Direction.NORTH, Direction.EAST, top), rotateShape(Direction.NORTH, Direction.EAST, base)),
                Shapes.or(top, base));
    }

    public static VoxelShape rotateShape(Direction from, Direction to, VoxelShape shape) {
        VoxelShape[] buffer = new VoxelShape[]{shape, Shapes.empty()};
        int times = (to.get2DDataValue() - from.get2DDataValue() + 4) % 4;
        for (int i = 0; i < times; i++) {
            buffer[0].forAllBoxes((minX, minY, minZ, maxX, maxY, maxZ) ->
                    buffer[1] = Shapes.or(buffer[1], Shapes.create(1 - maxZ, minY, minX, 1 - minZ, maxY, maxX)));
            buffer[0] = buffer[1];
            buffer[1] = Shapes.empty();
        }
        return buffer[0];
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return null;
    }

    @Override
    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        Direction direction = pState.getValue(FACING);
        return direction.getAxis() == Direction.Axis.X ? shape.x() : shape.z();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext pContext) {
        return this.defaultBlockState().setValue(FACING, pContext.getHorizontalDirection().getClockWise());
    }

    @Override
    public BlockState rotate(BlockState pState, Rotation pRotation) {
        return pState.setValue(FACING, pRotation.rotate(pState.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        Rotation rotation = mirror.getRotation(state.getValue(FACING));
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> pBuilder) {
        pBuilder.add(FACING);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pPos, BlockState pState) {
        return new SmithingAnvilBlockEntity(pPos, pState);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level pLevel, BlockState pState, BlockEntityType<T> pBlockEntityType) {
        if (pLevel.isClientSide || pBlockEntityType != ModBlockEntities.smithingAnvilTypeFor(this)) {
            return null;
        }
        return (level, pos, state, blockEntity) -> {
            if (blockEntity instanceof SmithingAnvilBlockEntity anvil) {
                anvil.tick(level, pos, state);
            }
        };
    }

    @Override
    public void onLand(Level level, BlockPos pos, BlockState fallingState, BlockState hitState, FallingBlockEntity fallingBlock) {
        Block fallBlock = tier.fallBlock();
        if (fallBlock == null) {
            super.onLand(level, pos, fallingState, hitState, fallingBlock);
            return;
        }
        if (!level.isClientSide) {
            level.levelEvent(2001, pos, Block.getId(fallingState)); // break particles of the anvil
            level.setBlockAndUpdate(pos, fallBlock.defaultBlockState());
            level.playSound(null, pos, fallBlock.defaultBlockState().getSoundType().getBreakSound(),
                    SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }

    @Override
    public void onBrokenAfterFall(Level level, BlockPos pos, FallingBlockEntity fallingBlock) {
        Block fallBlock = tier.fallBlock();
        if (fallBlock == null || level.isClientSide) {
            return;
        }
        level.levelEvent(2001, pos, Block.getId(fallingBlock.getBlockState())); // break particles
        Block.popResource(level, pos, new ItemStack(fallBlock));
        level.playSound(null, pos, fallBlock.defaultBlockState().getSoundType().getBreakSound(),
                SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    public TagKey<Item> hammerTag() {
        if (ServerConfig.ENABLE_TIERED_HAMMERS.get()) {
            return tier.hammerTag();
        }
        return super.hammerTag();
    }
}
