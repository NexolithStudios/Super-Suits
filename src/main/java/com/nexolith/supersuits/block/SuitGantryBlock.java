package com.nexolith.supersuits.block;

import com.mojang.serialization.MapCodec;
import com.nexolith.supersuits.block.entity.SuitGantryBlockEntity;
import com.nexolith.supersuits.item.SuitArmorItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Holds a suit. Right-click with a suit piece to slot it in; sneak + empty hand to dock the suit
 * you're wearing (or take the pieces back); empty hand to step into a complete suit.
 */
public class SuitGantryBlock extends BaseEntityBlock {
  public static final MapCodec<SuitGantryBlock> CODEC = simpleCodec(
    SuitGantryBlock::new
  );
  public static final DirectionProperty FACING =
    BlockStateProperties.HORIZONTAL_FACING;
  private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 3, 16);

  public SuitGantryBlock(Properties properties) {
    super(properties);
    registerDefaultState(
      stateDefinition.any().setValue(FACING, Direction.NORTH)
    );
  }

  @Override
  protected MapCodec<? extends BaseEntityBlock> codec() {
    return CODEC;
  }

  @Override
  protected void createBlockStateDefinition(
    StateDefinition.Builder<Block, BlockState> builder
  ) {
    builder.add(FACING);
  }

  @Override
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return defaultBlockState().setValue(
      FACING,
      context.getHorizontalDirection().getOpposite()
    );
  }

  @Override
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
  }

  @Override
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
  }

  @Override
  protected VoxelShape getShape(
    BlockState state,
    BlockGetter level,
    BlockPos pos,
    CollisionContext context
  ) {
    return SHAPE;
  }

  @Override
  protected RenderShape getRenderShape(BlockState state) {
    return RenderShape.ENTITYBLOCK_ANIMATED;
  }

  @Override
  public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new SuitGantryBlockEntity(pos, state);
  }

  @Override
  protected ItemInteractionResult useItemOn(
    ItemStack stack,
    BlockState state,
    Level level,
    BlockPos pos,
    Player player,
    InteractionHand hand,
    BlockHitResult hit
  ) {
    if (
      !(stack.getItem() instanceof SuitArmorItem)
    ) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    if (level.isClientSide) return ItemInteractionResult.SUCCESS;
    if (
      level.getBlockEntity(pos) instanceof SuitGantryBlockEntity gantry &&
      player instanceof ServerPlayer serverPlayer
    ) {
      gantry.insertPiece(serverPlayer, stack);
    }
    return ItemInteractionResult.CONSUME;
  }

  @Override
  protected InteractionResult useWithoutItem(
    BlockState state,
    Level level,
    BlockPos pos,
    Player player,
    BlockHitResult hit
  ) {
    if (level.isClientSide) return InteractionResult.SUCCESS;
    if (
      level.getBlockEntity(pos) instanceof SuitGantryBlockEntity gantry &&
      player instanceof ServerPlayer serverPlayer
    ) {
      if (player.isShiftKeyDown()) {
        gantry.dockOrRetrieve(serverPlayer);
      } else {
        gantry.suitUp(serverPlayer);
      }
    }
    return InteractionResult.CONSUME;
  }

  @Override
  protected void onRemove(
    BlockState state,
    Level level,
    BlockPos pos,
    BlockState newState,
    boolean movedByPiston
  ) {
    if (
      !state.is(newState.getBlock()) &&
      level.getBlockEntity(pos) instanceof SuitGantryBlockEntity gantry
    ) {
      gantry.dropContents();
    }
    super.onRemove(state, level, pos, newState, movedByPiston);
  }
}
