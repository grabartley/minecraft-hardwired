package com.grahambartley.hardwired.client.power;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PowerSoundsTest {

  @ParameterizedTest(name = "load {0} setting {1}")
  @CsvSource({
    "0,100,0",
    "24,100,0",
    "76,100,0.05",
    "128,100,0.1",
    "500,100,0.1",
    "76,50,0.025",
    "128,0,0"
  })
  void theHumRisesFromStartToFullThenFollowsTheSetting(int load, int setting, float volume) {
    assertEquals(volume, PowerSounds.humVolume(load, 24, 128, setting), 1E-6F);
  }

  @ParameterizedTest(name = "workload {0}")
  @CsvSource({"0", "7", "15"})
  void aSourceStaysQuietBackgroundNoise(int workload) {
    assertTrue(PowerSounds.loopVolume(workload) <= 0.12F);
  }

  @ParameterizedTest(name = "workload {0} to {1}")
  @CsvSource({"0,5", "5,10", "10,15"})
  void harderWorkSoundsHigherAndLouder(int lower, int higher) {
    assertTrue(PowerSounds.loopPitch(lower) < PowerSounds.loopPitch(higher));
    assertTrue(PowerSounds.loopVolume(lower) < PowerSounds.loopVolume(higher));
  }
}
