package com.grahambartley.hardwired.config;

import com.grahambartley.shared.config.api.ConfigValues;
import com.grahambartley.shared.config.api.Setting;

public record PowerSettings(
    int cellCapacity,
    int generatorCapacity,
    int dustCharge,
    int lightningCharge,
    BurnRates burn,
    PowerRatings ratings,
    PowerLoads loads,
    HumSettings hum) {

  public static final Setting<Integer> CELL_CAPACITY =
      Setting.integer("cellcapacity", 1000, 100, 100000).jsonKey("cellCapacity");
  public static final Setting<Integer> GENERATOR_CAPACITY =
      Setting.integer("generatorcapacity", 4000, 100, 100000).jsonKey("generatorCapacity");
  public static final Setting<Integer> DUST_CHARGE =
      Setting.integer("cellchargeperdust", 10, 1, 1000).jsonKey("dustCharge");
  public static final Setting<Integer> LIGHTNING_CHARGE =
      Setting.integer("lightningcharge", 500, 0, 100000).jsonKey("lightningCharge");

  static PowerSettings from(final ConfigValues values) {
    return new PowerSettings(
        values.get(CELL_CAPACITY),
        values.get(GENERATOR_CAPACITY),
        values.get(DUST_CHARGE),
        values.get(LIGHTNING_CHARGE),
        BurnRates.from(values),
        PowerRatings.from(values),
        PowerLoads.from(values),
        HumSettings.from(values));
  }
}
