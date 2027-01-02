package com.grahambartley.hardwired.radio;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.grahambartley.hardwired.MinecraftBootstrap;
import com.grahambartley.hardwired.MockVisitor;
import com.grahambartley.hardwired.block.BroadcastDeskBlockEntity;
import com.grahambartley.hardwired.network.DeskActionPayload;
import com.grahambartley.hardwired.registry.ModBlocks;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrap.class)
class DeskActionsTest {

  private static final BlockPos PANEL = new BlockPos(3, 64, 3);
  private static final int START = 100;

  private final MockVisitor visitor = new MockVisitor().atTick(START);
  private final BroadcastDeskBlockEntity desk = mock(BroadcastDeskBlockEntity.class);

  @BeforeEach
  void placeDesk() {
    when(desk.getPos()).thenReturn(PANEL);
    when(desk.mic()).thenReturn(new DeskMic());
    visitor.place(PANEL, ModBlocks.BROADCAST_DESK.getDefaultState(), desk);
  }

  private void act(int action) {
    DeskActions.act(visitor.player, new DeskActionPayload(PANEL, action, 0));
  }

  @Test
  void aPlayerInReachTogglesTheAir() {
    act(DeskAction.TOGGLE_AIR.ordinal());
    verify(desk).setWantsAir(true);
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(MockVisitor.Bar.class)
  void aBarredPlayerWorksNothing(MockVisitor.Bar bar) {
    visitor.barred(bar);
    assertFalse(DeskActions.mayWork(visitor.player, PANEL));
    act(DeskAction.TOGGLE_AIR.ordinal());
    verify(desk, never()).setWantsAir(anyBoolean());
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(DeskAction.class)
  void aDistantActionNeverReadsTheWorld(DeskAction action) {
    visitor.barred(MockVisitor.Bar.OUT_OF_REACH);
    act(action.ordinal());
    verifyNoInteractions(visitor.world);
  }

  @Test
  void anotherBlockIsNoDesk() {
    assertTrue(DeskActions.mayWork(visitor.player, PANEL));
    visitor.place(PANEL, Blocks.STONE.getDefaultState(), null);
    assertFalse(DeskActions.mayWork(visitor.player, PANEL));
  }

  @ParameterizedTest(name = "a second toggle {0} ticks later lands {1} in all")
  @CsvSource({"0,1", "3,1", "4,2"})
  void aSecondAirToggleTooSoonIsDropped(int gap, int landed) {
    act(DeskAction.TOGGLE_AIR.ordinal());
    visitor.atTick(START + gap);
    act(DeskAction.TOGGLE_AIR.ordinal());
    verify(desk, times(landed)).setWantsAir(true);
  }

  @ParameterizedTest(name = "action {0}")
  @ValueSource(ints = {-1, 9, 1000})
  void anUnknownActionNumberIsIgnored(int action) {
    act(action);
    verifyNoInteractions(desk, visitor.world);
  }
}
