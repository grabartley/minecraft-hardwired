package com.grahambartley.hardwired.gametest;

import static com.grahambartley.hardwired.gametest.LiftGameSupport.*;
import static com.grahambartley.hardwired.gametest.LiftGameSupport.expectOneDropped;

import com.grahambartley.hardwired.block.ElectronicBlockEntity;
import com.grahambartley.hardwired.block.RedstoneCellBlockEntity;
import com.grahambartley.hardwired.config.BurnRates;
import com.grahambartley.hardwired.config.LiftSettings;
import com.grahambartley.hardwired.config.PowerRatings;
import com.grahambartley.hardwired.device.DeviceStatus;
import com.grahambartley.hardwired.lift.LiftCarEntity;
import com.grahambartley.hardwired.lift.LiftDial;
import com.grahambartley.hardwired.lift.LiftPhase;
import com.grahambartley.hardwired.lift.LiftRiders;
import com.grahambartley.hardwired.registry.ModBlocks;
import com.grahambartley.hardwired.registry.ModEntities;
import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestAdvancements;
import com.grahambartley.shared.gametest.TestPlayers;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.AfterBatch;
import net.minecraft.test.BeforeBatch;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

public class LiftGameTest implements FabricGameTest {

  @BeforeBatch(batchId = BATCH)
  public void strongCells(ServerWorld world) {
    TestSettings.use(world, LiftSettings.TICKS_PER_BLOCK, TEST_PACE);
    TestSettings.use(world, PowerRatings.CELL_RATING, STRONG_CELL);
  }

  @AfterBatch(batchId = BATCH)
  public void plainCells(ServerWorld world) {
    TestSettings.restore();
  }

  @GameTest(templateName = SHAFT, batchId = BATCH, tickLimit = RIDE_TICK_LIMIT)
  public void aRideEndsStandingInTheCarBehindAnOpenGate(TestContext context) {
    build(context, FULL_CHARGE);
    ServerPlayerEntity rider = riderFrom(context, LOW);
    context.runAtTick(
        START_TICK,
        () -> {
          openAt(context, rider, LOW);
          context.assertTrue(isOpen(context, LOW), "the car opens the gate it stands at");
          choose(context, rider, LOW, HIGH);
        });
    context.runAtTick(
        START_TICK + 2,
        () -> {
          context.assertTrue(riding(context, rider), "rider mounted");
          context.assertFalse(isOpen(context, LOW), "gate closed behind the car");
        });
    context.runAtTick(
        START_TICK + SIX_BLOCK_RIDE_TICKS,
        () -> {
          expectInCar(context, rider, HIGH, "rider");
          context.assertTrue(isOpen(context, HIGH), "arrival gate open");
          BlockPos open = context.getAbsolutePos(gate(HIGH));
          context.assertTrue(
              context
                  .getWorld()
                  .getBlockState(open)
                  .getCollisionShape(context.getWorld(), open)
                  .isEmpty(),
              "an open gate leaves the whole way clear");
          context.assertFalse(isOpen(context, MIDDLE), "passed gate shut");
          context.assertTrue(TestAdvancements.hasEarned(rider, GOING_UP), "Going Up earned");
          TestPlayers.finish(context, rider);
        });
  }

  @GameTest(templateName = SHAFT, batchId = BATCH, tickLimit = RIDE_TICK_LIMIT)
  public void theRiderStaysInTheCarWholeRide(TestContext context) {
    build(context, FULL_CHARGE);
    ServerPlayerEntity rider = riderFrom(context, LOW);
    context.runAtTick(
        START_TICK,
        () -> {
          openAt(context, rider, LOW);
          choose(context, rider, LOW, HIGH);
        });
    context.runAtEveryTick(
        () -> {
          long tick = context.getTick();
          if (tick > START_TICK + 2 && tick < START_TICK + TICKS_FOR_SIX_BLOCKS - 2) {
            rider.setSneaking(true);
            LiftCarEntity car = car(context);
            context.assertTrue(riding(context, rider), "dropped out at tick " + tick);
            context.assertFalse(rider.isInsideWall(), "in a wall at tick " + tick);
            context.assertTrue(
                Math.abs(rider.getY() - (car.getY() + LiftCarEntity.PLATE)) < 0.51,
                "rider is standing on the car");
          }
        });
    context.runAtTick(START_TICK + SIX_BLOCK_RIDE_TICKS, () -> TestPlayers.finish(context, rider));
  }

