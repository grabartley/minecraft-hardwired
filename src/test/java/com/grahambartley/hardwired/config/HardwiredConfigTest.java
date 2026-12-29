package com.grahambartley.hardwired.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import com.grahambartley.shared.config.api.ConfigFiles;
import com.grahambartley.shared.config.api.ConfigValues;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class HardwiredConfigTest {

  private static final String WORLD_FILE =
      """
      {
        "wireViewRangeBlocks": 64,
        "maxNetworkSize": 1000,
        "lampAgeRateMultiplierPercent": 250,
        "motionSensorRangeBlocks": 9,
        "buttonHoldTicks": 40,
        "intercomRangeBlocks": 33,
        "cellCapacity": 1001,
        "generatorCapacity": 4001,
        "dustCharge": 11,
        "lightningCharge": 501,
        "cellChargePerLoadMinute": 3,
        "generatorChargePerLoadMinute": 4,
        "spareChargePerLoadMinute": 5,
        "cellRating": 17,
        "generatorRating": 65,
        "solarRating": 7,
        "dynamoRating": 25,
        "lampLoad": 101,
        "streetlightLoad": 102,
        "logicLoad": 103,
        "vanillaLoad": 104,
        "radioLoad": 105,
        "speakerLoad": 106,
        "intercomLoad": 107,
        "alarmLoad": 108,
        "broadcastLoad": 109,
        "liftLoad": 110,
        "telephoneLoad": 111,
        "exchangeLoad": 112,
        "bellBoxLoad": 113,
        "humRange": 18,
        "humStartLoad": 26,
        "humFullLoad": 129,
        "rideTicksPerBlock": 12,
        "maxParts": 70,
        "partsPerRedstone": 6,
        "towerMinMasts": 8,
        "towerMaxMasts": 41,
        "towerBaseReach": 114,
        "towerReachPerMast": 21,
        "radioHearing": 30,
        "speakerHearing": 71,
        "undergroundFreeDepth": 10,
        "undergroundLossDepth": 50,
        "voiceBroadcasts": false,
        "phoneRingSeconds": 45,
        "exchangeLines": 6,
        "bellBoxHearing": 20,
        "voiceCalls": false,
        "poleSpanBlocks": 48,
        "spanBlocksPerWire": 13
      }
      """;

  @TempDir Path dir;

  private HardwiredConfig loadWorld(final String json) throws IOException {
    write("hardwired/server-config.json", json);
    return HardwiredConfig.from(ConfigFiles.loadWorld(HardwiredConfig.SPEC, dir));
  }

  private void write(final String name, final String json) throws IOException {
    final Path file = dir.resolve(name);
    Files.createDirectories(file.getParent());
    Files.writeString(file, json);
  }

  @Test
  void everyValueInAWorldFileReachesItsOwnRecordField() throws IOException {
    final HardwiredConfig expected =
        new HardwiredConfig(
            new WireSettings(64, 1000),
            new LampSettings(250),
            new DeviceSettings(9, 40, 33),
            new PowerSettings(
                1001,
                4001,
                11,
                501,
                new BurnRates(3, 4, 5),
                new PowerRatings(17, 65, 7, 25),
                new PowerLoads(101, 102, 103, 104, 105, 106, 107, 108, 109, 110, 111, 112, 113),
                new HumSettings(18, 26, 129)),
            new LiftSettings(12),
            new CircuitSettings(70, 6),
            new RadioSettings(8, 41, 114, 21, 30, 71, 10, 50, false),
            new PhoneSettings(45, 6, 20, false),
            new LineSettings(48, 13));
    assertEquals(expected, loadWorld(WORLD_FILE));
  }

  @Test
  void everyValueInAClientFileIsRead() throws IOException {
    write(
        "hardwired-client.json",
        """
        {
          "throughBlocksPercent": 55,
          "onSurfacePercent": 66,
          "showMarkers": false,
          "colouredLight": false,
          "radioNoise": 12,
          "electricHum": 13,
          "hearVoiceBroadcasts": false,
          "hearVoiceCalls": false,
          "microphone": "Desk Mic"
        }
        """);
    final ConfigValues values = ConfigFiles.loadClient(HardwiredConfig.SPEC, dir);
    assertEquals(55, values.get(DisplaySettings.THROUGH_BLOCKS));
    assertEquals(66, values.get(DisplaySettings.ON_SURFACE));
    assertEquals(false, values.get(DisplaySettings.SHOW_MARKERS));
    assertEquals(false, values.get(DisplaySettings.COLOURED_LIGHT));
    assertEquals(12, values.get(SoundSettings.RADIO_NOISE));
    assertEquals(13, values.get(SoundSettings.ELECTRIC_HUM));
    assertEquals(false, values.get(SoundSettings.HEAR_VOICE_BROADCASTS));
    assertEquals(false, values.get(SoundSettings.HEAR_VOICE_CALLS));
    assertEquals("Desk Mic", values.get(SoundSettings.MICROPHONE));
  }

  @ParameterizedTest(name = "a file with towers from {0} to {1} masts loads from {2}")
  @CsvSource({"5,32,5", "32,32,32", "40,10,10", "64,1,1"})
  void aTowerMinimumAboveTheMaximumIsLoweredToIt(final int least, final int most, final int loaded)
      throws IOException {
    final RadioSettings radio =
        loadWorld("{\"towerMinMasts\": " + least + ", \"towerMaxMasts\": " + most + "}").radio();
    assertEquals(loaded, radio.towerMinMasts());
    assertEquals(most, radio.towerMaxMasts());
  }

  @ParameterizedTest(name = "button hold {0} loads as {1}")
  @CsvSource({"-5,2", "0,2", "20,20", "9999,200"})
  void aValueOutsideItsRangeIsMovedToTheNearestEnd(final int held, final int loaded)
      throws IOException {
    assertEquals(
        loaded, loadWorld("{\"buttonHoldTicks\": " + held + "}").device().buttonHoldTicks());
  }

  @Test
  void everySettingHasItsNameAndDescription() throws IOException {
    final String lang =
        Files.readString(Path.of("src/main/resources/assets/hardwired/lang/en_us.json"));
    assertEquals(
        List.of(),
        HardwiredConfig.SPEC.missingLangKeys(
            JsonParser.parseString(lang).getAsJsonObject().keySet()));
  }
}
