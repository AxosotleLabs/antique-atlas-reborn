package net.axolabs.antique_atlas_reborn.block;

import com.mojang.serialization.MapCodec;
import net.axolabs.antique_atlas_reborn.platform.Platform;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
//? if >=1.20.5 && <1.21.2 {
import net.minecraft.world.ItemInteractionResult;
//?}
//? if >=1.21.2 {
/*import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
*///?}
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Двухблочный стол как кровать: FOOT — где кликнули, HEAD — справа от FACING и хранит BlockEntity.
 */
public class MapTableBlock extends HorizontalDirectionalBlock implements EntityBlock {
    // кодек блока нужен с 1.20.3 до 26.3 (раньше его не было, в 26.3 убрали из Block)
    //? if >=1.20.3 && <26.3 {
    public static final MapCodec<MapTableBlock> CODEC = simpleCodec(MapTableBlock::new);
    //?}
    public static final EnumProperty<BedPart> PART = BlockStateProperties.BED_PART;
    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 12.0, 16.0);


    public MapTableBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(PART, BedPart.FOOT));
    }

    //? if >=1.20.3 && <26.3 {
    @Override
    public MapCodec<MapTableBlock> codec() {
        return CODEC;
    }
    //?}

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var facing = ctx.getHorizontalDirection();
        var other = ctx.getClickedPos().relative(facing.getClockWise());
        var level = ctx.getLevel();
        if (!level.getBlockState(other).canBeReplaced(ctx) || !level.getWorldBorder().isWithinBounds(other)) return null;
        return defaultBlockState().setValue(FACING, facing).setValue(PART, BedPart.FOOT);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide()) return;
        level.setBlock(otherPart(state, pos), state.setValue(PART, BedPart.HEAD), Block.UPDATE_ALL);
        level.updateNeighborsAt(pos, Blocks.AIR);
        state.updateNeighbourShapes(level, pos, Block.UPDATE_ALL);
    }

    // в 1.20.1 клик по блоку — один метод use, с 1.20.5 — useWithoutItem / useItemOn
    //? if <1.20.5 {
    /*@Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return open(level, headPos(state, pos), player) ? InteractionResult.sidedSuccess(level.isClientSide()) : InteractionResult.PASS;
    }
    *///?} else {
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        //? if >=1.21.2 {
        /*return open(level, headPos(state, pos), player) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        *///?} else {
        return open(level, headPos(state, pos), player) ? InteractionResult.sidedSuccess(level.isClientSide()) : InteractionResult.PASS;
        //?}
    }
    //?}

    //? if >=1.21.2 {
    /*@Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        return open(level, headPos(state, pos), player) ? InteractionResult.SUCCESS : InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
                                     BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        if (side != toOtherPart(state)) return super.updateShape(state, level, ticks, pos, side, neighborPos, neighbor, random);
        return neighbor.is(this) && neighbor.getValue(PART) != state.getValue(PART) ? state : Blocks.AIR.defaultBlockState();
    }
    *///?} elif >=1.20.5 {
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        return open(level, headPos(state, pos), player)
                ? ItemInteractionResult.sidedSuccess(level.isClientSide())
                : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    //?}

    // public: до 1.20.5 эти методы BlockBehaviour были public, а сузить доступ при переопределении нельзя
    //? if <1.21.2 {
    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (side != toOtherPart(state)) return super.updateShape(state, side, neighbor, level, pos, neighborPos);
        return neighbor.is(this) && neighbor.getValue(PART) != state.getValue(PART) ? state : Blocks.AIR.defaultBlockState();
    }
    //?}

    private static Direction toOtherPart(BlockState state) {
        var facing = state.getValue(FACING);
        return state.getValue(PART) == BedPart.FOOT ? facing.getClockWise() : facing.getCounterClockWise();
    }

    //? if >=1.20.2 {
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        breakCreativeHead(level, pos, state, player);
        return super.playerWillDestroy(level, pos, state, player);
    }
    //?} else {
    /*@Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        breakCreativeHead(level, pos, state, player);
        super.playerWillDestroy(level, pos, state, player);
    }
    *///?}

    private void breakCreativeHead(Level level, BlockPos pos, BlockState state, Player player) {
        // в креативе ломаем HEAD без дропа, иначе updateShape выкинет предмет
        if (!level.isClientSide() && player.isCreative() && state.getValue(PART) == BedPart.FOOT) {
            var other = otherPart(state, pos);
            var otherState = level.getBlockState(other);
            if (otherState.is(this) && otherState.getValue(PART) == BedPart.HEAD) {
                level.setBlock(other, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                level.levelEvent(player, 2001, other, Block.getId(otherState));
            }
        }
    }

    // с 1.21.5 содержимое выбрасывает сам MapTableBlockEntity.preRemoveSideEffects
    //? if <1.21.5 {
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock())) {
            var head = headPos(state, pos);
            if (level.getBlockEntity(head) instanceof MapTableBlockEntity table) table.dropAll(level, head);
        }
        super.onRemove(state, level, pos, newState, moving);
    }
    //?}

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == BedPart.HEAD ? new MapTableBlockEntity(pos, state) : null;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    private static boolean open(Level level, BlockPos head, Player player) {
        if (level.isClientSide()) return true;
        if (!(level.getBlockEntity(head) instanceof MapTableBlockEntity table)) return false;
        if (player instanceof ServerPlayer sp) Platform.openMenu(sp, table, head);
        return true;
    }

    private static BlockPos otherPart(BlockState state, BlockPos pos) {
        var facing = state.getValue(FACING);
        return pos.relative(state.getValue(PART) == BedPart.FOOT ? facing.getClockWise() : facing.getCounterClockWise());
    }

    private static BlockPos headPos(BlockState state, BlockPos pos) {
        return state.getValue(PART) == BedPart.HEAD ? pos : otherPart(state, pos);
    }
}
