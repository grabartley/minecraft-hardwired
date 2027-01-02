package com.grahambartley.hardwired.phone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.grahambartley.hardwired.MinecraftBootstrap;
import com.grahambartley.hardwired.MockVisitor;
import com.grahambartley.hardwired.config.HardwiredConfig;
import com.grahambartley.hardwired.config.PhoneSettings;
import com.grahambartley.hardwired.network.CallVoicePayload;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.MockedStatic;

@ExtendWith(MinecraftBootstrap.class)
class CallVoiceTest {

  private static final UUID ALICE = new UUID(0, 1);
  private static final UUID BOB = new UUID(0, 2);
  private static final UUID CAROL = new UUID(0, 3);
  private static final UUID STRANGER = new UUID(0, 9);

  private static Map<Long, UUID> members() {
    Map<Long, UUID> members = new LinkedHashMap<>();
    members.put(1L, ALICE);
    members.put(2L, BOB);
    members.put(3L, CAROL);
    return members;
  }

  private static UUID player(String name) {
    return switch (name) {
      case "alice" -> ALICE;
      case "bob" -> BOB;
      default -> STRANGER;
    };
  }

  @ParameterizedTest(name = "{0} on phone {1}")
  @CsvSource({
    "alice,1,true,true,803,2",
    "bob,2,true,true,4,2",
    "alice,2,true,true,803,0",
    "stranger,1,true,true,803,0",
    "alice,1,false,true,803,0",
    "alice,1,true,false,803,0",
    "alice,1,true,true,3,0",
    "alice,1,true,true,804,0"
  })
  void aFrameReachesEveryoneElseOnTheCallOnlyWhenEveryRuleHolds(
      String speaker, long phone, boolean connected, boolean voice, int bytes, int heard) {
    List<UUID> audience =
        CallVoice.audienceOf(members(), connected, phone, player(speaker), voice, bytes);
    assertEquals(heard, audience.size());
    assertEquals(false, audience.contains(player(speaker)));
  }

  @ParameterizedTest(name = "voice calls {0}: {1} hear it")
  @CsvSource({"true,1", "false,0"})
  void theServerSettingTurnsVoiceCallsOff(boolean voiceCalls, int heard) {
    MockVisitor speaker = new MockVisitor();
    UUID speaking = speaker.player.getUuid();
    BlockPos phone = new BlockPos(3, 64, 3);
    Call call = mock(Call.class);
    when(call.isConnected()).thenReturn(true);
    when(call.members()).thenReturn(Map.of(phone.asLong(), speaking, phone.up().asLong(), BOB));
    Switchboard switchboard = mock(Switchboard.class);
    when(switchboard.callOf(phone.asLong())).thenReturn(Optional.of(call));
    HardwiredConfig config = mock(HardwiredConfig.class);
    PhoneSettings settings = mock(PhoneSettings.class);
    when(config.phone()).thenReturn(settings);
    when(settings.voiceCalls()).thenReturn(voiceCalls);
    CallVoicePayload frame = new CallVoicePayload(phone, new byte[803]);
    try (MockedStatic<HardwiredConfig> configs = mockStatic(HardwiredConfig.class);
        MockedStatic<Switchboard> boards = mockStatic(Switchboard.class)) {
      configs.when(HardwiredConfig::current).thenReturn(config);
      boards.when(() -> Switchboard.of(speaker.world)).thenReturn(switchboard);
      assertEquals(heard, CallVoice.audience(speaker.player, frame).size());
    }
  }
}
