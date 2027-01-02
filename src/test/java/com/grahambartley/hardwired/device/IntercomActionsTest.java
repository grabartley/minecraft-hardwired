package com.grahambartley.hardwired.device;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.grahambartley.hardwired.MinecraftBootstrap;
import com.grahambartley.hardwired.MockVisitor;
import com.grahambartley.hardwired.network.IntercomSayPayload;
import com.grahambartley.hardwired.registry.ModBlocks;
import java.util.List;
import net.minecraft.block.Blocks;
import net.minecraft.network.message.ChatVisibility;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

@ExtendWith(MinecraftBootstrap.class)
class IntercomActionsTest {

  private static final BlockPos INTERCOM = new BlockPos(3, 64, 3);
  private static final int START = 100;

  private final MockVisitor speaker = new MockVisitor().atTick(START);
  private final ServerPlayerEntity listener = mock(ServerPlayerEntity.class);

  @BeforeEach
  void placeIntercomWithAListenerBesideIt() {
    speaker.place(INTERCOM, ModBlocks.INTERCOM.getDefaultState(), null);
    when(speaker.player.getClientChatVisibility()).thenReturn(ChatVisibility.FULL);
    when(speaker.player.getDisplayName()).thenReturn(Text.literal("speaker"));
    when(listener.getClientChatVisibility()).thenReturn(ChatVisibility.FULL);
    when(listener.getPos()).thenReturn(Vec3d.ofCenter(INTERCOM));
    when(speaker.world.getPlayers()).thenReturn(List.of(listener));
  }

  private void say(String line) {
    IntercomActions.say(speaker.player, new IntercomSayPayload(INTERCOM, line));
  }

  private void expectHeard(int lines) {
    verify(listener, times(lines)).sendMessage(any(Text.class));
  }

  @ParameterizedTest(name = "speaker''s chat {0}, listener''s chat {1}: {2} heard")
  @CsvSource({"FULL,FULL,1", "HIDDEN,FULL,0", "FULL,SYSTEM,0", "FULL,HIDDEN,0"})
  void aLineFollowsTheChatSettingsOfBothSides(
      ChatVisibility speaking, ChatVisibility listening, int heard) {
    when(speaker.player.getClientChatVisibility()).thenReturn(speaking);
    when(listener.getClientChatVisibility()).thenReturn(listening);
    say("hello");
    expectHeard(heard);
  }

  @ParameterizedTest(name = "{0} blocks away: {1} heard")
  @CsvSource({"0,1", "1000,0"})
  void onlyPlayersInRangeHearALine(int distance, int heard) {
    when(listener.getPos()).thenReturn(Vec3d.ofCenter(INTERCOM.east(distance)));
    say("hello");
    expectHeard(heard);
  }

  @ParameterizedTest(name = "a second line {0} ticks later: {1} heard in all")
  @CsvSource({"0,1", "19,1", "20,2"})
  void aSecondLineTooSoonIsDropped(int gap, int heard) {
    say("hello");
    speaker.atTick(START + gap);
    say("again");
    expectHeard(heard);
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(
      value = MockVisitor.Bar.class,
      names = {"OUT_OF_REACH", "SPECTATOR", "PROTECTED_GROUND"})
  void aBarredPlayerSendsNothing(MockVisitor.Bar bar) {
    speaker.barred(bar);
    say("hello");
    expectHeard(0);
  }

  @Test
  void anotherBlockCarriesNoLine() {
    speaker.place(INTERCOM, Blocks.STONE.getDefaultState(), null);
    say("hello");
    expectHeard(0);
  }
}
