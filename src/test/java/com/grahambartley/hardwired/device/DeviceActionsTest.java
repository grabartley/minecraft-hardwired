package com.grahambartley.hardwired.device;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.grahambartley.hardwired.MinecraftBootstrap;
import com.grahambartley.hardwired.MockVisitor;
import com.grahambartley.hardwired.block.JunctionBlock;
import com.grahambartley.hardwired.block.JunctionRule;
import com.grahambartley.hardwired.network.JunctionSetPayload;
import com.grahambartley.hardwired.registry.ModBlocks;
import com.grahambartley.hardwired.wire.Hue;
import net.minecraft.block.Block;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

@ExtendWith(MinecraftBootstrap.class)
class DeviceActionsTest {

  private static final BlockPos JUNCTION = new BlockPos(3, 64, 3);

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
}
