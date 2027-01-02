package com.grahambartley.hardwired.device;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import com.grahambartley.hardwired.MinecraftBootstrap;
import com.grahambartley.hardwired.MockVisitor;
import java.util.Optional;
import net.minecraft.network.message.ChatVisibility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrap.class)
class DeviceChatTest {

  private static final int START = 100;

  private final MockVisitor visitor = new MockVisitor().atTick(START);
  private final DeviceChat chat = new DeviceChat();

  @BeforeEach
  void openChat() {
    when(visitor.player.getClientChatVisibility()).thenReturn(ChatVisibility.FULL);
  }

  @ParameterizedTest(name = "chat {0}: sends {1}, reads {2}")
  @CsvSource({"FULL,true,true", "SYSTEM,true,false", "HIDDEN,false,false"})
  void chatSettingsDecideWhoSendsAndWhoReads(
      ChatVisibility visibility, boolean sends, boolean reads) {
    when(visitor.player.getClientChatVisibility()).thenReturn(visibility);
    assertEquals(sends, chat.accept(visitor.player, "hello").isPresent());
    assertEquals(reads, DeviceChat.reads(visitor.player));
  }

  @ParameterizedTest(name = "a second line {0} ticks later is sent: {1}")
  @CsvSource({"0,false", "19,false", "20,true"})
  void aSecondLineTooSoonIsRefused(int gap, boolean sent) {
    chat.accept(visitor.player, "hello");
    visitor.atTick(START + gap);
    assertEquals(sent, chat.accept(visitor.player, "again").isPresent());
  }

  @ParameterizedTest(name = "[{0}]")
  @ValueSource(strings = {"", "   "})
  void anEmptyLineIsNotSentAndDoesNotHoldUpTheNext(String empty) {
    assertEquals(Optional.empty(), chat.accept(visitor.player, empty));
    assertEquals(Optional.of("hello"), chat.accept(visitor.player, " hello "));
  }
}
