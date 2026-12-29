package com.grahambartley.hardwired.config;

import com.grahambartley.shared.config.api.ConfigValues;
import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.api.SettingUnit;

public record PhoneSettings(
    int phoneRingSeconds, int exchangeLines, int bellBoxHearing, boolean voiceCalls) {

  public static final Setting<Integer> PHONE_RING_SECONDS =
      Setting.integer("phoneringseconds", 30, 5, 300)
          .unit(SettingUnit.SECONDS)
          .jsonKey("phoneRingSeconds");
  public static final Setting<Integer> EXCHANGE_LINES =
      Setting.integer("exchangelines", 4, 1, 12).jsonKey("exchangeLines");
  public static final Setting<Integer> BELL_BOX_HEARING =
      Setting.integer("bellboxhearing", 32, 1, 256)
          .unit(SettingUnit.BLOCKS)
          .jsonKey("bellBoxHearing");
  public static final Setting<Boolean> VOICE_CALLS =
      Setting.bool("voicecalls", true).jsonKey("voiceCalls");

  static PhoneSettings from(final ConfigValues values) {
    return new PhoneSettings(
        values.get(PHONE_RING_SECONDS),
        values.get(EXCHANGE_LINES),
        values.get(BELL_BOX_HEARING),
        values.get(VOICE_CALLS));
  }
}
