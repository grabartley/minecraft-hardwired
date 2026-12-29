package com.grahambartley.hardwired.config;

import com.grahambartley.shared.config.api.ConfigValues;
import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.api.SettingUnit;

public record LiftSettings(int ticksPerBlock) {

  public static final Setting<Integer> TICKS_PER_BLOCK =
      Setting.integer("liftticksperblock", 20, 2, 40)
          .unit(SettingUnit.TICKS)
          .jsonKey("rideTicksPerBlock");

  static LiftSettings from(final ConfigValues values) {
    return new LiftSettings(values.get(TICKS_PER_BLOCK));
  }
}
