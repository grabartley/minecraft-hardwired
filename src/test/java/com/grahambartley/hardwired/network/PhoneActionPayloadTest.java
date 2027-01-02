package com.grahambartley.hardwired.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.hardwired.device.IntercomLine;
import java.util.stream.Stream;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class PhoneActionPayloadTest {

  static Stream<PhoneActionPayload> actions() {
    BlockPos phone = new BlockPos(4, 70, -9);
    return Stream.of(
        PhoneActionPayload.dial(phone, 105),
        PhoneActionPayload.hangUp(phone),
        PhoneActionPayload.say(phone, "a".repeat(IntercomLine.MAX_LENGTH)));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("actions")
  void everyActionSurvivesTheWire(PhoneActionPayload payload) {
    assertEquals(payload, PayloadWire.roundTrip(PhoneActionPayload.CODEC, payload));
  }

  @ParameterizedTest(name = "{0} characters")
  @ValueSource(ints = {IntercomLine.MAX_LENGTH + 1, 4096})
  void aLineOverTheLimitIsRefused(int length) {
    PhoneActionPayload payload = PhoneActionPayload.say(BlockPos.ORIGIN, "a".repeat(length));
    PayloadWire.assertRefused(PhoneActionPayload.CODEC, payload);
  }
}
