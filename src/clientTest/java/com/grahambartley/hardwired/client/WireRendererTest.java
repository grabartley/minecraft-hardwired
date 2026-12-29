package com.grahambartley.hardwired.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.hardwired.MinecraftBootstrap;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrap.class)
class WireRendererTest {

  @ParameterizedTest(name = "{0} percent is alpha {1}")
  @CsvSource({"0,0", "10,25", "44,112", "50,127", "100,255"})
  void alphaFillsTheTopByte(final int percent, final int alpha) {
    assertEquals(alpha, WireRenderer.alpha(percent) >>> 24);
    assertEquals(0, WireRenderer.alpha(percent) & 0xFFFFFF);
  }
}
