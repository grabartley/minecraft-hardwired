package com.grahambartley.hardwired.lift;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.grahambartley.hardwired.MinecraftBootstrap;
import com.grahambartley.hardwired.MockVisitor;
import com.grahambartley.hardwired.network.LiftChoosePayload;
import com.grahambartley.hardwired.registry.ModBlocks;
import java.util.List;
import java.util.Optional;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.MockedStatic;

@ExtendWith(MinecraftBootstrap.class)
class LiftActionsTest {

  private static final BlockPos GATE = new BlockPos(3, 64, 3);
  private static final int UPPER_FLOOR = 80;
  private static final int START = 100;

  private final MockVisitor visitor = new MockVisitor().atTick(START);
  private final LiftDriver driver = mock(LiftDriver.class);
  private final LiftShaft shaft = mock(LiftShaft.class);

  @BeforeEach
  void parkACarAtTheGate() {
    LiftRun run = new LiftRun();
    run.rest(GATE.getY(), 0);
    LiftCarEntity car = mock(LiftCarEntity.class);
    when(car.run()).thenReturn(run);
    when(car.driver(visitor.world)).thenReturn(driver);
    when(shaft.car()).thenReturn(Optional.of(car));
    visitor.place(GATE, ModBlocks.LIFT_FLOOR.getDefaultState(), null);
  }

  private void choose(int level) {
    try (MockedStatic<LiftShaft> shafts = mockStatic(LiftShaft.class)) {
      shafts.when(() -> LiftShaft.forGate(visitor.world, GATE)).thenReturn(Optional.of(shaft));
      shafts
          .when(() -> LiftShaft.levels(shaft.gates()))
          .thenReturn(List.of(GATE.getY(), UPPER_FLOOR));
      LiftActions.choose(visitor.player, new LiftChoosePayload(GATE, level));
    }
  }

  @ParameterizedTest(name = "level {0}: {1} rides")
  @CsvSource({"80,1", "81,0"})
  void aChoiceInReachSendsTheCarOnlyToAFloorItServes(int level, int rides) {
    choose(level);
    verify(driver, times(rides)).goNow(level);
  }

  @ParameterizedTest(name = "a second choice {0} ticks later: {1} rides in all")
  @CsvSource({"0,1", "4,1", "5,2"})
  void aSecondChoiceTooSoonIsDropped(int gap, int rides) {
    choose(UPPER_FLOOR);
    visitor.atTick(START + gap);
    choose(UPPER_FLOOR);
    verify(driver, times(rides)).goNow(UPPER_FLOOR);
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(
      value = MockVisitor.Bar.class,
      names = {"OUT_OF_REACH", "SPECTATOR", "PROTECTED_GROUND"})
  void aBarredPlayersChoiceIsIgnored(MockVisitor.Bar bar) {
    visitor.barred(bar);
    choose(UPPER_FLOOR);
    verify(driver, never()).goNow(anyInt());
  }

  @Test
  void anotherBlockIsNoGate() {
    visitor.place(GATE, Blocks.STONE.getDefaultState(), null);
    choose(UPPER_FLOOR);
    verify(driver, never()).goNow(anyInt());
  }
}