  @BeforeBatch(batchId = BURN_BATCH)
  public void burnFast(ServerWorld world) {
    TestSettings.use(world, LiftSettings.TICKS_PER_BLOCK, TEST_PACE);
    TestSettings.use(world, PowerRatings.CELL_RATING, STRONG_CELL);
    TestSettings.use(world, BurnRates.CELL_CHARGE_PER_LOAD_MINUTE, 6);
    TestSettings.use(world, BurnRates.SPARE_CHARGE_PER_LOAD_MINUTE, 6);
  }

  @AfterBatch(batchId = BURN_BATCH)
  public void restoreBurn(ServerWorld world) {
    TestSettings.restore();
  }

  @GameTest(templateName = SHAFT, batchId = BURN_BATCH, tickLimit = RIDE_TICK_LIMIT)
  public void aCellBurnsOnlyWhileTheLiftMoves(TestContext context) {
    RedstoneCellBlockEntity cell = build(context, FULL_CHARGE);
    ServerPlayerEntity rider = riderFrom(context, LOW);
    double[] afterRide = new double[1];
    context.runAtTick(
        START_TICK,
        () -> {
          openAt(context, rider, LOW);
          choose(context, rider, LOW, HIGH);
        });
    context.runAtTick(
        START_TICK + SIX_BLOCK_RIDE_TICKS + AFTER_RIDE_TICKS,
        () -> {
          afterRide[0] = cell.exactCharge();
          context.assertTrue(afterRide[0] < FULL_CHARGE, "a ride burns charge: " + afterRide[0]);
        });
    context.runAtTick(
        START_TICK + 2 * SIX_BLOCK_RIDE_TICKS,
        () -> {
          context.assertTrue(afterRide[0] == cell.exactCharge(), "a waiting lift is free");
          TestPlayers.finish(context, rider);
        });
  }

  @GameTest(templateName = SHAFT, batchId = BATCH, tickLimit = RIDE_TICK_LIMIT)
  public void callsFromOtherFloorsQueueWhileRiding(TestContext context) {
    build(context, FULL_CHARGE);
    ServerPlayerEntity rider = riderFrom(context, MIDDLE);
    ServerPlayerEntity caller = TestPlayers.join(context, gate(LOW));
    context.runAtTick(
        START_TICK,
        () -> {
          openAt(context, rider, MIDDLE);
          choose(context, rider, MIDDLE, HIGH);
        });
    context.runAtTick(START_TICK + 4, () -> useGate(context, caller, LOW));
    context.runAtTick(
        START_TICK + 46,
        () -> {
          expectInCar(context, rider, HIGH, "rider");
          context.assertTrue(
              car(context).run().restingAt(context.getAbsolutePos(gate(HIGH)).getY()),
              "car waits at the top");
        });
    context.runAtTick(
        START_TICK + 46 + 112,
        () -> {
          context.assertTrue(isOpen(context, LOW), "the queued call is answered");
          context.assertFalse(isOpen(context, HIGH), "the top gate shut behind it");
          TestPlayers.finish(context, rider, caller);
        });
  }

  @GameTest(templateName = SHAFT, batchId = BATCH, tickLimit = RIDE_TICK_LIMIT)
  public void twoRidersBothArriveSafely(TestContext context) {
    build(context, FULL_CHARGE);
    ServerPlayerEntity first = riderFrom(context, LOW);
    ServerPlayerEntity second = riderFrom(context, LOW);
    context.runAtTick(
        START_TICK,
        () -> {
          openAt(context, first, LOW);
          choose(context, first, LOW, MIDDLE);
        });
    context.runAtTick(
        START_TICK + 4,
        () -> {
          context.assertEquals(2, LiftRiders.aboard(car(context)).size(), "both aboard");
        });
    context.runAtTick(
        START_TICK + SIX_BLOCK_RIDE_TICKS,
        () -> {
          expectInCar(context, first, MIDDLE, "first");
          expectInCar(context, second, MIDDLE, "second");
          context.assertTrue(TestAdvancements.hasEarned(first, GOING_UP), "first earned it");
          context.assertTrue(TestAdvancements.hasEarned(second, GOING_UP), "second earned it");
          TestPlayers.finish(context, first, second);
        });
  }

