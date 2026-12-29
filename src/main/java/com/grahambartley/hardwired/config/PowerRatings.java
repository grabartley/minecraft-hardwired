package com.grahambartley.hardwired.config;

import com.grahambartley.shared.config.api.ConfigValues;
import com.grahambartley.shared.config.api.Setting;

public record PowerRatings(int cellRating, int generatorRating, int solarRating, int dynamoRating) {

  public static final Setting<Integer> CELL_RATING =
      Setting.integer("cellrating", 16, 0, 1024).jsonKey("cellRating");
  public static final Setting<Integer> GENERATOR_RATING =
      Setting.integer("generatorrating", 64, 0, 1024).jsonKey("generatorRating");
  public static final Setting<Integer> SOLAR_RATING =
      Setting.integer("solarrating", 6, 0, 1024).jsonKey("solarRating");
  public static final Setting<Integer> DYNAMO_RATING =
      Setting.integer("dynamorating", 24, 0, 1024).jsonKey("dynamoRating");

  static PowerRatings from(final ConfigValues values) {
    return new PowerRatings(
        values.get(CELL_RATING),
        values.get(GENERATOR_RATING),
        values.get(SOLAR_RATING),
        values.get(DYNAMO_RATING));
  }
}
