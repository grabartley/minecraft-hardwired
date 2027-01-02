package com.grahambartley.hardwired.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class HumLevelPayloadTest {

  @ParameterizedTest(name = "load {0}")
  @ValueSource(ints = {0, 1, 128, 4096})
  void survivesTheWire(int load) {
    assertEquals(
        new HumLevelPayload(load),
        PayloadWire.roundTrip(HumLevelPayload.CODEC, new HumLevelPayload(load)));
  }
}
