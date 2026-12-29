package com.grahambartley.hardwired.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.hardwired.MinecraftBootstrap;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrap.class)
class VolumeSliderTest {

  private static final int WIDTH = 208;
  private static final int HEIGHT = 20;

  @ParameterizedTest(name = "a radio at {0} opens showing {0}%")
  @ValueSource(ints = {0, 1, 29, 57, 100})
  void theSliderOpensOnTheVolumeItWasGiven(final int volume) {
    final VolumeSlider slider = new VolumeSlider(WIDTH, HEIGHT, volume, next -> {});
    assertTrue(slider.getMessage().getString().endsWith(": " + volume + "%"));
  }

  @ParameterizedTest(name = "a click at {0} sets {1}")
  @CsvSource({"0, 0", "4, 0", "54, 25", "104, 50", "204, 100", "208, 100"})
  void aClickSendsTheVolumeUnderIt(final double x, final int volume) {
    final List<Integer> sent = new ArrayList<>();
    final VolumeSlider slider = new VolumeSlider(WIDTH, HEIGHT, volume == 0 ? 100 : 0, sent::add);
    slider.onClick(x, HEIGHT / 2.0);
    assertEquals(List.of(volume), sent);
    assertTrue(slider.getMessage().getString().endsWith(": " + volume + "%"));
  }
}
