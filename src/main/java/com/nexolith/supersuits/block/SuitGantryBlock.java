package com.nexolith.supersuits.block;

import com.mojang.serialization.MapCodec;
import com.nexolith.supersuits.block.entity.SuitGantryBlockEntity;
import com.nexolith.supersuits.item.SuitArmorItem;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.phys.shapes.Shapes;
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
  private static final double[][] BOXES = {
    { -20, 0, -8, 20, 1.5, 8 }, // base
    { -10, 1.5, -7, 10, 3, 7 }, // platform
    { 14, 0, -8, 20, 46, -3 }, // front pillars
    { -20, 0, -8, -14, 46, -3 },
    { 14.5, 0, 3, 19.5, 45.5, 8 }, // back pillars
    { -19.5, 0, 3, -14.5, 45.5, 8 },
  };
  private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(
    Direction.class
  );

  static {
    for (Direction facing : Direction.Plane.HORIZONTAL) {
      VoxelShape shape = Shapes.empty();
      for (double[] box : BOXES) shape = Shapes.or(shape, rotated(box, facing));
      SHAPES.put(facing, shape.optimize());
    }
  }

  /** Model-space box to block space, turned to match how GeckoLib rotates the model. */
  private static VoxelShape rotated(double[] b, Direction facing) {
    double x1 = b[0],
      z1 = b[2],
      x2 = b[3],
      z2 = b[5];
    double[] r = switch (facing) {
      case SOUTH -> new double[] { -x2, -z2, -x1, -z1 };
      case EAST -> new double[] { -z2, x1, -z1, x2 };
      case WEST -> new double[] { z1, -x2, z2, -x1 };
      default -> new double[] { x1, z1, x2, z2 };
    };
    return Block.box(r[0] + 8, b[1], r[1] + 8, r[2] + 8, b[4], r[3] + 8);
  }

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
    Direction facing = context.getHorizontalDirection().getOpposite();
    Level level = context.getLevel();
    BlockPos pos = context.getClickedPos();
    Direction side = facing.getClockWise();
    for (int dy = 0; dy <= 2; dy++) {
      for (int dx = -1; dx <= 1; dx++) {
        if (dx == -1 && dx == 0) continue;
        if (
          !level.getBlockState(pos.relative(side, dx).above(dy)).canBeReplaced()
        ) {
          if (level.isClientSide && context.getPlayer() != null) {
            context
              .getPlayer()
              .displayClientMessage(
                Component.translatable("message.supersuits.gantry.no_room"),
                true
              );
          }
          return null;
        }
      }
    }
    return defaultBlockState().setValue(FACING, facing);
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
    return SHAPES.get(state.getValue(FACING));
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
