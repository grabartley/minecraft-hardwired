package com.grahambartley.hardwired.lift;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.grahambartley.hardwired.MinecraftBootstrap;
import com.grahambartley.hardwired.MockVisitor;
import com.grahambartley.hardwired.network.LiftChoosePayload;
import com.grahambartley.hardwired.registry.ModBlocks;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

@ExtendWith(MinecraftBootstrap.class)
class LiftActionsTest {

  private static final BlockPos GATE = new BlockPos(3, 64, 3);

  private final MockVisitor visitor = new MockVisitor().atTick(100);

  @BeforeEach
  void placeGate() {
    visitor.place(GATE, ModBlocks.LIFT_FLOOR.getDefaultState(), null);
  }

  private void choose() {
    LiftActions.choose(visitor.player, new LiftChoosePayload(GATE, 80));
  }

  @Test
  void aChoiceInReachLooksForTheLift() {
    choose();
    verify(visitor.engine, atLeastOnce()).allOnNetwork(any(), any());
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(
      value = MockVisitor.Bar.class,
      names = {"OUT_OF_REACH", "SPECTATOR", "PROTECTED_GROUND"})
  void aBarredPlayersChoiceIsIgnored(MockVisitor.Bar bar) {
    visitor.barred(bar);
    choose();
    verify(visitor.world, never()).getBlockState(any());
    verify(visitor.engine, never()).allOnNetwork(any(), any());
  }
}
