package com.grahambartley.hardwired.block;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.hardwired.MinecraftBootstrap;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BlockStateComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.DyeColor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

@ExtendWith(MinecraftBootstrap.class)
class PhoneBoxPaintTest {

  @ParameterizedTest
  @EnumSource(DyeColor.class)
  void everyDyeHasAPaintNamedLikeIt(DyeColor dye) {
    assertEquals(dye.asString(), PhoneBoxPaint.of(dye).asString());
  }

  @ParameterizedTest(name = "{0} shades {1}")
  @CsvSource({"OAK,0", "WHITE,0.0625", "RED,0.9375", "BLACK,1"})
  void paintsAreShadedEvenlyFromOakToBlack(PhoneBoxPaint paint, float shade) {
    assertEquals(shade, paint.shade(), 1e-6);
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(PhoneBoxPaint.class)
  void aDroppedBoxKeepsItsPaint(PhoneBoxPaint paint) {
    ItemStack stack = new ItemStack(Items.PAPER);
    stack.set(
        DataComponentTypes.BLOCK_STATE,
        BlockStateComponent.DEFAULT.with(PhoneBoxBlock.PAINT, paint));
    assertEquals(paint, PhoneBoxPaint.on(stack));
  }

  @Test
  void aBoxWithNoPaintIsOak() {
    assertEquals(PhoneBoxPaint.OAK, PhoneBoxPaint.on(new ItemStack(Items.PAPER)));
  }
}
