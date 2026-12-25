package com.grahambartley.hardwired.client.radio;

import com.grahambartley.hardwired.radio.AdpcmCodec;
import com.grahambartley.hardwired.radio.VoiceFormat;
import com.grahambartley.hardwired.radio.VoiceJitter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

final class VoiceFeed {

  private static final Map<BlockPos, Channel> CHANNELS = new HashMap<>();

  static final class Channel {
    private static final long TAIL_MILLIS = 2000;
    private static final int RECENT_FRAMES = 3;
    private static final int PREFILL_BYTES = VoiceFormat.millisToBytes(350);
    private static final int MOST_BYTES = VoiceFormat.millisToBytes(1500);
    private final List<VoiceJitter> taps = new ArrayList<>();
    private final Deque<byte[]> recent = new ArrayDeque<>();
    private long lastFrame = -TAIL_MILLIS;

    void receive(byte[] pcm, long nowMillis) {
      lastFrame = nowMillis;
      recent.addLast(pcm);
      if (recent.size() > RECENT_FRAMES) {
        recent.removeFirst();
      }
      taps.forEach(tap -> tap.offer(pcm));
    }

    boolean onAir(long nowMillis) {
      return nowMillis - lastFrame < TAIL_MILLIS;
    }

    VoiceJitter attach() {
      VoiceJitter tap = new VoiceJitter(PREFILL_BYTES, MOST_BYTES);
      recent.forEach(tap::offer);
      taps.add(tap);
      return tap;
    }

    void detach(VoiceJitter tap) {
      taps.remove(tap);
    }
  }

  private VoiceFeed() {}

  static void receive(BlockPos source, byte[] adpcm) {
    byte[] pcm = VoiceFormat.toBytes(AdpcmCodec.decode(adpcm));
    CHANNELS.computeIfAbsent(source, key -> new Channel()).receive(pcm, Util.getMeasuringTimeMs());
  }

  static boolean onAir(@Nullable BlockPos desk) {
    Channel channel = desk == null ? null : CHANNELS.get(desk);
    return channel != null && channel.onAir(Util.getMeasuringTimeMs());
  }

  static VoiceJitter attach(BlockPos desk) {
    return CHANNELS.computeIfAbsent(desk, station -> new Channel()).attach();
  }

  static void detach(BlockPos desk, VoiceJitter tap) {
    Channel channel = CHANNELS.get(desk);
    if (channel != null) {
      channel.detach(tap);
    }
  }

  static void clear() {
    CHANNELS.clear();
  }
}
