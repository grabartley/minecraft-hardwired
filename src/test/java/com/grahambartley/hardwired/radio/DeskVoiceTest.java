package com.grahambartley.hardwired.radio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.grahambartley.hardwired.MinecraftBootstrap;
import com.grahambartley.hardwired.MockVisitor;
import com.grahambartley.hardwired.advancement.ModCriteria;
import com.grahambartley.hardwired.block.BroadcastDeskBlockEntity;
import com.grahambartley.hardwired.block.SoundingBlockEntity;
import com.grahambartley.hardwired.config.HardwiredConfig;
import com.grahambartley.hardwired.config.RadioSettings;
import com.grahambartley.hardwired.device.DeviceStatus;
import com.grahambartley.hardwired.network.VoiceFramePayload;
import com.grahambartley.hardwired.registry.ModBlocks;
import com.grahambartley.hardwired.wire.WiredWorld;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;

@ExtendWith(MinecraftBootstrap.class)
class DeskVoiceTest {

  private static final BlockPos DESK = new BlockPos(3, 64, 3);
  private static final BlockPos RADIO = new BlockPos(40, 64, 3);
  private static final RadioSettings SETTINGS = mock(RadioSettings.class);

  private static SoundingBlockEntity device(int x, int hearing) {
    SoundingBlockEntity device = mock(SoundingBlockEntity.class);
    when(device.getPos()).thenReturn(new BlockPos(x, 0, 0));
    when(device.hearing(SETTINGS)).thenReturn(hearing);
    return device;
  }

  @ParameterizedTest(name = "a listener at {0},{1},{2} is reached: {3}")
  @CsvSource({
    "0.5,0.5,0.5,true",
    "-23.5,0.5,0.5,true",
    "-23.6,0.5,0.5,false",
    "0.5,0.5,24.5,true",
    "100.5,0.5,0.5,true",
    "164.5,0.5,0.5,true",
    "164.6,0.5,0.5,false"
  })
  void aListenerIsReachedByAnyDeviceInItsOwnHearing(double x, double y, double z, boolean reached) {
    List<SoundingBlockEntity> devices = List.of(device(0, 24), device(100, 64));
    assertEquals(reached, DeskVoice.hearsAny(devices, new Vec3d(x, y, z), SETTINGS));
  }

