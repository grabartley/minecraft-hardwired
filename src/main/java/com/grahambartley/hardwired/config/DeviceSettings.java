package com.grahambartley.hardwired.config;

import com.grahambartley.shared.config.api.ConfigValues;
import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.api.SettingUnit;

public record DeviceSettings(
    int motionSensorRangeBlocks, int buttonHoldTicks, int intercomRangeBlocks) {

  public static final Setting<Integer> MOTION_SENSOR_RANGE_BLOCKS =
      Setting.integer("motionsensorrange", 6, 1, 16)
          .unit(SettingUnit.BLOCKS)
          .jsonKey("motionSensorRangeBlocks");
  public static final Setting<Integer> BUTTON_HOLD_TICKS =
      Setting.integer("buttonholdticks", 20, 2, 200)
          .unit(SettingUnit.TICKS)
          .jsonKey("buttonHoldTicks");
  public static final Setting<Integer> INTERCOM_RANGE_BLOCKS =
      Setting.integer("intercomrange", 16, 1, 128)
          .unit(SettingUnit.BLOCKS)
          .jsonKey("intercomRangeBlocks");

  static DeviceSettings from(final ConfigValues values) {
    return new DeviceSettings(
        values.get(MOTION_SENSOR_RANGE_BLOCKS),
        values.get(BUTTON_HOLD_TICKS),
        values.get(INTERCOM_RANGE_BLOCKS));
  }
}
