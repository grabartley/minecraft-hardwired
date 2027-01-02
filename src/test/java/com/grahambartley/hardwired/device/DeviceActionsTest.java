package com.grahambartley.hardwired.device;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.grahambartley.hardwired.MinecraftBootstrap;
import com.grahambartley.hardwired.MockVisitor;
import com.grahambartley.hardwired.advancement.ModCriteria;
import com.grahambartley.hardwired.block.ControlPanelBlockEntity;
import com.grahambartley.hardwired.block.JunctionBlock;
import com.grahambartley.hardwired.block.JunctionRule;
import com.grahambartley.hardwired.block.LampBlockEntity;
import com.grahambartley.hardwired.network.JunctionSetPayload;
import com.grahambartley.hardwired.network.PanelActionPayload;
import com.grahambartley.hardwired.registry.ModBlocks;
import com.grahambartley.hardwired.wire.Hue;
import com.grahambartley.hardwired.wire.LampLook;
import java.util.Collections;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

@ExtendWith(MinecraftBootstrap.class)
class DeviceActionsTest {

  private static final BlockPos JUNCTION = new BlockPos(3, 64, 3);
  private static final BlockPos PANEL = new BlockPos(5, 64, 3);

  private final MockVisitor visitor = new MockVisitor();

  @BeforeEach
  void placeJunction() {
    visitor.place(JUNCTION, ModBlocks.JUNCTION.getDefaultState(), null);
  }

  private void setJunction(JunctionRule rule, Hue output) {
    DeviceActions.junction(
        visitor.player, new JunctionSetPayload(JUNCTION, rule.ordinal(), output.ordinal()));
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(JunctionRule.class)
  void aPlayerInReachSetsTheJunction(JunctionRule rule) {
    setJunction(rule, Hue.CYAN);
    verify(visitor.world)
        .setBlockState(
            JUNCTION,
            ModBlocks.JUNCTION
                .getDefaultState()
                .with(JunctionBlock.RULE, rule)
                .with(JunctionBlock.OUTPUT, Hue.CYAN),
            Block.NOTIFY_ALL);
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(MockVisitor.Bar.class)
  void aBarredPlayerSetsNoJunction(MockVisitor.Bar bar) {
    visitor.barred(bar);
    setJunction(JunctionRule.NOT, Hue.CYAN);
    verify(visitor.world, never()).setBlockState(any(), any(), anyInt());
  }

  @Test
  void aDistantJunctionRequestNeverReadsTheWorld() {
    visitor.barred(MockVisitor.Bar.OUT_OF_REACH);
    setJunction(JunctionRule.NOT, Hue.CYAN);
    verifyNoInteractions(visitor.world);
  }

  @ParameterizedTest(name = "{0} lamps on the network: earns {1}")
  @CsvSource({"0,false", "1,true"})
  void aPanelColourCountsOnlyWithALampOnItsNetwork(int lamps, boolean earns) {
    visitor.place(
        PANEL, ModBlocks.CONTROL_PANEL.getDefaultState(), mock(ControlPanelBlockEntity.class));
    when(visitor.engine.allOnNetwork(PANEL, LampBlockEntity.class))
        .thenReturn(Collections.nCopies(lamps, mock(LampBlockEntity.class)));
    LampLook look = new LampLook(Hue.RED, 9);
    visitor.watchFor(ModCriteria.PANEL_COLOR);
    DeviceActions.panel(
        visitor.player, new PanelActionPayload(PANEL, look, PanelActionPayload.NO_SLOT, ""));
    verify(visitor.engine).applyLook(PANEL, look);
    assertEquals(earns, visitor.earned(ModCriteria.PANEL_COLOR));
  }

  @Test
  void anotherBlockIsNoJunction() {
    visitor.place(JUNCTION, Blocks.STONE.getDefaultState(), null);
    setJunction(JunctionRule.NOT, Hue.CYAN);
    verify(visitor.world, never()).setBlockState(any(), any(), anyInt());
  }
}
