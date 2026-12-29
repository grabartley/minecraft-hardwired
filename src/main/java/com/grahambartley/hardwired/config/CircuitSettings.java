package com.grahambartley.hardwired.config;

import com.grahambartley.shared.config.api.ConfigValues;
import com.grahambartley.shared.config.api.Setting;

public record CircuitSettings(int maxParts, int partsPerRedstone) {

  public static final int MOST_PARTS = 256;

  public static final Setting<Integer> MAX_PARTS =
      Setting.integer("circuitmaxparts", 64, 8, MOST_PARTS).jsonKey("maxParts");
  public static final Setting<Integer> PARTS_PER_REDSTONE =
      Setting.integer("circuitpartsperredstone", 4, 1, 64).jsonKey("partsPerRedstone");

  static CircuitSettings from(final ConfigValues values) {
    return new CircuitSettings(values.get(MAX_PARTS), values.get(PARTS_PER_REDSTONE));
  }

  public int redstoneFor(final int parts) {
    return Math.max(1, Math.ceilDiv(parts, partsPerRedstone));
  }
}
