package com.grahambartley.hardwired.device;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.grahambartley.hardwired.MinecraftBootstrap;
import com.grahambartley.hardwired.MockVisitor;
import com.grahambartley.hardwired.block.ControllerBlockEntity;
import com.grahambartley.hardwired.controller.ControllerProgram;
import com.grahambartley.hardwired.network.ControllerSetPayload;
import com.grahambartley.hardwired.registry.ModBlocks;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

@ExtendWith(MinecraftBootstrap.class)
class ControllerActionsTest {

  private static final BlockPos CONTROLLER = new BlockPos(3, 64, 3);
  private static final int START = 100;

  private final MockVisitor visitor = new MockVisitor().atTick(START);
  private final ControllerBlockEntity controller = mock(ControllerBlockEntity.class);

  @BeforeEach
  void placeController() {
    visitor.place(CONTROLLER, ModBlocks.CONTROLLER.getDefaultState(), controller);
  }

  private void save() {
    ControllerActions.save(
        visitor.player, new ControllerSetPayload(CONTROLLER, ControllerProgram.DEFAULT));
  }

  @ParameterizedTest(name = "a second save {0} ticks later makes {1}")
  @CsvSource({"0,1", "1,1", "2,2"})
  void aPlayerInReachSavesButNotTwiceAtOnce(int gap, int saves) {
    save();
    visitor.atTick(START + gap);
    save();
    verify(controller, times(saves)).setProgram(ControllerProgram.DEFAULT);
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(MockVisitor.Bar.class)
  void aBarredPlayerSavesNothing(MockVisitor.Bar bar) {
    visitor.barred(bar);
    save();
    verify(controller, never()).setProgram(any());
  }

  @Test
  void anotherBlockIsNoController() {
    visitor.place(CONTROLLER, Blocks.STONE.getDefaultState(), null);
    save();
    verify(controller, never()).setProgram(any());
  }
}
