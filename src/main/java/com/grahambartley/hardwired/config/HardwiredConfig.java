package com.grahambartley.hardwired.config;

import com.grahambartley.hardwired.Hardwired;
import com.grahambartley.shared.config.api.CommandLayout;
import com.grahambartley.shared.config.api.ConfigSection;
import com.grahambartley.shared.config.api.ConfigSpec;
import com.grahambartley.shared.config.api.ConfigValues;
import com.grahambartley.shared.config.api.WorldSettings;
import java.util.function.Supplier;

public record HardwiredConfig(
    WireSettings wire,
    LampSettings lamp,
    DeviceSettings device,
    PowerSettings power,
    LiftSettings lift,
    CircuitSettings circuit,
    RadioSettings radio,
    PhoneSettings phone,
    LineSettings line) {

  private static final String TOP_OF_FILE = "";
  private static final String COMMAND_GROUP = "config";

  public static final ConfigSpec SPEC =
      ConfigSpec.builder(Hardwired.MOD_ID)
          .add(
              ConfigSection.client(
                      "display",
                      DisplaySettings.THROUGH_BLOCKS,
                      DisplaySettings.ON_SURFACE,
                      DisplaySettings.SHOW_MARKERS,
                      DisplaySettings.COLOURED_LIGHT)
                  .jsonKey(TOP_OF_FILE))
          .add(
              ConfigSection.client(
                      "sound",
                      SoundSettings.RADIO_NOISE,
                      SoundSettings.ELECTRIC_HUM,
                      SoundSettings.HEAR_VOICE_BROADCASTS,
                      SoundSettings.HEAR_VOICE_CALLS,
                      SoundSettings.MICROPHONE)
                  .jsonKey(TOP_OF_FILE))
          .add(
              ConfigSection.world(
                      "wire", WireSettings.VIEW_RANGE_BLOCKS, WireSettings.MAX_NETWORK_SIZE)
                  .jsonKey(TOP_OF_FILE))
          .add(
              ConfigSection.world("lamps", LampSettings.AGE_RATE_MULTIPLIER_PERCENT)
                  .jsonKey(TOP_OF_FILE))
          .add(
              ConfigSection.world(
                      "devices",
                      DeviceSettings.MOTION_SENSOR_RANGE_BLOCKS,
                      DeviceSettings.BUTTON_HOLD_TICKS,
                      DeviceSettings.INTERCOM_RANGE_BLOCKS)
                  .jsonKey(TOP_OF_FILE))
          .add(
              ConfigSection.world(
                      "power",
                      PowerSettings.CELL_CAPACITY,
                      PowerSettings.GENERATOR_CAPACITY,
                      PowerSettings.DUST_CHARGE,
                      PowerSettings.LIGHTNING_CHARGE,
                      BurnRates.CELL_CHARGE_PER_LOAD_MINUTE,
                      BurnRates.GENERATOR_CHARGE_PER_LOAD_MINUTE,
                      BurnRates.SPARE_CHARGE_PER_LOAD_MINUTE,
                      PowerRatings.CELL_RATING,
                      PowerRatings.GENERATOR_RATING,
                      PowerRatings.SOLAR_RATING,
                      PowerRatings.DYNAMO_RATING,
                      PowerLoads.LAMP_LOAD,
                      PowerLoads.STREETLIGHT_LOAD,
                      PowerLoads.LOGIC_LOAD,
                      PowerLoads.VANILLA_LOAD,
                      PowerLoads.RADIO_LOAD,
                      PowerLoads.SPEAKER_LOAD,
                      PowerLoads.INTERCOM_LOAD,
                      PowerLoads.ALARM_LOAD,
                      PowerLoads.BROADCAST_LOAD,
                      PowerLoads.LIFT_LOAD,
                      PowerLoads.TELEPHONE_LOAD,
                      PowerLoads.EXCHANGE_LOAD,
                      PowerLoads.BELL_BOX_LOAD,
                      HumSettings.HUM_RANGE,
                      HumSettings.HUM_START_LOAD,
                      HumSettings.HUM_FULL_LOAD)
                  .jsonKey(TOP_OF_FILE))
          .add(ConfigSection.world("lift", LiftSettings.TICKS_PER_BLOCK).jsonKey(TOP_OF_FILE))
          .add(
              ConfigSection.world(
                      "circuit", CircuitSettings.MAX_PARTS, CircuitSettings.PARTS_PER_REDSTONE)
                  .jsonKey(TOP_OF_FILE))
          .add(
              ConfigSection.world(
                      "radio",
                      RadioSettings.TOWER_MIN_MASTS,
                      RadioSettings.TOWER_MAX_MASTS,
                      RadioSettings.TOWER_BASE_REACH,
                      RadioSettings.TOWER_REACH_PER_MAST,
                      RadioSettings.RADIO_HEARING,
                      RadioSettings.SPEAKER_HEARING,
                      RadioSettings.UNDERGROUND_FREE_DEPTH,
                      RadioSettings.UNDERGROUND_LOSS_DEPTH,
                      RadioSettings.VOICE_BROADCASTS,
                      PhoneSettings.PHONE_RING_SECONDS,
                      PhoneSettings.EXCHANGE_LINES,
                      PhoneSettings.BELL_BOX_HEARING,
                      PhoneSettings.VOICE_CALLS,
                      LineSettings.POLE_SPAN_BLOCKS,
                      LineSettings.SPAN_BLOCKS_PER_WIRE)
                  .jsonKey(TOP_OF_FILE))
          .clientFile("hardwired-client.json")
          .commandGroup(COMMAND_GROUP)
          .commandLayout(CommandLayout.KEYS)
          .clientCommandGroup(COMMAND_GROUP)
          .clientCommandLayout(CommandLayout.KEYS)
          .build();

  private static final Supplier<HardwiredConfig> CURRENT =
      ConfigValues.derived(() -> WorldSettings.values(SPEC), HardwiredConfig::from);

  public static HardwiredConfig current() {
    return CURRENT.get();
  }

  public static HardwiredConfig from(final ConfigValues values) {
    return new HardwiredConfig(
        WireSettings.from(values),
        LampSettings.from(values),
        DeviceSettings.from(values),
        PowerSettings.from(values),
        LiftSettings.from(values),
        CircuitSettings.from(values),
        RadioSettings.from(values),
        PhoneSettings.from(values),
        LineSettings.from(values));
  }
}
