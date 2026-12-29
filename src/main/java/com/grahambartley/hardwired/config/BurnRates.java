package com.grahambartley.hardwired.config;

import com.grahambartley.shared.config.api.ConfigValues;
import com.grahambartley.shared.config.api.Setting;

public record BurnRates(
    int cellChargePerLoadMinute, int generatorChargePerLoadMinute, int spareChargePerLoadMinute) {

  public static final int MOST = 60;

  public static final Setting<Integer> CELL_CHARGE_PER_LOAD_MINUTE =
      Setting.integer("cellchargeperloadminute", 2, 0, MOST).jsonKey("cellChargePerLoadMinute");
  public static final Setting<Integer> GENERATOR_CHARGE_PER_LOAD_MINUTE =
      Setting.integer("generatorchargeperloadminute", 1, 0, MOST)
          .jsonKey("generatorChargePerLoadMinute");
  public static final Setting<Integer> SPARE_CHARGE_PER_LOAD_MINUTE =
      Setting.integer("sparechargeperloadminute", 2, 0, MOST).jsonKey("spareChargePerLoadMinute");

  static BurnRates from(final ConfigValues values) {
    return new BurnRates(
        values.get(CELL_CHARGE_PER_LOAD_MINUTE),
        values.get(GENERATOR_CHARGE_PER_LOAD_MINUTE),
        values.get(SPARE_CHARGE_PER_LOAD_MINUTE));
  }
}
