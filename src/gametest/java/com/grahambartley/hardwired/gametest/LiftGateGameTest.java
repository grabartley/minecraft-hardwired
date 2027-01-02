package com.grahambartley.hardwired.gametest;

import static com.grahambartley.hardwired.gametest.LiftGameSupport.*;
import static com.grahambartley.hardwired.gametest.LiftGameSupport.expectCells;
import static com.grahambartley.hardwired.gametest.LiftGameSupport.expectOneDropped;
import static com.grahambartley.hardwired.gametest.LiftGameSupport.placeByHand;

import com.grahambartley.hardwired.lift.LiftCarEntity;
import com.grahambartley.hardwired.lift.LiftCarWalls;
import com.grahambartley.hardwired.lift.LiftShaft;
import com.grahambartley.hardwired.registry.ModBlocks;
import com.grahambartley.shared.gametest.TestPlayers;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.MovementType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public class LiftGateGameTest implements FabricGameTest {

  @GameTest(templateName = SHAFT, batchId = BATCH, tickLimit = RIDE_TICK_LIMIT)
  public void aClosedGateOpensForNothingButTheCar(TestContext context) {
    build(context, FULL_CHARGE);
    ServerPlayerEntity rider = riderFrom(context, LOW);
    ServerPlayerEntity standing = TestPlayers.join(context, gate(MIDDLE).west(0));
    context.runAtTick(START_TICK, () -> openAt(context, rider, LOW));
    context.runAtTick(
        START_TICK + 2,
        () -> {
          context.setBlockState(gate(MIDDLE).north(), Blocks.REDSTONE_BLOCK);
          context.setBlockState(gate(MIDDLE).up().north(), Blocks.REDSTONE_BLOCK);
        });
    context.runAtTick(
        START_TICK + 6,
        () -> {
          context.assertFalse(isOpen(context, MIDDLE), "redstone opened a gate");
          BlockPos closed = context.getAbsolutePos(gate(MIDDLE));
          context.assertFalse(
              context
                  .getWorld()
                  .getBlockState(closed)
                  .getCollisionShape(context.getWorld(), closed)
                  .isEmpty(),
              "closed gate has collision");
          useGate(context, standing, MIDDLE);
          context.assertFalse(isOpen(context, MIDDLE), "a hand opened a gate");
          context.assertTrue(isOpen(context, LOW), "the car floor stays open");
        });
    context.runAtTick(
        START_TICK + 52,
        () -> {
          context.assertTrue(isOpen(context, MIDDLE), "the called car opens the gate");
          context.assertFalse(isOpen(context, LOW), "the left floor shut");
          TestPlayers.finish(context, rider, standing);
        });
  }

  @GameTest(templateName = SHAFT, batchId = BATCH, tickLimit = RIDE_TICK_LIMIT)
  public void breakingAGateDropsOneItem(TestContext context) {
    build(context, FULL_CHARGE);
    context.getWorld().breakBlock(context.getAbsolutePos(gate(MIDDLE).up()), true);
    context.runAtTick(
        2,
        () -> {
          context.expectBlock(Blocks.AIR, gate(MIDDLE));
          expectOneDropped(context, ModBlocks.LIFT_FLOOR);
          context.complete();
        });
  }

  @GameTest(templateName = SHAFT, batchId = BATCH, tickLimit = RIDE_TICK_LIMIT)
  public void theDialOnEveryGateFollowsTheCar(TestContext context) {
    build(context, FULL_CHARGE);
    ServerPlayerEntity rider = riderFrom(context, LOW);
    context.runAtTick(
        START_TICK,
        () -> {
          openAt(context, rider, LOW);
          choose(context, rider, LOW, HIGH);
        });
    context.runAtTick(
        START_TICK + TICKS_FOR_SIX_BLOCKS / 2 + 2,
        () -> {
          double reading = dialReading(context, MIDDLE);
          context.assertTrue(reading > 0.1 && reading < 0.9, "mid ride reads " + reading);
          context.assertTrue(
              reading == dialReading(context, LOW) && reading == dialReading(context, HIGH),
              "every gate reads the same");
        });
    context.runAtTick(
        START_TICK + SIX_BLOCK_RIDE_TICKS,
        () -> {
          context.assertTrue(dialReading(context, LOW) == 1, "the top floor reads full");
          context.assertEquals(3, dial(context, HIGH).dial().levels().size(), "three floors");
          TestPlayers.finish(context, rider);
        });
  }

  @GameTest(templateName = SHAFT, batchId = BATCH, tickLimit = RIDE_TICK_LIMIT)
  public void aWideGateOpensAndClosesAsOne(TestContext context) {
    build(context, FULL_CHARGE);
    growToLarge(context);
    placeWideGate(context, LOW);
    placeWideGate(context, HIGH);
    ServerPlayerEntity rider = riderFrom(context, LOW);
    context.runAtTick(
        START_TICK,
        () -> {
          openAt(context, rider, LOW);
          context.assertTrue(allOpen(context, LOW, true), "all four cells open");
          choose(context, rider, LOW, HIGH);
        });
    context.runAtTick(
        START_TICK + 3,
        () -> context.assertTrue(allOpen(context, LOW, false), "all four cells closed"));
    context.runAtTick(
        START_TICK + SIX_BLOCK_RIDE_TICKS,
        () -> {
          context.assertTrue(allOpen(context, HIGH, true), "the top gate opens whole");
          context.assertTrue(dialReading(context, HIGH) == 1, "the wide gate has a needle");
          TestPlayers.finish(context, rider);
        });
  }

  @GameTest(templateName = SHAFT, batchId = BATCH, tickLimit = RIDE_TICK_LIMIT)
  public void aWideGateDoesNotServeASmallLift(TestContext context) {
    build(context, FULL_CHARGE);
    placeWideGate(context, LOW);
    context.runAtTick(
        START_TICK,
        () -> {
          BlockPos absolute = context.getAbsolutePos(gate(LOW));
          context.assertTrue(
              LiftShaft.forGate(context.getWorld(), absolute).isEmpty(), "no Lift for it");
          context.complete();
        });
  }

  @GameTest(templateName = SHAFT, batchId = BATCH)
  public void aWideGateIsPlacedAndBrokenAsOneBlock(TestContext context) {
    BlockPos placed = new BlockPos(COLUMN_X, 1, 1);
    for (int x = -1; x <= 2; x++) {
      context.setBlockState(placed.down().east(x), Blocks.STONE);
    }
    placeByHand(context, ModBlocks.LARGE_LIFT_FLOOR, placed, placed.north());
    expectCells(context, ModBlocks.LARGE_LIFT_FLOOR, placed, 4);
    context.getWorld().breakBlock(context.getAbsolutePos(placed.up()), true);
    context.waitAndRun(
        2,
        () -> {
          expectCells(context, ModBlocks.LARGE_LIFT_FLOOR, placed, 0);
          expectOneDropped(context, ModBlocks.LARGE_LIFT_FLOOR);
          context.complete();
        });
  }

  @GameTest(templateName = SHAFT, batchId = BATCH, tickLimit = RIDE_TICK_LIMIT)
  public void aWalkerStopsAtTheWallsButPassesTheOpening(TestContext context) {
    build(context, FULL_CHARGE);
    ServerPlayerEntity rider = riderFrom(context, LOW);
    context.runAtTick(START_TICK, () -> openAt(context, rider, LOW));
    context.runAtTick(
        START_TICK + 2,
        () -> {
          Vec3d center = rider.getPos();
          for (Direction wall : List.of(Direction.EAST, Direction.NORTH, Direction.SOUTH)) {
            rider.setPosition(center);
            rider.move(MovementType.SELF, Vec3d.of(wall.getVector()));
            context.assertTrue(
                rider.getPos().distanceTo(center) < 0.25, wall + " wall let a walker through");
          }
          rider.setPosition(center);
          rider.move(MovementType.SELF, Vec3d.of(Direction.WEST.getVector()));
          context.assertTrue(
              rider.getPos().distanceTo(center) > 0.9, "the open side stopped a walker");
          TestPlayers.finish(context, rider);
        });
  }

  @GameTest(templateName = SHAFT, batchId = BATCH, tickLimit = RIDE_TICK_LIMIT)
  public void aParkedCarTurnsBackToItsGate(TestContext context) {
    build(context, FULL_CHARGE);
    ServerPlayerEntity rider = riderFrom(context, LOW);
    context.runAtTick(START_TICK, () -> openAt(context, rider, LOW));
    context.runAtTick(START_TICK + 2, () -> car(context).faceGate(Direction.NORTH));
    context.runAtTick(
        START_TICK + 42,
        () -> {
          context.assertTrue(
              LiftCarWalls.opening(car(context).quarterTurns()) == Direction.WEST,
              "the opening faces the gate again");
          TestPlayers.finish(context, rider);
        });
  }

  @GameTest(templateName = SHAFT, batchId = BATCH, tickLimit = RIDE_TICK_LIMIT)
  public void aRiderCanWalkInAMovingCarButNotOutOfIt(TestContext context) {
    build(context, FULL_CHARGE);
    ServerPlayerEntity rider = riderFrom(context, LOW);
    context.runAtTick(
        START_TICK,
        () -> {
          openAt(context, rider, LOW);
          choose(context, rider, LOW, HIGH);
        });
    context.runAtTick(
        START_TICK + 34,
        () -> {
          LiftCarEntity car = car(context);
          double floor = car.getY() + LiftCarEntity.PLATE;
          rider.setPosition(car.getX(), floor - 0.02, car.getZ());
          rider.move(MovementType.SELF, new Vec3d(0, 0, 0.1));
          context.assertTrue(
              rider.getZ() > car.getZ() + 0.09, "a sunk rider can still step: " + rider.getPos());
          rider.setPosition(car.getX(), floor, car.getZ());
          rider.move(MovementType.SELF, new Vec3d(-1, 0, 0));
          context.assertTrue(rider.getX() > car.getX() - 0.5, "the gate side is shut mid ride");
          TestPlayers.finish(context, rider);
        });
  }
}
