package com.grahambartley.hardwired.lift;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.hardwired.device.DeviceStatus;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

class LiftRunTest {

  private static LiftRun reload(LiftRun run) {
    NbtCompound nbt = new NbtCompound();
    run.write(nbt);
    LiftRun loaded = new LiftRun();
    loaded.read(nbt);
    return loaded;
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(
      value = LiftPhase.class,
      names = {"MOVING", "LOWERING"})
  void aTripSurvivesASaveAtTheSamePlace(LiftPhase phase) {
    LiftRun run = new LiftRun();
    run.begin(new LiftTrip(0, 6, 6), phase);
    run.startBlock(2);
    for (int tick = 0; tick < 10; tick++) {
      run.advance();
    }
    run.addCall(3);
    run.rememberGates(List.of(new BlockPos(1, 2, 3)));
    LiftRun loaded = reload(run);
    assertEquals(phase, loaded.phase());
    assertEquals(run.trip(), loaded.trip());
    assertEquals(10, loaded.ticks());
    assertEquals(2, loaded.blocksStarted());
    assertEquals(run.level(), loaded.level());
    assertEquals(List.of(3), loaded.calls());
    assertEquals(run.knownGates(), loaded.knownGates());
  }

  @Test
  void aStopSurvivesASaveWithItsReasonAndClearsCalls() {
    LiftRun run = new LiftRun();
    run.addCall(9);
    run.stop(DeviceStatus.OUT_OF_FUEL, 2);
    LiftRun loaded = reload(run);
    assertEquals(LiftPhase.STOPPED, loaded.phase());
    assertEquals(DeviceStatus.OUT_OF_FUEL, loaded.stopReason());
    assertTrue(loaded.calls().isEmpty());
    assertTrue(loaded.pausing());
    assertTrue(loaded.pausing());
    assertFalse(loaded.pausing());
  }

  @Test
  void aSavedTravelPhaseWithNoTripRests() {
    NbtCompound nbt = new NbtCompound();
    nbt.putString("phase", "MOVING");
    LiftRun loaded = new LiftRun();
    loaded.read(nbt);
    assertEquals(LiftPhase.RESTING, loaded.phase());
    assertNull(loaded.trip());
  }

  @Test
  void aRestingCarIsAtOnlyItsOwnFloor() {
    LiftRun run = new LiftRun();
    run.rest(5, 0);
    assertTrue(run.restingAt(5));
    assertFalse(run.restingAt(4));
    run.begin(new LiftTrip(5, 6, 6), LiftPhase.MOVING);
    assertFalse(run.restingAt(5));
  }

  @Test
  void everyChangeOfTripIsANewSerialForClients() {
    LiftRun run = new LiftRun();
    int first = run.serial();
    run.begin(new LiftTrip(0, 1, 2), LiftPhase.MOVING);
    int second = run.serial();
    run.rest(1, 0);
    assertTrue(first < second && second < run.serial());
  }

  @Test
  void onlyAClearedPauseWithACallLeavesNow() {
    LiftRun run = new LiftRun();
    assertFalse(run.leavingNow());
    run.addCall(7);
    assertTrue(run.leavingNow());
    run.rest(0, 40);
    assertFalse(run.leavingNow());
    run.clearPause();
    assertTrue(run.leavingNow());
  }

  @Test
  void aDelayedGateFallsDueOnceAndSurvivesASave() {
    LiftRun run = new LiftRun();
    run.delayGate(2);
    assertTrue(run.holdingGate());
    LiftRun loaded = reload(run);
    assertTrue(loaded.holdingGate());
    assertFalse(loaded.gateDue());
    assertTrue(loaded.gateDue());
    assertFalse(loaded.holdingGate());
  }

  @Test
  void closingSealsTheCarUntilItRestsAndSurvivesASave() {
    LiftRun run = new LiftRun();
    assertFalse(run.sealed());
    run.beginClosing(3);
    assertTrue(run.sealed());
    assertTrue(run.pausing());
    assertTrue(reload(run).closing());
    run.rest(0, 0);
    assertFalse(run.sealed());
  }

  static Stream<Arguments> calls() {
    return Stream.of(
        Arguments.of(List.of(5, 2, 9), List.of(5, 2, 9)),
        Arguments.of(List.of(5, 5, 5), List.of(5)),
        Arguments.of(List.of(5, 2, 5, 2), List.of(5, 2)),
        Arguments.of(List.of(), List.of()));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("calls")
  void callsAreAnsweredInOrderOnceEach(List<Integer> calls, List<Integer> served) {
    LiftRun run = new LiftRun();
    calls.forEach(run::addCall);
    assertEquals(served, run.calls());
    served.forEach(floor -> assertEquals(floor, run.takeCall()));
    assertTrue(run.calls().isEmpty());
  }

  @Test
  void callsSurviveASaveInOrder() {
    LiftRun run = new LiftRun();
    run.addCall(3);
    run.addCall(1);
    assertEquals(List.of(3, 1), reload(run).calls());
  }

  @Test
  void aFullQueueRefusesMoreCalls() {
    LiftRun run = new LiftRun();
    for (int floor = 0; floor < LiftRun.MAX_CALLS; floor++) {
      assertTrue(run.addCall(floor));
    }
    assertFalse(run.addCall(LiftRun.MAX_CALLS));
  }

  @ParameterizedTest(name = "started {0} paid {1}")
  @CsvSource({"0,0,false", "1,0,true", "1,1,false", "4,3,true"})
  void aBlockIsOwedOnceWhenTheCarEntersIt(int started, int paid, boolean owes) {
    LiftRun run = new LiftRun();
    run.startBlock(paid);
    assertEquals(owes, run.owes(started));
  }

  @ParameterizedTest(name = "{0} stop {1} power {2}")
  @CsvSource({
    "MOVING,READY,OVERLOADED,RUNNING",
    "STOPPED,SHAFT_BLOCKED,READY,SHAFT_BLOCKED",
    "STOPPED,OUT_OF_FUEL,READY,OUT_OF_FUEL",
    "RESTING,READY,READY,READY",
    "RESTING,READY,NO_SOURCE,NO_SOURCE",
    "LOWERING,OUT_OF_FUEL,OVERLOADED,OVERLOADED"
  })
  void aStationaryLiftShowsWhetherItCouldRun(
      LiftPhase phase, DeviceStatus reason, DeviceStatus power, DeviceStatus shown) {
    LiftRun run = new LiftRun();
    run.stop(reason, 0);
    if (phase.travelling()) {
      run.begin(new LiftTrip(0, 1, 2), phase);
    } else if (phase == LiftPhase.RESTING) {
      run.rest(0, 0);
    }
    assertEquals(shown, run.demand(power));
  }
}
