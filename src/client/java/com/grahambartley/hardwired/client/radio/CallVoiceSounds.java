package com.grahambartley.hardwired.client.radio;

import com.grahambartley.hardwired.config.SoundSettings;
import com.grahambartley.hardwired.network.CallVoicePayload;
import com.grahambartley.hardwired.radio.RadioTone;
import com.grahambartley.hardwired.radio.VoiceJitter;
import com.grahambartley.hardwired.registry.ModSounds;
import com.grahambartley.shared.config.client.api.ClientSettings;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.AudioStream;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundLoader;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;

public final class CallVoiceSounds {

  private record Playing(CallSound sound, VoiceJitter tap) {}

  private static final Map<BlockPos, Playing> PLAYING = new HashMap<>();

  private static final class CallSound extends MovingSoundInstance {

    private final VoiceJitter jitter;

    CallSound(VoiceJitter jitter, long seed) {
      super(ModSounds.TELEPHONE_VOICE, SoundCategory.VOICE, Random.create(seed));
      this.jitter = jitter;
      this.relative = true;
      this.attenuationType = SoundInstance.AttenuationType.NONE;
    }

    @Override
    public void tick() {}

    void silence() {
      setDone();
    }

    @Override
    public CompletableFuture<AudioStream> getAudioStream(
        SoundLoader loader, Identifier id, boolean repeatInstantly) {
      return CompletableFuture.completedFuture(
          new RadioToneStream(new VoiceStream(jitter), RadioTone.Band.TELEPHONE));
    }

    @Override
    public boolean shouldAlwaysPlay() {
      return true;
    }
  }

  private CallVoiceSounds() {}

  public static void register() {
    ClientPlayNetworking.registerGlobalReceiver(
        CallVoicePayload.ID, (payload, context) -> receive(context.client(), payload));
    ClientTickEvents.END_CLIENT_TICK.register(CallVoiceSounds::tick);
    ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> forgetAll(client));
  }

  static int playing() {
    return PLAYING.size();
  }

  private static void receive(MinecraftClient client, CallVoicePayload frame) {
    if (!ClientSettings.value(SoundSettings.HEAR_VOICE_CALLS)) {
      return;
    }
    BlockPos phone = frame.phone();
    VoiceFeed.receive(phone, frame.adpcm());
    if (!PLAYING.containsKey(phone)) {
      VoiceJitter tap = VoiceFeed.attach(phone);
      CallSound sound = new CallSound(tap, phone.asLong());
      PLAYING.put(phone, new Playing(sound, tap));
      client.getSoundManager().play(sound);
    }
  }

  private static void tick(MinecraftClient client) {
    Iterator<Map.Entry<BlockPos, Playing>> playing = PLAYING.entrySet().iterator();
    while (playing.hasNext()) {
      Map.Entry<BlockPos, Playing> entry = playing.next();
      if (!VoiceFeed.onAir(entry.getKey())
          || !ClientSettings.value(SoundSettings.HEAR_VOICE_CALLS)) {
        stop(client, entry.getKey(), entry.getValue());
        playing.remove();
      }
    }
  }

  private static void forgetAll(MinecraftClient client) {
    PLAYING.forEach((phone, playing) -> stop(client, phone, playing));
    PLAYING.clear();
  }

  private static void stop(MinecraftClient client, BlockPos phone, Playing playing) {
    playing.sound().silence();
    client.getSoundManager().stop(playing.sound());
    VoiceFeed.detach(phone, playing.tap());
  }
}
