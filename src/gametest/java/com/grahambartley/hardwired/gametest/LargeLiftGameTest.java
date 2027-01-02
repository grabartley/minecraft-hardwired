package com.grahambartley.hardwired.gametest;

import static com.grahambartley.hardwired.gametest.LiftGameSupport.*;
import static com.grahambartley.hardwired.gametest.LiftGameSupport.expectCells;
import static com.grahambartley.hardwired.gametest.LiftGameSupport.expectOneDropped;
import static com.grahambartley.hardwired.gametest.LiftGameSupport.placeByHand;

import com.grahambartley.hardwired.block.LargeLiftBlock;
import com.grahambartley.hardwired.block.LiftFloorBlock;
import com.grahambartley.hardwired.lift.LiftCarEntity;
import com.grahambartley.hardwired.lift.LiftCorner;
import com.grahambartley.hardwired.lift.LiftRiders;
import com.grahambartley.hardwired.lift.LiftShaft;
import com.grahambartley.hardwired.registry.ModBlocks;
import com.grahambartley.hardwired.registry.ModEntities;
import com.grahambartley.hardwired.wire.Hue;
import com.grahambartley.hardwired.wire.WireCell;
import com.grahambartley.hardwired.wire.WireEngine;
import com.grahambartley.hardwired.wire.WireFace;
import com.grahambartley.shared.gametest.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public class LargeLiftGameTest implements FabricGameTest {

  @GameTest(templateName = SHAFT, batchId = BATCH, tickLimit = RIDE_TICK_LIMIT)
  public void aLargeLiftCarriesRidersAcrossItsWholeFloor(TestContext context) {
    build(context, FULL_CHARGE);
    growToLarge(context);
    BlockPos farCell = LiftCorner.SOUTH_EAST.cell(inCar(LOW));
    ServerPlayerEntity near = riderFrom(context, LOW);
    ServerPlayerEntity far = riderAt(context, farCell);
    context.runAtTick(
        START_TICK,
        () -> {
          openAt(context, near, LOW);
          choose(context, near, LOW, HIGH);
        });
    context.runAtTick(
        START_TICK + 4,
        () -> {
          LiftCarEntity car = car(context);
          context.assertEquals(2, car.span(), "a large car");
          context.assertEquals(2, LiftRiders.aboard(car).size(), "both corners aboard");
          context.assertTrue(
              car.getType() == ModEntities.LARGE_LIFT_CAR, "the large car type: " + car.getType());
        });
    context.runAtTick(
        START_TICK + SIX_BLOCK_RIDE_TICKS,
        () -> {
          context.assertFalse(riding(context, near), "near rider set down");
          context.assertFalse(riding(context, far), "far rider set down");
          expectInCar(context, near, HIGH, "near rider");
          context.assertEquals(
              context.getAbsolutePos(LiftCorner.SOUTH_EAST.cell(inCar(HIGH))),
              far.getBlockPos(),
              "the far rider's cell");
          context.assertTrue(isOpen(context, HIGH), "the gate opens on to the large car");
          TestPlayers.finish(context, near, far);
        });
  }

  @GameTest(templateName = SHAFT, batchId = BATCH, tickLimit = RIDE_TICK_LIMIT)
  public void aBlockInAnyColumnRefusesALargeLift(TestContext context) {
    build(context, FULL_CHARGE);
    growToLarge(context);
    ServerPlayerEntity rider = riderFrom(context, LOW);
    context.runAtTick(
        START_TICK,
        () -> {
          openAt(context, rider, LOW);
          context.setBlockState(LiftCorner.SOUTH_EAST.cell(inCar(MIDDLE)), Blocks.STONE);
          choose(context, rider, LOW, HIGH);
        });
    context.runAtTick(
        START_TICK + 10,
        () -> {
          context.assertFalse(riding(context, rider), "no ride into a blocked column");
          TestPlayers.finish(context, rider);
        });
  }

  @GameTest(templateName = SHAFT, batchId = BATCH, tickLimit = RIDE_TICK_LIMIT)
  public void wireOnAnyLargeLiftCellServesItsGates(TestContext context) {
    build(context, FULL_CHARGE);
    growToLarge(context);
    WireEngine engine = WireEngine.of(context.getWorld());
    engine.cut(new WireCell(new WireFace(context.getAbsolutePos(HEAD), Direction.WEST), Hue.PLAIN));
    context.setBlockState(new BlockPos(GATE_X, HEAD_Y - 1, COLUMN_Z + 1), Blocks.STONE);
    wire(engine, new BlockPos(GATE_X, HEAD_Y - 1, COLUMN_Z + 1), Direction.UP, context);
    wire(engine, LiftCorner.SOUTH_WEST.cell(HEAD), Direction.WEST, context);
    ServerPlayerEntity rider = riderFrom(context, LOW);
    context.runAtTick(
        START_TICK,
        () -> {
          context.assertFalse(shaft(context).gates().isEmpty(), "gates found through a far cell");
          openAt(context, rider, LOW);
          context.assertTrue(isOpen(context, LOW), "the car opens the gate");
          choose(context, rider, LOW, HIGH);
        });
    context.runAtTick(
        START_TICK + 4,
        () -> {
          context.assertTrue(riding(context, rider), "powered through a far cell");
          TestPlayers.finish(context, rider);
        });
  }

  @GameTest(templateName = SHAFT, batchId = BATCH, tickLimit = RIDE_TICK_LIMIT)
  public void aGateMayFaceAnyColumnOfALargeLift(TestContext context) {
    build(context, FULL_CHARGE);
    growToLarge(context);
    BlockPos side = gate(HIGH).south();
    BlockState lower =
        ModBlocks.LIFT_FLOOR
            .getDefaultState()
            .with(LiftFloorBlock.FACING, Direction.EAST)
            .with(LiftFloorBlock.HALF, DoubleBlockHalf.LOWER);
    context.setBlockState(side.down(), Blocks.STONE);
    context.setBlockState(side, lower);
    context.setBlockState(side.up(), lower.with(LiftFloorBlock.HALF, DoubleBlockHalf.UPPER));
    WireEngine engine = WireEngine.of(context.getWorld());
    wire(engine, side.down(), Direction.UP, context);
    wire(engine, gate(HIGH).down(), Direction.UP, context);
    context.runAtTick(
        START_TICK,
        () -> {
          BlockPos absolute = context.getAbsolutePos(side);
          context.assertTrue(
              shaft(context).gates().contains(absolute), "the side gate is on the shaft");
          context.assertTrue(
              LiftShaft.forGate(context.getWorld(), absolute).isPresent(), "it finds the Lift");
          context.complete();
        });
  }

  @GameTest(templateName = SHAFT, batchId = BATCH)
  public void aLargeLiftIsPlacedAndBrokenAsOneBlock(TestContext context) {
    placeByHand(context, ModBlocks.LARGE_LIFT, HEAD, HEAD.north(2));
    expectCells(context, ModBlocks.LARGE_LIFT, HEAD, 4);
    context.assertTrue(
        context.getBlockState(HEAD).get(LargeLiftBlock.FACING) == Direction.NORTH,
        "the near row faces the player");
    context.assertTrue(
        context.getBlockState(HEAD.south()).get(LargeLiftBlock.FACING) == Direction.SOUTH,
        "the far row faces away");
    context.getWorld().breakBlock(context.getAbsolutePos(HEAD.south()), true);
    context.waitAndRun(
        2,
        () -> {
          expectCells(context, ModBlocks.LARGE_LIFT, HEAD, 0);
          expectOneDropped(context, ModBlocks.LARGE_LIFT);
          context.complete();
        });
  }
}
