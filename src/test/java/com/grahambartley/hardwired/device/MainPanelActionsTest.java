package com.grahambartley.hardwired.device;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import com.grahambartley.hardwired.MinecraftBootstrap;
import com.grahambartley.hardwired.MockVisitor;
import com.grahambartley.hardwired.block.MainPanelBlockEntity;
import com.grahambartley.hardwired.network.MainPanelActionPayload;
import com.grahambartley.hardwired.network.MainPanelViewPayload;
import com.grahambartley.hardwired.registry.ModBlocks;
import com.grahambartley.hardwired.wire.Hue;
import com.grahambartley.hardwired.wire.LampLook;
import com.grahambartley.hardwired.wire.WireCell;
import com.grahambartley.hardwired.wire.WireFace;
import java.util.List;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class MainPanelActionsTest {

  private static final UUID PLAYER = new UUID(0, 1);
  private static final long START = 100;

  @ParameterizedTest(name = "{0} after a refresh")
  @EnumSource(
      value = PanelAction.class,
      names = {"TOGGLE", "SET_LOOK"})
  void aRefreshNeverHoldsBackARealAction(PanelAction action) {
    MainPanelActions.Rates rates = new MainPanelActions.Rates();
    assertTrue(rates.allow(PLAYER, PanelAction.REFRESH, START));
    assertTrue(rates.allow(PLAYER, action, START));
  }

  @ParameterizedTest(name = "{0} then {1} after {2} ticks: {3}")
  @CsvSource({
    "TOGGLE,TOGGLE,1,false",
    "TOGGLE,SET_LOOK,1,false",
    "TOGGLE,TOGGLE,2,true",
    "REFRESH,REFRESH,9,false",
    "REFRESH,REFRESH,10,true",
    "TOGGLE,REFRESH,0,true"
  })
  void eachKindIsSpacedOutOnItsOwn(
      PanelAction first, PanelAction second, long gap, boolean allowed) {
    MainPanelActions.Rates rates = new MainPanelActions.Rates();
    assertTrue(rates.allow(PLAYER, first, START));
    assertEquals(allowed, rates.allow(PLAYER, second, START + gap));
  }

  @ParameterizedTest(name = "open again after {0} ticks: {1}")
  @CsvSource({"0,false", "4,false", "5,true"})
  void opensAreSpacedOut(long gap, boolean allowed) {
    MainPanelActions.Rates rates = new MainPanelActions.Rates();
    assertTrue(rates.allowOpen(PLAYER, START));
    assertEquals(allowed, rates.allowOpen(PLAYER, START + gap));
  }

  @ParameterizedTest(name = "{0} right after an open")
  @EnumSource(PanelAction.class)
  void openingHoldsNothingBack(PanelAction action) {
    MainPanelActions.Rates rates = new MainPanelActions.Rates();
    assertTrue(rates.allowOpen(PLAYER, START));
    assertTrue(rates.allow(PLAYER, action, START));
  }

  @ParameterizedTest(name = "forgetting clears {0}")
  @ValueSource(strings = {"open", "refresh", "action"})
  void forgettingAPlayerClearsEveryRate(String kind) {
    MainPanelActions.Rates rates = new MainPanelActions.Rates();
    rates.allowOpen(PLAYER, START);
    rates.allow(PLAYER, PanelAction.REFRESH, START);
    rates.allow(PLAYER, PanelAction.TOGGLE, START);
    rates.forget(PLAYER);
    assertTrue(
        switch (kind) {
          case "open" -> rates.allowOpen(PLAYER, START);
          case "refresh" -> rates.allow(PLAYER, PanelAction.REFRESH, START);
          default -> rates.allow(PLAYER, PanelAction.TOGGLE, START);
        });
  }

  @Nested
  @ExtendWith(MinecraftBootstrap.class)
  class AtThePanel {

    private static final BlockPos PANEL = new BlockPos(0, 64, 0);
    private static final BlockPos SWITCH = new BlockPos(1, 64, 0);
    private static final BlockPos STRAY = new BlockPos(9, 64, 9);
    private static final PanelRow SWITCH_ROW =
        new PanelRow(SWITCH, PanelKind.SWITCH, false, Hue.PLAIN, 0, 0, false);

    private final MockVisitor visitor = new MockVisitor().atTick(100);
    private final MainPanelBlockEntity panel = mock(MainPanelBlockEntity.class);
    private final Block device =
        mock(Block.class, withSettings().extraInterfaces(PanelDevice.class));

    @BeforeEach
    void wireTheSwitchToThePanel() {
      visitor.place(PANEL, ModBlocks.MAIN_PANEL.getDefaultState(), panel);
      when(panel.memory()).thenReturn(new PanelMemory(List.of()));
      when(visitor.power.stopReason(any())).thenReturn(DeviceStatus.RUNNING);
      BlockState state = mock(BlockState.class);
      when(state.getBlock()).thenReturn(device);
      visitor.place(SWITCH, state, null);
      visitor.place(STRAY, state, null);
      when(((PanelDevice) device).anchor(any(), any())).thenAnswer(call -> call.getArgument(0));
      when(((PanelDevice) device).read(any(), any(), any())).thenReturn(SWITCH_ROW);
      visitor.grid.add(new WireCell(new WireFace(PANEL.down(), Direction.UP), Hue.PLAIN));
      visitor.grid.add(new WireCell(new WireFace(SWITCH.down(), Direction.UP), Hue.PLAIN));
    }

    private static MainPanelActionPayload toggle(BlockPos target) {
      return new MainPanelActionPayload(PANEL, target, PanelAction.TOGGLE, LampLook.DEFAULT);
    }

    private void assertWorked(BlockPos target, int times) {
      verify((PanelDevice) device, times(times))
          .work(any(), eq(target), any(), eq(PanelAction.TOGGLE), any());
    }

    private int viewsSent() {
      return visitor.received(MainPanelViewPayload.class).size();
    }

    @Test
    void aDeviceOnTheNetworkIsWorked() {
      assertTrue(MainPanelActions.perform(visitor.player, toggle(SWITCH)));
      assertWorked(SWITCH, 1);
    }

    @Test
    void aDeviceOffTheNetworkIsLeftAlone() {
      MainPanelActions.perform(visitor.player, toggle(STRAY));
      assertWorked(STRAY, 0);
    }

    @Test
    void anotherBlockIsNoPanel() {
      visitor.place(PANEL, Blocks.STONE.getDefaultState(), null);
      assertFalse(MainPanelActions.perform(visitor.player, toggle(SWITCH)));
      assertWorked(SWITCH, 0);
    }

    @ParameterizedTest(name = "{0} still sees the panel: {1}")
    @CsvSource({
      "OUT_OF_REACH,false",
      "SPECTATOR,false",
      "PROTECTED_GROUND,false",
      "CANNOT_BUILD,true"
    })
    void aBarredPlayerWorksNothing(MockVisitor.Bar bar, boolean sees) {
      visitor.barred(bar);
      assertEquals(sees, MainPanelActions.perform(visitor.player, toggle(SWITCH)));
      assertWorked(SWITCH, 0);
    }

    @ParameterizedTest(name = "in reach {0}: {1} views")
    @CsvSource({"true,1", "false,0"})
    void aRefreshIsAnsweredOnlyInReach(boolean inReach, int views) {
      if (!inReach) {
        visitor.barred(MockVisitor.Bar.OUT_OF_REACH);
      }
      MainPanelActions.act(visitor.player, MainPanelActionPayload.refresh(PANEL));
      assertEquals(views, viewsSent());
    }

    @Test
    void aClickRightAfterARefreshIsAnsweredToo() {
      MainPanelActions.act(visitor.player, MainPanelActionPayload.refresh(PANEL));
      MainPanelActions.act(visitor.player, toggle(SWITCH));
      assertEquals(2, viewsSent());
    }

    @Test
    void aSecondOpenAtOnceSendsNoSecondView() {
      MainPanelActions.open(visitor.player, PANEL);
      MainPanelActions.open(visitor.player, PANEL);
      assertEquals(1, viewsSent());
    }

    @Test
    void onlyAListingThatFindsSomethingIsSaved() {
      MainPanelActions.open(visitor.player, PANEL);
      verify(panel).markDirty();
      MainPanelActions.act(visitor.player, MainPanelActionPayload.refresh(PANEL));
      assertEquals(2, viewsSent());
      verify(panel).markDirty();
    }
  }
}
