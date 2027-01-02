package com.grahambartley.hardwired.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LiftChoosePayloadTest {

  @ParameterizedTest(name = "level {0}")
  @ValueSource(ints = {-64, 0, 319})
  void aChoiceSurvivesTheWire(int level) {
    LiftChoosePayload payload = new LiftChoosePayload(new BlockPos(1, 2, 3), level);
    assertEquals(payload, PayloadWire.roundTrip(LiftChoosePayload.CODEC, payload));
  }
}
