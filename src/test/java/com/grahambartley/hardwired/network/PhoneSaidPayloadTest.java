package com.grahambartley.hardwired.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.hardwired.MinecraftBootstrap;
import io.netty.buffer.Unpooled;
import java.util.stream.Stream;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

@ExtendWith(MinecraftBootstrap.class)
class PhoneSaidPayloadTest {

  static Stream<PhoneSaidPayload> lines() {
    return Stream.of(
        new PhoneSaidPayload(new BlockPos(3, 64, -2), Text.literal("hello")),
        new PhoneSaidPayload(
            BlockPos.ORIGIN,
            Text.literal("<Alice> ").append(Text.literal("hi").formatted(Formatting.GRAY))),
        new PhoneSaidPayload(
            new BlockPos(-30, 120, 9), Text.translatable("device.hardwired.too_fast")));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("lines")
  void aLineSurvivesTheWire(PhoneSaidPayload payload) {
    RegistryByteBuf buffer = new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.EMPTY);
    PhoneSaidPayload.CODEC.encode(buffer, payload);
    assertEquals(payload, PhoneSaidPayload.CODEC.decode(buffer));
  }
}
