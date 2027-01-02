package com.grahambartley.hardwired.gametest;

import com.grahambartley.hardwired.Hardwired;
import com.grahambartley.hardwired.block.FuelledSourceBlockEntity;
import com.grahambartley.hardwired.block.LargeLiftBlock;
import com.grahambartley.hardwired.block.LargeLiftFloorBlock;
import com.grahambartley.hardwired.block.LiftFloorBlock;
import com.grahambartley.hardwired.block.LiftFloorBlockEntity;
import com.grahambartley.hardwired.block.RedstoneCellBlockEntity;
import com.grahambartley.hardwired.lift.LiftActions;
import com.grahambartley.hardwired.lift.LiftCarEntity;
import com.grahambartley.hardwired.lift.LiftCorner;
import com.grahambartley.hardwired.lift.LiftDial;
import com.grahambartley.hardwired.lift.LiftShaft;
import com.grahambartley.hardwired.network.LiftChoosePayload;
import com.grahambartley.hardwired.registry.ModBlocks;
import com.grahambartley.hardwired.wire.Hue;
import com.grahambartley.hardwired.wire.WireCell;
import com.grahambartley.hardwired.wire.WireEngine;
import com.grahambartley.hardwired.wire.WireFace;
import com.grahambartley.shared.gametest.TestPlayerItems;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.TestContext;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

final class LiftGameSupport {

  private LiftGameSupport() {}

  static final String BURN_BATCH = "lift_burn";
  static final String BATCH = "lift";
  static final int STRONG_CELL = 64;
  static final int TEST_PACE = 6;

  static final String SHAFT = "hardwired:shaft";
  static final int FLOOR_Y = -1;
  static final int LOW = 0;
  static final int MIDDLE = 3;
  static final int HIGH = 6;
  static final int COLUMN_X = 3;
  static final int COLUMN_Z = 3;
  static final int GATE_X = 2;
  static final int PILLAR_X = 1;
  static final int HEAD_Y = 9;
  static final int FULL_CHARGE = 100;
  static final int START_TICK = 5;
  static final int TICKS_FOR_SIX_BLOCKS = 48;
  static final int SIX_BLOCK_RIDE_TICKS = 74;
  static final int AFTER_RIDE_TICKS = 25;
  static final int RIDE_TICK_LIMIT = 300;
  static final Identifier GOING_UP = Identifier.of(Hardwired.MOD_ID, "going_up");
  static final BlockPos CELL = new BlockPos(PILLAR_X, FLOOR_Y + 1, 2);
  static final BlockPos HEAD = new BlockPos(COLUMN_X, HEAD_Y, COLUMN_Z);

  static BlockPos gate(int level) {
    return new BlockPos(GATE_X, level, COLUMN_Z);
  }

  static BlockPos inCar(int level) {
    return new BlockPos(COLUMN_X, level, COLUMN_Z);
  }

  static void wire(WireEngine engine, BlockPos pos, Direction side, TestContext context) {
    engine.lay(new WireCell(new WireFace(context.getAbsolutePos(pos), side), Hue.PLAIN));
  }

  static void placeGate(TestContext context, int level) {
    BlockState lower =
        ModBlocks.LIFT_FLOOR
            .getDefaultState()
            .with(LiftFloorBlock.FACING, Direction.EAST)
            .with(LiftFloorBlock.HALF, DoubleBlockHalf.LOWER);
    context.setBlockState(gate(level), lower);
    context.setBlockState(gate(level).up(), lower.with(LiftFloorBlock.HALF, DoubleBlockHalf.UPPER));
  }

  static RedstoneCellBlockEntity build(TestContext context, int charge) {
    return (RedstoneCellBlockEntity) build(context, ModBlocks.REDSTONE_CELL, charge);
  }

  static FuelledSourceBlockEntity build(TestContext context, Block source, int charge) {
    for (int y = FLOOR_Y + 1; y <= HEAD_Y; y++) {
      context.setBlockState(new BlockPos(PILLAR_X, y, COLUMN_Z), Blocks.STONE);
    }
    context.setBlockState(gate(MIDDLE).down(), Blocks.STONE);
    context.setBlockState(gate(HIGH).down(), Blocks.STONE);
    context.setBlockState(new BlockPos(GATE_X, HEAD_Y - 1, COLUMN_Z), Blocks.STONE);
    placeGate(context, LOW);
    placeGate(context, MIDDLE);
    placeGate(context, HIGH);
    context.setBlockState(HEAD, ModBlocks.LIFT);
    context.setBlockState(CELL, source);
    WireEngine engine = WireEngine.of(context.getWorld());
    for (int y = FLOOR_Y + 1; y <= HEAD_Y; y++) {
      wire(engine, new BlockPos(PILLAR_X, y, COLUMN_Z), Direction.EAST, context);
    }
    wire(engine, new BlockPos(GATE_X, HEAD_Y - 1, COLUMN_Z), Direction.UP, context);
    wire(engine, HEAD, Direction.WEST, context);
    wire(engine, new BlockPos(GATE_X, FLOOR_Y, COLUMN_Z), Direction.UP, context);
    wire(engine, new BlockPos(GATE_X, FLOOR_Y, COLUMN_Z - 1), Direction.UP, context);
    wire(engine, new BlockPos(PILLAR_X, FLOOR_Y, COLUMN_Z - 1), Direction.UP, context);
    FuelledSourceBlockEntity fuelled = context.getBlockEntity(CELL);
    fuelled.setCharge(charge);
    return fuelled;
  }