  @GameTest(templateName = SHAFT, batchId = BATCH, tickLimit = RIDE_TICK_LIMIT)
  public void runningDryStopsThenLowersToTheFloorBelow(TestContext context) {
    RedstoneCellBlockEntity cell = build(context, FULL_CHARGE);
    ServerPlayerEntity rider = riderFrom(context, LOW);
    context.runAtTick(
        START_TICK,
        () -> {
          openAt(context, rider, LOW);
          choose(context, rider, LOW, HIGH);
        });
    context.runAtTick(START_TICK + 36, () -> cell.setCharge(0));
    context.runAtTick(
        START_TICK + 42,
        () -> {
          LiftCarEntity car = car(context);
          context.assertTrue(
              car.run().phase() == LiftPhase.STOPPED, "stopped: " + car.run().phase());
          context.assertTrue(
              car.run().stopReason() == DeviceStatus.OUT_OF_FUEL,
              "reason " + car.run().stopReason());
          context.assertTrue(riding(context, rider), "still riding while stopped");
          ElectronicBlockEntity head = context.getBlockEntity(HEAD);
          context.assertTrue(head.status() == DeviceStatus.OUT_OF_FUEL, "head shows why");
          context.assertTrue(
              ReceivedPackets.actionBarKeys(rider)
                  .contains(DeviceStatus.OUT_OF_FUEL.translationKey()),
              "the rider is told why");
        });
    context.runAtTick(
        START_TICK + 80,
        () -> {
          LiftCarEntity car = car(context);
          context.assertTrue(car.run().phase() == LiftPhase.LOWERING, "lowering");
          context.assertEquals(2 * TEST_PACE, car.run().trip().ticksPerBlock(), "at half speed");
        });
    context.runAtTick(
        START_TICK + 160,
        () -> {
          expectInCar(context, rider, MIDDLE, "rider");
          context.assertTrue(isOpen(context, MIDDLE), "gate opened at the floor below");
          context.assertEquals(0, cell.charge(), "lowering is free");
          context.assertFalse(
              TestAdvancements.hasEarned(rider, GOING_UP), "a failed ride earns nothing");
          TestPlayers.finish(context, rider);
        });
  }

  @GameTest(templateName = SHAFT, batchId = BATCH, tickLimit = RIDE_TICK_LIMIT)
  public void chargingAgainAnswersTheNextCall(TestContext context) {
    RedstoneCellBlockEntity cell = build(context, FULL_CHARGE);
    ServerPlayerEntity rider = riderFrom(context, LOW);
    context.runAtTick(
        START_TICK,
        () -> {
          openAt(context, rider, LOW);
          choose(context, rider, LOW, HIGH);
        });
    context.runAtTick(START_TICK + 36, () -> cell.setCharge(0));
    context.runAtTick(
        START_TICK + 160,
        () -> {
          expectInCar(context, rider, MIDDLE, "rider");
          cell.setCharge(FULL_CHARGE);
          rider.requestTeleport(
              context.getAbsolute(net.minecraft.util.math.Vec3d.ofBottomCenter(inCar(MIDDLE))).x,
              rider.getY(),
              context.getAbsolute(net.minecraft.util.math.Vec3d.ofBottomCenter(inCar(MIDDLE))).z);
        });
    context.runAtTick(START_TICK + 164, () -> choose(context, rider, MIDDLE, HIGH));
    context.runAtTick(
        START_TICK + 164 + SIX_BLOCK_RIDE_TICKS,
        () -> {
          expectInCar(context, rider, HIGH, "rider");
          TestPlayers.finish(context, rider);
        });
  }

