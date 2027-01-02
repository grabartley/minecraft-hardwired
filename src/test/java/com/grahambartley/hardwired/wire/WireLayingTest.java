package com.grahambartley.hardwired.wire;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.grahambartley.hardwired.MinecraftBootstrap;
import com.grahambartley.hardwired.MockVisitor;
import com.grahambartley.hardwired.registry.ModItems;
import java.util.List;
import java.util.UUID;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

@ExtendWith(MinecraftBootstrap.class)
class WireLayingTest {

  private static final BlockPos FLOOR = new BlockPos(3, 64, 3);
  private static final WireFace FACE = new WireFace(FLOOR, Direction.UP);
  private static final WireCell RED = new WireCell(FACE, Hue.RED);

  private final MockVisitor visitor = new MockVisitor();

  @BeforeEach
  void holdWireOverAFloor() {
    ItemStack wire = new ItemStack(ModItems.wire(Hue.RED));
    when(visitor.player.getMainHandStack()).thenReturn(wire);
    when(visitor.player.getStackInHand(Hand.MAIN_HAND)).thenReturn(wire);
    when(visitor.player.getEyePos()).thenReturn(Vec3d.ofCenter(FLOOR));
    when(visitor.player.getBlockInteractionRange()).thenReturn(4.5);
    visitor.place(FLOOR, Blocks.OAK_PLANKS.getDefaultState(), null);
  }

  private void lay() {
    WireLaying.lay(visitor.player, List.of(FACE));
  }

  @Test
  void aPlayerWhoMayBuildLaysTheWireInHand() {
    lay();
    verify(visitor.engine).layJoining(RED);
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(
      value = MockVisitor.Bar.class,
      names = {"CANNOT_BUILD", "PROTECTED_GROUND"})
  void aPlayerWhoMayNotBuildLaysNothing(MockVisitor.Bar bar) {
    visitor.barred(bar);
    lay();
    verify(visitor.engine, never()).layJoining(any());
  }

  @ParameterizedTest(name = "{0} blocks away: {1}")
  @CsvSource({"6,1", "6.1,0"})
  void wireGoesDownOnlyWithinReach(double distance, int laid) {
    when(visitor.player.getEyePos()).thenReturn(Vec3d.ofCenter(FLOOR).add(distance, 0, 0));
    lay();
    verify(visitor.engine, times(laid)).layJoining(RED);
  }

  @Test
  void hiddenWireOfTheHeldColourNeverDecidesWhichWireIsCut() {
    WireCell blue = new WireCell(FACE, Hue.BLUE);
    visitor.grid.add(new WireCell(FACE, Hue.RED, new UUID(1, 1)));
    visitor.grid.add(blue);
    when(visitor.player.getInventory()).thenReturn(mock(PlayerInventory.class));
    WireLaying.remove(visitor.player, FACE);
    verify(visitor.engine).cut(blue);
  }
}