  static void useGate(TestContext context, ServerPlayerEntity player, int level) {
    LiftActions.use(player, context.getAbsolutePos(gate(level)));
  }

  static void choose(TestContext context, ServerPlayerEntity player, int from, int to) {
    LiftActions.choose(
        player,
        new LiftChoosePayload(
            context.getAbsolutePos(gate(from)), context.getAbsolutePos(gate(to)).getY()));
  }

  static LiftShaft shaft(TestContext context) {
    return new LiftShaft(context.getWorld(), context.getAbsolutePos(HEAD));
  }

  static LiftCarEntity car(TestContext context) {
    return shaft(context).car().orElseThrow(() -> new AssertionError("no car"));
  }

  static boolean isOpen(TestContext context, int level) {
    return context.getBlockState(gate(level)).get(LiftFloorBlock.OPEN);
  }

  static void expectInCar(TestContext context, ServerPlayerEntity rider, int level, String name) {
    BlockPos spot = context.getAbsolutePos(inCar(level));
    context.assertTrue(rider.getBlockPos().equals(spot), name + " at " + rider.getBlockPos());
    context.assertTrue(
        MathHelper.approximatelyEquals(rider.getY(), spot.getY()), name + " feet " + rider.getY());
    context.assertFalse(rider.isInsideWall(), name + " in a wall");
  }

  static boolean riding(TestContext context, ServerPlayerEntity rider) {
    return shaft(context).car().filter(car -> car.run().sealed() && car.holds(rider)).isPresent();
  }

  static ServerPlayerEntity riderFrom(TestContext context, int level) {
    return riderAt(context, inCar(level));
  }

  static ServerPlayerEntity riderAt(TestContext context, BlockPos cell) {
    return TestPlayers.join(context, TestPlayerSpec.at(cell).withoutPlayerTick());
  }

  static void openAt(TestContext context, ServerPlayerEntity rider, int level) {
    useGate(context, rider, level);
  }

  static LiftFloorBlockEntity dial(TestContext context, int level) {
    return context.getBlockEntity(gate(level).up());
  }

  static double dialReading(TestContext context, int level) {
    LiftDial dial = dial(context, level).dial();
    return dial.reading(dial.levelAt(context.getWorld().getTime()));
  }

  static void growToLarge(TestContext context) {
    for (LiftCorner corner : LiftCorner.values()) {
      context.setBlockState(
          corner.cell(HEAD),
          ModBlocks.LARGE_LIFT.getDefaultState().with(LargeLiftBlock.CORNER, corner));
    }
    WireEngine.of(context.getWorld()).refresh(context.getAbsolutePos(HEAD));
  }

  static void placeWideGate(TestContext context, int level) {
    BlockState lower =
        ModBlocks.LARGE_LIFT_FLOOR
            .getDefaultState()
            .with(LiftFloorBlock.FACING, Direction.EAST)
            .with(LiftFloorBlock.HALF, DoubleBlockHalf.LOWER);
    BlockState upper = lower.with(LiftFloorBlock.HALF, DoubleBlockHalf.UPPER);
    context.setBlockState(gate(level).up(), Blocks.AIR);
    context.setBlockState(gate(level), Blocks.AIR);
    context.setBlockState(gate(level), lower);
    context.setBlockState(gate(level).up(), upper);
    context.setBlockState(gate(level).south(), lower.with(LargeLiftFloorBlock.SECOND, true));
    context.setBlockState(gate(level).south().up(), upper.with(LargeLiftFloorBlock.SECOND, true));
  }

  static boolean allOpen(TestContext context, int level, boolean open) {
    BlockPos first = gate(level);
    return List.of(first, first.up(), first.south(), first.south().up()).stream()
        .allMatch(cell -> context.getBlockState(cell).get(LiftFloorBlock.OPEN) == open);
  }

  static void placeByHand(TestContext context, Block block, BlockPos pos, BlockPos standing) {
    BlockPos absolute = context.getAbsolutePos(pos);
    ServerPlayerEntity player = TestPlayers.join(context, TestPlayerSpec.at(standing).creative());
    ItemStack stack = new ItemStack(block);
    TestPlayerItems.hold(player, stack);
    BlockHitResult hit =
        new BlockHitResult(Vec3d.ofCenter(absolute), Direction.UP, absolute, false);
    ActionResult result =
        ((BlockItem) stack.getItem())
            .place(new ItemPlacementContext(player, Hand.MAIN_HAND, stack, hit));
    context.assertTrue(result.isAccepted(), "placed: " + result);
    TestPlayers.leave(player);
  }

  static void expectCells(TestContext context, Block block, BlockPos placed, int expected) {
    int cells = 0;
    for (BlockPos cell : BlockPos.iterate(placed.add(-1, 0, -1), placed.add(1, 1, 1))) {
      if (context.getBlockState(cell).isOf(block)) {
        cells++;
      }
    }
    context.assertEquals(expected, cells, "cells of " + block);
  }

  static void expectOneDropped(TestContext context, Block block) {
    int dropped =
        context
            .getWorld()
            .getEntitiesByClass(ItemEntity.class, context.getTestBox(), item -> true)
            .stream()
            .filter(item -> item.getStack().isOf(block.asItem()))
            .mapToInt(item -> item.getStack().getCount())
            .sum();
    context.assertEquals(dropped, 1, "items dropped by " + block);
  }
}