  @GameTest(templateName = SHAFT, batchId = BATCH, tickLimit = RIDE_TICK_LIMIT)
  public void withNoFloorBelowRidersGetSlowFalling(TestContext context) {
    RedstoneCellBlockEntity cell = build(context, FULL_CHARGE);
    ServerPlayerEntity rider = riderFrom(context, MIDDLE);
    context.runAtTick(START_TICK + 20, () -> cell.setCharge(0));
    context.runAtTick(
        START_TICK,
        () -> {
          openAt(context, rider, MIDDLE);
          choose(context, rider, MIDDLE, HIGH);
        });
    context.runAtTick(
        START_TICK + 4,
        () -> {
          context.setBlockState(gate(LOW).up(), Blocks.AIR);
          context.setBlockState(gate(LOW), Blocks.AIR);
          context.setBlockState(gate(MIDDLE).up(), Blocks.AIR);
          context.setBlockState(gate(MIDDLE), Blocks.AIR);
        });
    context.runAtTick(
        START_TICK + 80,
        () -> {
          context.assertFalse(riding(context, rider), "rider let down");
          context.expectEntityHasEffect(rider, StatusEffects.SLOW_FALLING, 0);
          context.assertTrue(
              rider.getBlockX() == context.getAbsolutePos(HEAD).getX(),
              "the rider falls in the shaft and is not moved to a gate");
          TestPlayers.finish(context, rider);
        });
  }

  @GameTest(templateName = SHAFT, batchId = BATCH, tickLimit = RIDE_TICK_LIMIT)
  public void aBlockInTheShaftSendsTheCarBackToTheLastSafeFloor(TestContext context) {
    build(context, FULL_CHARGE);
    ServerPlayerEntity rider = riderFrom(context, LOW);
    context.runAtTick(
        START_TICK,
        () -> {
          openAt(context, rider, LOW);
          choose(context, rider, LOW, HIGH);
        });
    context.runAtTick(START_TICK + 28, () -> context.setBlockState(inCar(HIGH), Blocks.STONE));
    context.runAtTick(
        START_TICK + 80,
        () -> {
          expectInCar(context, rider, MIDDLE, "rider");
          context.assertTrue(isOpen(context, MIDDLE), "safe floor open");
          TestPlayers.finish(context, rider);
        });
  }

  @GameTest(templateName = SHAFT, batchId = BATCH, tickLimit = RIDE_TICK_LIMIT)
  public void aBlockedShaftRefusesTheRideBeforeItStarts(TestContext context) {
    build(context, FULL_CHARGE);
    ServerPlayerEntity rider = riderFrom(context, LOW);
    context.runAtTick(
        START_TICK,
        () -> {
          openAt(context, rider, LOW);
          context.setBlockState(inCar(MIDDLE), Blocks.STONE);
          choose(context, rider, LOW, HIGH);
        });
    context.runAtTick(
        START_TICK + 10,
        () -> {
          context.assertFalse(riding(context, rider), "no ride into a blocked shaft");
          context.assertTrue(isOpen(context, LOW), "gate stays open");
          ElectronicBlockEntity gate = context.getBlockEntity(gate(LOW));
          context.assertTrue(gate.status() == DeviceStatus.SHAFT_BLOCKED, "says why");
          TestPlayers.finish(context, rider);
        });
  }

  @GameTest(templateName = SHAFT, batchId = BATCH, tickLimit = RIDE_TICK_LIMIT)
  public void breakingTheLiftMidRideLeavesRidersSafeAndDropsOneItem(TestContext context) {
    build(context, FULL_CHARGE);
    ServerPlayerEntity rider = riderFrom(context, LOW);
    context.runAtTick(
        START_TICK,
        () -> {
          openAt(context, rider, LOW);
          choose(context, rider, LOW, HIGH);
        });
    context.runAtTick(
        START_TICK + 34, () -> context.getWorld().breakBlock(context.getAbsolutePos(HEAD), true));
    context.runAtTick(
        START_TICK + 38,
        () -> {
          context.assertFalse(riding(context, rider), "rider off the car");
          context.assertTrue(shaft(context).car().isEmpty(), "car removed");
          BlockPos spot = rider.getBlockPos();
          context.assertTrue(
              spot.equals(context.getAbsolutePos(gate(MIDDLE))), "at the nearest gate: " + spot);
          context.assertFalse(isOpen(context, MIDDLE), "no car, no open gate");
          context.assertTrue(
              dial(context, MIDDLE).dial().equals(LiftDial.NONE), "the dial goes back to rest");
          expectOneDropped(context, ModBlocks.LIFT);
          TestPlayers.finish(context, rider);
        });
  }

