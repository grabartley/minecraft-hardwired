package com.grahambartley.hardwired.config;

import com.grahambartley.shared.config.api.ConfigValues;
import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.api.SettingUnit;

public record HumSettings(int humRange, int humStartLoad, int humFullLoad) {

  public static final Setting<Integer> HUM_RANGE =
      Setting.integer("humrange", 16, 4, 64).unit(SettingUnit.BLOCKS).jsonKey("humRange");
  public static final Setting<Integer> HUM_START_LOAD =
      Setting.integer("humstartload", 24, 0, 4096).jsonKey("humStartLoad");
  public static final Setting<Integer> HUM_FULL_LOAD =
      Setting.integer("humfullload", 128, 1, 4096).jsonKey("humFullLoad");

  static HumSettings from(final ConfigValues values) {
    return new HumSettings(
        values.get(HUM_RANGE), values.get(HUM_START_LOAD), values.get(HUM_FULL_LOAD));
  }
}
