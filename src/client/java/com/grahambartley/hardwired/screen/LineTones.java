package com.grahambartley.hardwired.screen;

import com.grahambartley.hardwired.config.SoundSettings;
import com.grahambartley.hardwired.phone.LineStatus;
import com.grahambartley.hardwired.phone.RingCadence;
import com.grahambartley.hardwired.registry.ModSounds;
import com.grahambartley.shared.config.client.api.ClientSettings;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;

final class LineTones {

  enum Tone {
    NONE,
    DIAL,
    RINGBACK,
    BUSY
  }

  private static final int BUSY_TICKS = 10;
  private static final int DIAL_TICKS = 20;
  private static final double LINE_HISS = 0.12;

  private static final class Hiss extends MovingSoundInstance {
    private final DoubleSupplier loudness;
    private final BooleanSupplier live;

    Hiss(DoubleSupplier loudness, BooleanSupplier live) {
      super(ModSounds.RADIO_HISS, SoundCategory.BLOCKS, SoundInstance.createRandom());
      this.loudness = loudness;
      this.live = live;
      repeat = true;
      relative = true;
      attenuationType = AttenuationType.NONE;
      volume = (float) loudness.getAsDouble();
    }

    @Override
    public void tick() {
      if (!live.getAsBoolean()) {
        setDone();
        return;
      }
      volume = (float) loudness.getAsDouble();
    }
  }

  private long ticks;
  private LineStatus playing;
  private Hiss hiss;

  static Tone toneAt(LineStatus status, long ticks) {
    if (status == LineStatus.RINGING_OUT && RingCadence.strokeStarting(ticks, false) > 0) {
      return Tone.RINGBACK;
    }
    if (status == LineStatus.DIAL_TONE && ticks % DIAL_TICKS == 0) {
      return Tone.DIAL;
    }
    return status == LineStatus.BUSY && ticks % BUSY_TICKS == 0 ? Tone.BUSY : Tone.NONE;
  }

  static double hissLoudness(int noisePercent) {
    return LINE_HISS * noisePercent / 100.0;
  }

  void tick(MinecraftClient client, LineStatus status) {
    if (status != playing) {
      playing = status;
      ticks = 0;
    }
    if (status == LineStatus.CONNECTED
        && (hiss == null || !client.getSoundManager().isPlaying(hiss))) {
      hiss =
          new Hiss(
              () -> hissLoudness(ClientSettings.value(SoundSettings.RADIO_NOISE)),
              () -> playing == LineStatus.CONNECTED);
      client.getSoundManager().play(hiss);
    }
    switch (toneAt(status, ticks)) {
      case DIAL -> play(client, ModSounds.TELEPHONE_DIAL_TONE);
      case RINGBACK -> play(client, ModSounds.TELEPHONE_RINGBACK);
      case BUSY -> play(client, ModSounds.TELEPHONE_BUSY);
      case NONE -> {}
    }
    ticks++;
  }

  void stop(MinecraftClient client) {
    playing = null;
    if (hiss != null) {
      client.getSoundManager().stop(hiss);
      hiss = null;
    }
  }

  static void play(MinecraftClient client, SoundEvent sound) {
    client.getSoundManager().play(PositionedSoundInstance.master(sound, 1F));
  }
}