  @GameTest(templateName = SHAFT, batchId = BATCH, tickLimit = RIDE_TICK_LIMIT)
  public void aRiderWhoLeavesIsPlacedSafelyAndTheCarCarriesOn(TestContext context) {
    build(context, FULL_CHARGE);
    ServerPlayerEntity leaver = riderFrom(context, LOW);
    context.runAtTick(
        START_TICK,
        () -> {
          openAt(context, leaver, LOW);
          choose(context, leaver, LOW, HIGH);
        });
    context.runAtTick(
        START_TICK + 34,
        () -> {
          TestPlayers.leave(leaver);
          context.assertTrue(
              leaver.getBlockPos().equals(context.getAbsolutePos(gate(MIDDLE))),
              "saved at the nearest gate: " + leaver.getBlockPos());
          context.assertTrue(shaft(context).car().isPresent(), "the car survives its rider");
        });
    context.runAtTick(
        START_TICK + SIX_BLOCK_RIDE_TICKS,
        () -> {
          context.assertTrue(isOpen(context, HIGH), "the car finished its trip");
          context.complete();
        });
  }

  @GameTest(templateName = SHAFT, batchId = BATCH, tickLimit = RIDE_TICK_LIMIT)
  public void aSavedCarResumesItsTripAfterAChunkReload(TestContext context) {
    build(context, FULL_CHARGE);
    ServerPlayerEntity rider = riderFrom(context, LOW);
    context.runAtTick(
        START_TICK,
        () -> {
          openAt(context, rider, LOW);
          choose(context, rider, LOW, HIGH);
        });
    context.runAtTick(
        START_TICK + 24,
        () -> {
          LiftCarEntity saved = car(context);
          NbtCompound nbt = new NbtCompound();
          saved.writeNbt(nbt);
          saved.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK);
          LiftCarEntity loaded = ModEntities.LIFT_CAR.create(context.getWorld());
          loaded.readNbt(nbt);
          loaded.setUuid(UUID.randomUUID());
          context.getWorld().spawnEntity(loaded);
          context.assertTrue(loaded.run().phase() == LiftPhase.MOVING, "still moving");
        });
    context.runAtTick(
        START_TICK + SIX_BLOCK_RIDE_TICKS,
        () -> {
          LiftCarEntity car = car(context);
          context.assertTrue(
              car.run().restingAt(context.getAbsolutePos(gate(HIGH)).getY()), "resumed to the top");
          context.assertTrue(isOpen(context, HIGH), "gate opened on arrival");
          TestPlayers.finish(context, rider);
        });
  }

  @GameTest(templateName = SHAFT, batchId = BATCH, tickLimit = RIDE_TICK_LIMIT)
  public void aCarIsGroundForAPlayerStandingOnIt(TestContext context) {
    build(context, FULL_CHARGE);
    ServerPlayerEntity rider = riderFrom(context, MIDDLE);
    context.runAtTick(START_TICK, () -> openAt(context, rider, MIDDLE));
    context.runAtTick(
        START_TICK + 2,
        () -> {
          context.assertTrue(LiftCarEntity.holdsUp(rider), "stands on the plate");
          TestPlayers.finish(context, rider);
        });
  }

  @GameTest(templateName = SHAFT, batchId = BATCH, tickLimit = RIDE_TICK_LIMIT)
  public void withNoGatesLeftTheCarGoesAndRidersLand(TestContext context) {
    RedstoneCellBlockEntity cell = build(context, FULL_CHARGE);
    ServerPlayerEntity rider = riderFrom(context, LOW);
    context.runAtTick(
        START_TICK,
        () -> {
          openAt(context, rider, LOW);
          choose(context, rider, LOW, HIGH);
        });
    context.runAtTick(
        START_TICK + 20,
        () -> {
          for (int level : List.of(LOW, MIDDLE, HIGH)) {
            context.setBlockState(gate(level).up(), Blocks.AIR);
            context.setBlockState(gate(level), Blocks.AIR);
          }
          cell.setCharge(0);
        });
    context.runAtTick(
        START_TICK + 80,
        () -> {
          context.assertFalse(riding(context, rider), "rider let down");
          context.assertTrue(shaft(context).car().isEmpty(), "the car is gone");
          TestPlayers.finish(context, rider);
        });
  }
}
