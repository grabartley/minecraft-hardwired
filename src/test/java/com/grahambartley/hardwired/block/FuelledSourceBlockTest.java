package com.grahambartley.hardwired.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.grahambartley.hardwired.MinecraftBootstrap;
import com.grahambartley.hardwired.MockVisitor;
import com.grahambartley.hardwired.advancement.ModCriteria;
import com.grahambartley.hardwired.power.SourceKind;
import com.grahambartley.hardwired.registry.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrap.class)
class FuelledSourceBlockTest {

  private static final BlockPos SOURCE = new BlockPos(3, 64, 3);

  @ParameterizedTest(name = "filling a {0} earns: {1}")
  @CsvSource({"CELL,true", "GENERATOR,false"})
  void onlyFillingACellCountsAsChargingUp(SourceKind kind, boolean earns) {
    MockVisitor visitor = new MockVisitor().watchFor(ModCriteria.CELL_FILLED);
    Block block = kind == SourceKind.CELL ? ModBlocks.REDSTONE_CELL : ModBlocks.REDSTONE_GENERATOR;
    FuelledSourceBlockEntity source = mock(FuelledSourceBlockEntity.class);
    when(source.kind()).thenReturn(kind);
    when(source.capacity()).thenReturn(1000);
    visitor.place(SOURCE, block.getDefaultState(), source);
    BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(SOURCE), Direction.UP, SOURCE, false);
    block
        .getDefaultState()
        .onUseWithItem(
            new ItemStack(Items.REDSTONE), visitor.world, visitor.player, Hand.MAIN_HAND, hit);
    verify(source).fill(anyInt());
    assertEquals(earns, visitor.earned(ModCriteria.CELL_FILLED));
  }
}
