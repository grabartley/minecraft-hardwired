package com.grahambartley.hardwired.radio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.grahambartley.hardwired.MinecraftBootstrap;
import com.grahambartley.hardwired.MockVisitor;
import com.grahambartley.hardwired.block.SoundingBlockEntity;
import com.grahambartley.hardwired.config.RadioSettings;
import com.grahambartley.hardwired.network.VoiceFramePayload;
import java.util.List;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrap.class)
class DeskVoiceTest {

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
        visitor.player,
        new VoiceFramePayload(new BlockPos(3, 64, 3), new byte[VoiceFormat.MOST_FRAME_BYTES]));
    verifyNoInteractions(visitor.world);
  }
}
