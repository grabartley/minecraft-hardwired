package com.grahambartley.hardwired.block;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.hardwired.MinecraftBootstrap;
import java.util.stream.Stream;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@ExtendWith(MinecraftBootstrap.class)
class SolarPanelBlockTest {

  private static final float NOON = 0F;
  private static final float DUSK = (float) (Math.PI / 2);
  private static final float MIDNIGHT = (float) Math.PI;

  private static Stream<Arguments> lightCases() {
    return Stream.of(
        Arguments.of(15, 0, NOON, 15, true),
        Arguments.of(15, 3, NOON, 12, true),
        Arguments.of(7, 0, NOON, 7, false),
        Arguments.of(0, 0, NOON, 0, false),
        Arguments.of(15, 11, MIDNIGHT, 0, false),
        Arguments.of(15, 15, NOON, 0, false),
        Arguments.of(15, 0, DUSK, 5, false));
  }

  @ParameterizedTest(name = "sky {0} darkness {1} angle {2}")
  @MethodSource("lightCases")
  void daylightReadsLikeADaylightDetector(
      int sky, int darkness, float angle, int power, boolean day) {
    assertEquals(power, SolarPanelBlock.daylight(sky, darkness, angle));
    assertEquals(day, SolarPanelBlock.isDay(power));
  }
}
