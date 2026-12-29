package com.grahambartley.hardwired.client.power;

import com.grahambartley.hardwired.block.SourceBlockEntity;
import com.grahambartley.hardwired.config.PowerSettings;
import com.grahambartley.hardwired.config.SoundSettings;
import com.grahambartley.hardwired.config.SyncedServerConfig;
import com.grahambartley.hardwired.network.HumLevelPayload;
import com.grahambartley.hardwired.power.PowerDials;
import com.grahambartley.hardwired.power.SourceKind;
import com.grahambartley.hardwired.registry.ModSounds;
import com.grahambartley.shared.config.client.api.ClientSettings;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.DoubleSupplier;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientBlockEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;

public final class PowerSounds {

  private static final int LOOP_REACH = 24;
  private static final int MOST_LOOPS = 8;
  private static final int SOLAR_TICK_GAP = 60;
  private static final float SOLAR_TICK_VOLUME = 0.05F;
  private static final float LOWEST_PITCH = 0.7F;
  private static final float PITCH_RISE = 0.9F;
  private static final float QUIETEST_LOOP = 0.04F;
  private static final float LOOP_RISE = 0.08F;
  private static final float LOUDEST_HUM = 0.1F;
  private static final float PERCENT = 100F;

  private static final Set<SourceBlockEntity> SOURCES = new HashSet<>();
  private static final Map<SourceBlockEntity, LoopSound> LOOPS = new HashMap<>();
  private static volatile int humLoad;
  private static HumSound hum;

  private static final class LoopSound extends MovingSoundInstance {
    private static final float FADE = 0.06F;
    private final SourceBlockEntity source;
    private boolean fading;

    LoopSound(SoundEvent event, SourceBlockEntity source, Random random) {
      super(event, SoundCategory.BLOCKS, random);
      this.source = source;
      BlockPos pos = source.getPos();
      this.x = pos.getX() + 0.5;
      this.y = pos.getY() + 0.5;
      this.z = pos.getZ() + 0.5;
      this.repeat = true;
      this.repeatDelay = 0;
      this.volume = 0F;
      this.pitch = loopPitch(source.workload());
    }

    void fadeOut() {
      fading = true;
    }

    @Override
    public boolean shouldAlwaysPlay() {
      return true;
    }

    @Override
    public void tick() {
      boolean running = !fading && source.isRunning() && !source.isRemoved();
      float targetVolume = running ? loopVolume(source.workload()) : 0F;
      float targetPitch = loopPitch(running ? source.workload() : 0);
      volume += Math.clamp(targetVolume - volume, -FADE, FADE);
      pitch += (targetPitch - pitch) * FADE * 2F;
      if (!running && volume <= 0F) {
        setDone();
      }
    }
  }

  private static final class HumSound extends MovingSoundInstance {
    private static final float RISE = 0.01F;
    private static final float FALL = 0.08F;
    private final DoubleSupplier level;

    HumSound(DoubleSupplier level, Random random) {
      super(ModSounds.ELECTRIC_HUM, SoundCategory.AMBIENT, random);
      this.level = level;
      this.repeat = true;
      this.repeatDelay = 0;
      this.relative = true;
      this.attenuationType = SoundInstance.AttenuationType.NONE;
      this.volume = 0F;
    }

    @Override
    public boolean shouldAlwaysPlay() {
      return true;
    }

    @Override
    public void tick() {
      float target = (float) level.getAsDouble();
      volume += Math.clamp(target - volume, -FALL, RISE);
      if (target <= 0F && volume <= 0F) {
        setDone();
      }
    }
  }

  private PowerSounds() {}

  public static void register() {
    ClientBlockEntityEvents.BLOCK_ENTITY_LOAD.register(
        (entity, world) -> {
          if (entity instanceof SourceBlockEntity source) {
            SOURCES.add(source);
          }
        });
    ClientBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register(
        (entity, world) -> {
          if (entity instanceof SourceBlockEntity source) {
            SOURCES.remove(source);
          }
        });
    ClientPlayNetworking.registerGlobalReceiver(
        HumLevelPayload.ID, (payload, context) -> humLoad = payload.load());
    ClientTickEvents.END_CLIENT_TICK.register(PowerSounds::tick);
  }

  private static void tick(MinecraftClient client) {
    if (client.world == null || client.player == null) {
      SOURCES.clear();
      LOOPS.clear();
      humLoad = 0;
      hum = null;
      return;
    }
    BlockPos listener = client.player.getBlockPos();
    List<SourceBlockEntity> heard =
        SOURCES.stream()
            .filter(SourceBlockEntity::isRunning)
            .filter(source -> source.getPos().isWithinDistance(listener, LOOP_REACH))
            .sorted(
                Comparator.comparingDouble(source -> source.getPos().getSquaredDistance(listener)))
            .limit(MOST_LOOPS)
            .toList();
    LOOPS.entrySet().removeIf(entry -> isSilent(client, entry.getValue()));
    LOOPS.forEach(
        (source, sound) -> {
          if (!heard.contains(source)) {
            sound.fadeOut();
          }
        });
    for (SourceBlockEntity source : heard) {
      SoundEvent loop = loopOf(source.kind());
      if (loop != null && !LOOPS.containsKey(source)) {
        LoopSound sound = new LoopSound(loop, source, client.world.getRandom());
        LOOPS.put(source, sound);
        client.getSoundManager().play(sound);
      } else if (source.kind() == SourceKind.SOLAR
          && (client.world.getTime() + source.getPos().hashCode()) % SOLAR_TICK_GAP == 0) {
        client.world.playSoundAtBlockCenter(
            source.getPos(),
            ModSounds.SOLAR_TICK,
            SoundCategory.BLOCKS,
            SOLAR_TICK_VOLUME,
            1F,
            false);
      }
    }
    PowerParticles.tick(client, heard);
    keepHumming(client);
  }

  private static boolean isSilent(MinecraftClient client, MovingSoundInstance sound) {
    return sound.isDone() || !client.getSoundManager().isPlaying(sound);
  }

  private static double humLevel() {
    PowerSettings power = SyncedServerConfig.get().power();
    return humVolume(
        humLoad,
        power.hum().humStartLoad(),
        power.hum().humFullLoad(),
        ClientSettings.value(SoundSettings.ELECTRIC_HUM));
  }

  private static void keepHumming(MinecraftClient client) {
    if (hum != null && isSilent(client, hum)) {
      hum = null;
    }
    if (hum == null && humLevel() > 0) {
      hum = new HumSound(PowerSounds::humLevel, client.world.getRandom());
      client.getSoundManager().play(hum);
    }
  }

  private static SoundEvent loopOf(SourceKind kind) {
    return switch (kind) {
      case CELL -> ModSounds.CELL_LOOP;
      case GENERATOR -> ModSounds.GENERATOR_LOOP;
      case DYNAMO -> ModSounds.DYNAMO_LOOP;
      case SOLAR -> null;
    };
  }

  static float humVolume(int load, int startLoad, int fullLoad, int settingPercent) {
    if (load <= startLoad || fullLoad <= startLoad) {
      return 0F;
    }
    float level = Math.min(1F, (load - startLoad) / (float) (fullLoad - startLoad));
    return LOUDEST_HUM * level * settingPercent / PERCENT;
  }

  static float loopPitch(int workload) {
    return LOWEST_PITCH + PITCH_RISE * PowerDials.gauge(workload);
  }

  static float loopVolume(int workload) {
    return QUIETEST_LOOP + LOOP_RISE * PowerDials.gauge(workload);
  }
}
