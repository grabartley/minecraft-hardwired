package com.grahambartley.hardwired.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DeviceInspectPayloadTest {

  @ParameterizedTest(name = "{0} {1} {2}")
  @CsvSource({"0,0,0", "100,-60,-3000"})
  void survivesTheWire(int x, int y, int z) {
    DeviceInspectPayload payload = new DeviceInspectPayload(new BlockPos(x, y, z));
    assertEquals(payload, PayloadWire.roundTrip(DeviceInspectPayload.CODEC, payload));
  }
}
