package com.grahambartley.hardwired.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.EncoderException;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.registry.DynamicRegistryManager;

public final class PayloadWire {

  private PayloadWire() {}

  public static <T> T roundTrip(PacketCodec<RegistryByteBuf, T> codec, T payload) {
    RegistryByteBuf buffer = buffer();
    codec.encode(buffer, payload);
    T decoded = codec.decode(buffer);
    assertEquals(0, buffer.readableBytes());
    return decoded;
  }

  public static <T> void assertRefused(PacketCodec<RegistryByteBuf, T> codec, T payload) {
    assertThrows(EncoderException.class, () -> codec.encode(buffer(), payload));
  }

  private static RegistryByteBuf buffer() {
    return new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.EMPTY);
  }
}
