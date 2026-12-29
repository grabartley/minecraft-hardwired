package com.grahambartley.hardwired.config;

import com.grahambartley.shared.config.api.ConfigValues;
import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.api.SettingUnit;

public record RadioSettings(
    int towerMinMasts,
    int towerMaxMasts,
    int towerBaseReach,
    int towerReachPerMast,
    int radioHearing,
    int speakerHearing,
    int undergroundFreeDepth,
    int undergroundLossDepth,
    boolean voiceBroadcasts) {

  public static final Setting<Integer> TOWER_MIN_MASTS =
      Setting.integer("towerminmasts", 5, 1, 64)
          .jsonKey("towerMinMasts")
          .rule(
              values ->
                  values.get(RadioSettings.TOWER_MIN_MASTS)
                      <= values.get(RadioSettings.TOWER_MAX_MASTS),
              "config.hardwired.refused.towermasts",
              values ->
                  values.with(
                      RadioSettings.TOWER_MIN_MASTS, values.get(RadioSettings.TOWER_MAX_MASTS)));
  public static final Setting<Integer> TOWER_MAX_MASTS =
      Setting.integer("towermaxmasts", 32, 1, 128).jsonKey("towerMaxMasts");
  public static final Setting<Integer> TOWER_BASE_REACH =
      Setting.integer("towerbasereach", 64, 0, 4096)
          .unit(SettingUnit.BLOCKS)
          .jsonKey("towerBaseReach");
  public static final Setting<Integer> TOWER_REACH_PER_MAST =
      Setting.integer("towerreachpermast", 32, 0, 512)
          .unit(SettingUnit.BLOCKS)
          .jsonKey("towerReachPerMast");
  public static final Setting<Integer> RADIO_HEARING =
      Setting.integer("radiohearing", 24, 1, 128).unit(SettingUnit.BLOCKS).jsonKey("radioHearing");
  public static final Setting<Integer> SPEAKER_HEARING =
      Setting.integer("speakerhearing", 64, 1, 256)
          .unit(SettingUnit.BLOCKS)
          .jsonKey("speakerHearing");
  public static final Setting<Integer> UNDERGROUND_FREE_DEPTH =
      Setting.integer("undergroundfreedepth", 20, 0, 256).jsonKey("undergroundFreeDepth");
  public static final Setting<Integer> UNDERGROUND_LOSS_DEPTH =
      Setting.integer("undergroundlossdepth", 100, 1, 256).jsonKey("undergroundLossDepth");
  public static final Setting<Boolean> VOICE_BROADCASTS =
      Setting.bool("voicebroadcasts", true).jsonKey("voiceBroadcasts");

  static RadioSettings from(final ConfigValues values) {
    return new RadioSettings(
        values.get(TOWER_MIN_MASTS),
        values.get(TOWER_MAX_MASTS),
        values.get(TOWER_BASE_REACH),
        values.get(TOWER_REACH_PER_MAST),
        values.get(RADIO_HEARING),
        values.get(SPEAKER_HEARING),
        values.get(UNDERGROUND_FREE_DEPTH),
        values.get(UNDERGROUND_LOSS_DEPTH),
        values.get(VOICE_BROADCASTS));
  }
}
