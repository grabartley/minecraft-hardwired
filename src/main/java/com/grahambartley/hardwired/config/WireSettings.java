package com.grahambartley.hardwired.config;

import com.grahambartley.shared.config.api.ConfigValues;
import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.api.SettingUnit;

public record WireSettings(int viewRangeBlocks, int maxNetworkSize) {

  public static final Setting<Integer> VIEW_RANGE_BLOCKS =
      Setting.integer("wireviewrange", 32, 8, 96)
          .unit(SettingUnit.BLOCKS)
          .jsonKey("wireViewRangeBlocks");
  public static final Setting<Integer> MAX_NETWORK_SIZE =
      Setting.integer("maxnetworksize", 8192, 64, 65536).jsonKey("maxNetworkSize");

  static WireSettings from(final ConfigValues values) {
    return new WireSettings(values.get(VIEW_RANGE_BLOCKS), values.get(MAX_NETWORK_SIZE));
  }
}
