package com.grahambartley.hardwired.config;

import com.grahambartley.shared.config.api.ConfigValues;
import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.api.SettingUnit;

public record LineSettings(int poleSpanBlocks, int spanBlocksPerWire) {

  public static final Setting<Integer> POLE_SPAN_BLOCKS =
      Setting.integer("polespanblocks", 32, 8, 64)
          .unit(SettingUnit.BLOCKS)
          .jsonKey("poleSpanBlocks");
  public static final Setting<Integer> SPAN_BLOCKS_PER_WIRE =
      Setting.integer("spanblocksperwire", 4, 1, 32)
          .unit(SettingUnit.BLOCKS)
          .jsonKey("spanBlocksPerWire");

  static LineSettings from(final ConfigValues values) {
    return new LineSettings(values.get(POLE_SPAN_BLOCKS), values.get(SPAN_BLOCKS_PER_WIRE));
  }
}
