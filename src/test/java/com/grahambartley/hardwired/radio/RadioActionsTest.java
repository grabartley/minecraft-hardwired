package com.grahambartley.hardwired.radio;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.grahambartley.hardwired.MinecraftBootstrap;
import com.grahambartley.hardwired.MockVisitor;
import com.grahambartley.hardwired.block.RadioBlockEntity;
import com.grahambartley.hardwired.network.RadioSetPayload;
import com.grahambartley.hardwired.registry.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

@ExtendWith(MinecraftBootstrap.class)
class RadioActionsTest {

  private static final BlockPos RADIO = new BlockPos(3, 64, 3);

  private final MockVisitor visitor = new MockVisitor();
  private final RadioBlockEntity radio = mock(RadioBlockEntity.class);

  @BeforeEach
  void placeRadio() {
    when(radio.getCachedState()).thenReturn(ModBlocks.RADIO.getDefaultState());
    visitor.place(RADIO, ModBlocks.RADIO.getDefaultState(), radio);
  }

  private void turnOff() {
    RadioActions.set(visitor.player, new RadioSetPayload(RADIO, false, 1600, 10));
  }

  @Test
  void aPlayerInReachSetsTheRadio() {
    turnOff();
    verify(radio).set(false, 1600, 10);
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(
      value = MockVisitor.Bar.class,
      names = {"OUT_OF_REACH", "SPECTATOR"})
  void aSpectatorOrADistantPlayerSetsNothing(MockVisitor.Bar bar) {
    visitor.barred(bar);
    turnOff();
    verify(radio, never()).set(anyBoolean(), anyInt(), anyInt());
    verifyNoInteractions(visitor.world);
  }

  @Test
  void anotherBlockIsNoRadio() {
    visitor.place(RADIO, Blocks.STONE.getDefaultState(), null);
    turnOff();
    verify(radio, never()).set(anyBoolean(), anyInt(), anyInt());
    verify(visitor.world, never()).scheduleBlockTick(any(), any(Block.class), anyInt());
  }
}
