package com.grahambartley.hardwired.config;

import com.grahambartley.shared.config.api.ConfigValues;
import com.grahambartley.shared.config.api.Setting;

public record PowerLoads(
    int lampLoad,
    int streetlightLoad,
    int logicLoad,
    int vanillaLoad,
    int radioLoad,
    int speakerLoad,
    int intercomLoad,
    int alarmLoad,
    int broadcastLoad,
    int liftLoad,
    int telephoneLoad,
    int exchangeLoad,
    int bellBoxLoad) {

  private static final int MOST = 256;

  public static final Setting<Integer> LAMP_LOAD =
      Setting.integer("lampload", 1, 0, MOST).jsonKey("lampLoad");
  public static final Setting<Integer> STREETLIGHT_LOAD =
      Setting.integer("streetlightload", 2, 0, MOST).jsonKey("streetlightLoad");
  public static final Setting<Integer> LOGIC_LOAD =
      Setting.integer("logicload", 2, 0, MOST).jsonKey("logicLoad");
  public static final Setting<Integer> VANILLA_LOAD =
      Setting.integer("vanillaload", 2, 0, MOST).jsonKey("vanillaLoad");
  public static final Setting<Integer> RADIO_LOAD =
      Setting.integer("radioload", 4, 0, MOST).jsonKey("radioLoad");
  public static final Setting<Integer> SPEAKER_LOAD =
      Setting.integer("speakerload", 4, 0, MOST).jsonKey("speakerLoad");
  public static final Setting<Integer> INTERCOM_LOAD =
      Setting.integer("intercomload", 4, 0, MOST).jsonKey("intercomLoad");
  public static final Setting<Integer> ALARM_LOAD =
      Setting.integer("alarmload", 8, 0, MOST).jsonKey("alarmLoad");
  public static final Setting<Integer> BROADCAST_LOAD =
      Setting.integer("broadcastload", 16, 0, MOST).jsonKey("broadcastLoad");
  public static final Setting<Integer> LIFT_LOAD =
      Setting.integer("liftload", 32, 0, MOST).jsonKey("liftLoad");
  public static final Setting<Integer> TELEPHONE_LOAD =
      Setting.integer("telephoneload", 1, 0, MOST).jsonKey("telephoneLoad");
  public static final Setting<Integer> EXCHANGE_LOAD =
      Setting.integer("exchangeload", 4, 0, MOST).jsonKey("exchangeLoad");
  public static final Setting<Integer> BELL_BOX_LOAD =
      Setting.integer("bellboxload", 1, 0, MOST).jsonKey("bellBoxLoad");

  static PowerLoads from(final ConfigValues values) {
    return new PowerLoads(
        values.get(LAMP_LOAD),
        values.get(STREETLIGHT_LOAD),
        values.get(LOGIC_LOAD),
        values.get(VANILLA_LOAD),
        values.get(RADIO_LOAD),
        values.get(SPEAKER_LOAD),
        values.get(INTERCOM_LOAD),
        values.get(ALARM_LOAD),
        values.get(BROADCAST_LOAD),
        values.get(LIFT_LOAD),
        values.get(TELEPHONE_LOAD),
        values.get(EXCHANGE_LOAD),
        values.get(BELL_BOX_LOAD));
  }
}
