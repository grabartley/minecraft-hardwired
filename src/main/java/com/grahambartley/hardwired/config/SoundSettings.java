package com.grahambartley.hardwired.config;

import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.api.SettingUnit;

public final class SoundSettings {

  public static final Setting<Integer> RADIO_NOISE =
      Setting.integer("radionoise", 100, 0, 100).unit(SettingUnit.PERCENT).jsonKey("radioNoise");
  public static final Setting<Integer> ELECTRIC_HUM =
      Setting.integer("electrichum", 100, 0, 100).unit(SettingUnit.PERCENT).jsonKey("electricHum");
  public static final Setting<Boolean> HEAR_VOICE_BROADCASTS =
      Setting.bool("hearvoicebroadcasts", true).jsonKey("hearVoiceBroadcasts");
  public static final Setting<Boolean> HEAR_VOICE_CALLS =
      Setting.bool("hearvoicecalls", true).jsonKey("hearVoiceCalls");
  public static final Setting<String> MICROPHONE = Setting.runtimeChoice("microphone");

  private SoundSettings() {}
}
