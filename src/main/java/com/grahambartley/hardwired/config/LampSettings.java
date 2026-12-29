package com.grahambartley.hardwired.config;

import com.grahambartley.shared.config.api.ConfigValues;
import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.api.SettingUnit;

public record LampSettings(int ageRateMultiplierPercent) {

  public static final Setting<Integer> AGE_RATE_MULTIPLIER_PERCENT =
      Setting.integer("lampagerate", 100, 0, 1000)
          .unit(SettingUnit.PERCENT)
          .jsonKey("lampAgeRateMultiplierPercent");

  static LampSettings from(final ConfigValues values) {
    return new LampSettings(values.get(AGE_RATE_MULTIPLIER_PERCENT));
  }
}
