package com.grahambartley.hardwired.client.radio;

import com.grahambartley.hardwired.block.SoundingBlockEntity;
import com.grahambartley.hardwired.config.RadioSettings;
import com.grahambartley.hardwired.config.SoundSettings;
import com.grahambartley.hardwired.config.SyncedServerConfig;
import com.grahambartley.hardwired.device.DeviceStatus;
import com.grahambartley.hardwired.radio.Frequency;
import com.grahambartley.hardwired.radio.ReceptionMix;
import com.grahambartley.hardwired.radio.StreamPicker;
import com.grahambartley.hardwired.registry.ModSounds;
import com.grahambartley.shared.config.client.api.ClientSettings;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.DoubleSupplier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

final class StaticSounds {

  private static final int MOST_NOISES = 12;
  private static final double FAINTEST_HISS = 0.01;

  private static final Map<SoundingBlockEntity, Noise> HISSES = new HashMap<>();
  private static final CrackleSchedule<BlockPos> CRACKLES = new CrackleSchedule<>();
  private static final Map<SoundingBlockEntity, Integer> DIALS = new HashMap<>();
  private static final Map<SoundingBlockEntity, Long> LAST_SWEEP = new HashMap<>();

  private static final class Noise extends DeviceSoundInstance {
    Noise(
        SoundEvent noise,
        BlockPos pos,
        int hearing,
        long seed,
        boolean looping,
        DoubleSupplier loudness) {
      super(noise, pos, hearing, seed, false, loudness);
      this.repeat = looping;
    }
  }

  private StaticSounds() {}

  static void tick(
      MinecraftClient client,
      Collection<SoundingBlockEntity> devices,
      Vec3d listener,
      boolean audible) {
    List<SoundingBlockEntity> heard = audible ? noisyNear(devices, listener) : List.of();
    Set<SoundingBlockEntity> hissing = new HashSet<>();
    for (SoundingBlockEntity device : heard) {
      if (hissLoudness(device) > FAINTEST_HISS) {
        hissing.add(device);
      }
    }
    Iterator<Map.Entry<SoundingBlockEntity, Noise>> hisses = HISSES.entrySet().iterator();
    while (hisses.hasNext()) {
      Map.Entry<SoundingBlockEntity, Noise> entry = hisses.next();
      if (!hissing.contains(entry.getKey())) {
        entry.getValue().silence();
        client.getSoundManager().stop(entry.getValue());
        hisses.remove();
      }
    }
    hissing.forEach(device -> keepHissing(client, device));
    long now = client.world.getTime();
    Map<BlockPos, List<SoundingBlockEntity>> stations =
        CrackleSchedule.byStation(
            heard, SoundingBlockEntity::station, device -> device.status() == DeviceStatus.RUNNING);
    Random random = client.world.getRandom();
    for (BlockPos station :
        CRACKLES.due(stations, SoundingBlockEntity::strength, now, random::nextDouble)) {
      long seed = random.nextLong();
      stations.get(station).forEach(device -> crackle(client, device, seed));
    }
    watchDials(client, devices, new HashSet<>(heard), now);
  }

  static void forgetAll(MinecraftClient client) {
    HISSES
        .values()
        .forEach(
            hiss -> {
              hiss.silence();
              client.getSoundManager().stop(hiss);
            });
    HISSES.clear();
    CRACKLES.clear();
    DIALS.clear();
    LAST_SWEEP.clear();
  }

  private static List<SoundingBlockEntity> noisyNear(
      Collection<SoundingBlockEntity> devices, Vec3d listener) {
    RadioSettings settings = SyncedServerConfig.get().radio();
    return StreamPicker.nearest(
        devices.stream()
            .filter(device -> device.status() == DeviceStatus.RUNNING || device.hisses())
            .map(device -> StreamPicker.Candidate.of(device, listener, settings))
            .toList(),
        MOST_NOISES);
  }

  private static int noise() {
    return ClientSettings.value(SoundSettings.RADIO_NOISE);
  }

  private static double hissLoudness(SoundingBlockEntity device) {
    return device.status() == DeviceStatus.RUNNING
        ? ReceptionMix.stationHiss(device.volume(), noise(), device.strength())
        : ReceptionMix.emptyDialHiss(device.volume(), noise());
  }

  private static void keepHissing(MinecraftClient client, SoundingBlockEntity device) {
    Noise current = HISSES.get(device);
    if (current != null && client.getSoundManager().isPlaying(current)) {
      return;
    }
    Noise hiss =
        noise(
            device,
            ModSounds.RADIO_HISS,
            client.world.getRandom().nextLong(),
            true,
            () -> hissLoudness(device));
    HISSES.put(device, hiss);
    client.getSoundManager().play(hiss);
  }

  private static void crackle(MinecraftClient client, SoundingBlockEntity device, long seed) {
    double loudness = ReceptionMix.crackle(device.volume(), noise(), device.strength());
    client
        .getSoundManager()
        .play(noise(device, ModSounds.RADIO_CRACKLE, seed, false, () -> loudness));
  }

  private static void watchDials(
      MinecraftClient client,
      Collection<SoundingBlockEntity> devices,
      Set<SoundingBlockEntity> heard,
      long now) {
    DIALS.keySet().retainAll(new HashSet<>(devices));
    LAST_SWEEP.keySet().retainAll(new HashSet<>(devices));
    for (SoundingBlockEntity device : devices) {
      Integer dial = DIALS.put(device, device.dial());
      if (dial != null
          && dial >= Frequency.MIN
          && dial != device.dial()
          && heard.contains(device)
          && now - LAST_SWEEP.getOrDefault(device, Long.MIN_VALUE / 2)
              >= CrackleSchedule.SWEEP_GAP_TICKS) {
        LAST_SWEEP.put(device, now);
        double loudness = ReceptionMix.sweep(device.volume(), noise());
        client
            .getSoundManager()
            .play(
                noise(
                    device,
                    ModSounds.RADIO_SWEEP,
                    client.world.getRandom().nextLong(),
                    false,
                    () -> loudness));
      }
    }
  }

  private static Noise noise(
      SoundingBlockEntity device,
      SoundEvent event,
      long seed,
      boolean looping,
      DoubleSupplier loudness) {
    return new Noise(
        event,
        device.getPos(),
        device.hearing(SyncedServerConfig.get().radio()),
        seed,
        looping,
        loudness);
  }
}