  @ParameterizedTest(name = "nobody at {0}")
  @ValueSource(doubles = {0.5, 1000})
  void noDevicesReachNobody(double x) {
    assertFalse(DeskVoice.hearsAny(List.of(), new Vec3d(x, 0.5, 0.5), SETTINGS));
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(
      value = MockVisitor.Bar.class,
      names = {"OUT_OF_REACH", "SPECTATOR"})
  void aFrameFromASpectatorOrADistantPlayerNeverReadsTheWorld(MockVisitor.Bar bar) {
    MockVisitor visitor = new MockVisitor().barred(bar);
    DeskVoice.frame(
        visitor.player, new VoiceFramePayload(DESK, new byte[VoiceFormat.MOST_FRAME_BYTES]));
    verifyNoInteractions(visitor.world);
  }

  @ParameterizedTest(name = "a Radio is tuned in: {0}")
  @ValueSource(booleans = {true, false})
  void speakingCountsOnlyWithARadioTunedIn(boolean tuned) {
    MockVisitor speaker = speakerOnTheAir();
    tuneIn(speaker, tuned);
    speak(speaker, VoiceFormat.MOST_FRAME_BYTES);
    assertEquals(tuned, speaker.earned(ModCriteria.LIVE_MIC));
  }

  @Test
  void aVoiceReachesPlayersNearARadioButNotTheSpeaker() {
    MockVisitor speaker = speakerOnTheAir();
    tuneIn(speaker, true);
    ServerPlayerEntity near = playerAt(0);
    ServerPlayerEntity far = playerAt(300);
    when(speaker.player.getPos()).thenReturn(Vec3d.ofCenter(RADIO));
    when(speaker.world.getPlayers(any()))
        .thenAnswer(
            call ->
                Stream.of(speaker.player, near, far)
                    .filter(call.<Predicate<ServerPlayerEntity>>getArgument(0))
                    .toList());
    assertEquals(List.of(near), DeskVoice.listeners(speaker.world, DESK, speaker.player));
  }

  private static ServerPlayerEntity playerAt(int distance) {
    ServerPlayerEntity player = mock(ServerPlayerEntity.class);
    when(player.getPos()).thenReturn(Vec3d.ofCenter(RADIO.east(distance)));
    return player;
  }

  @ParameterizedTest(name = "{0}, voice broadcasts {1}: takes the mic {2}")
  @CsvSource({"RUNNING,true,true", "READY,true,false", "RUNNING,false,false"})
  void theMicIsTakenOnlyOnTheAirWithVoiceBroadcastsOn(
      DeviceStatus status, boolean broadcasts, boolean taken) {
    MockVisitor player = new MockVisitor();
    BroadcastDeskBlockEntity desk = deskWith(new DeskMic(), status);
    withVoiceBroadcasts(broadcasts, () -> DeskVoice.take(player.player, desk));
    verify(desk, times(taken ? 1 : 0)).takeMic(eq(player.player.getUuid()), anyLong());
  }

  @ParameterizedTest(name = "{0}, voice broadcasts {1}, holds the mic {2}, {3} bytes: goes out {4}")
  @CsvSource({
    "RUNNING,true,true,803,true",
    "READY,true,true,803,false",
    "RUNNING,false,true,803,false",
    "RUNNING,true,false,803,false",
    "RUNNING,true,true,804,false"
  })
  void aFrameGoesOutOnlyWhenEveryRuleHolds(
      DeviceStatus status, boolean broadcasts, boolean holdsMic, int bytes, boolean goesOut) {
    MockVisitor speaker = speakerAt(status, holdsMic);
    tuneIn(speaker, true);
    withVoiceBroadcasts(broadcasts, () -> speak(speaker, bytes));
    assertEquals(goesOut, speaker.earned(ModCriteria.LIVE_MIC));
  }

  private static void withVoiceBroadcasts(boolean on, Runnable action) {
    HardwiredConfig config = mock(HardwiredConfig.class);
    RadioSettings radio = mock(RadioSettings.class);
    when(config.radio()).thenReturn(radio);
    when(radio.voiceBroadcasts()).thenReturn(on);
    try (MockedStatic<HardwiredConfig> settings = mockStatic(HardwiredConfig.class)) {
      settings.when(HardwiredConfig::current).thenReturn(config);
      action.run();
    }
  }

  private static void speak(MockVisitor speaker, int bytes) {
    DeskVoice.frame(speaker.player, new VoiceFramePayload(DESK, new byte[bytes]));
  }

  private static MockVisitor speakerOnTheAir() {
    return speakerAt(DeviceStatus.RUNNING, true);
  }

  private static MockVisitor speakerAt(DeviceStatus status, boolean holdsMic) {
    MockVisitor speaker = new MockVisitor().watchFor(ModCriteria.LIVE_MIC);
    DeskMic mic = new DeskMic();
    UUID holder = holdsMic ? speaker.player.getUuid() : new UUID(1, 1);
    mic.take(holder, Util.getMeasuringTimeMs());
    speaker.place(DESK, ModBlocks.BROADCAST_DESK.getDefaultState(), deskWith(mic, status));
    return speaker;
  }

  private static BroadcastDeskBlockEntity deskWith(DeskMic mic, DeviceStatus status) {
    BroadcastDeskBlockEntity desk = mock(BroadcastDeskBlockEntity.class);
    when(desk.status()).thenReturn(status);
    when(desk.mic()).thenReturn(mic);
    return desk;
  }

  private static void tuneIn(MockVisitor speaker, boolean tuned) {
    StationRegistry stations = new StationRegistry();
    when(((WiredWorld) speaker.world).hardwired$stations()).thenReturn(stations);
    if (tuned) {
      SoundingBlockEntity radio = mock(SoundingBlockEntity.class);
      when(radio.getPos()).thenReturn(RADIO);
      when(radio.hearing(any())).thenReturn(24);
      stations.retune(radio, null, DESK);
    }
  }
}
