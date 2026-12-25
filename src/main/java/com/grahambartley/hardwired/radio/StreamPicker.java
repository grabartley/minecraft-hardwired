package com.grahambartley.hardwired.radio;

import com.grahambartley.hardwired.block.SoundingBlockEntity;
import com.grahambartley.hardwired.config.RadioSettings;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class StreamPicker {

  public static final int MOST_STREAMS = 6;

  public record Candidate<T>(T source, double distance, double hearing) {

    public static <T> Candidate<T> at(T source, BlockPos pos, Vec3d listener, double hearing) {
      return new Candidate<>(source, Vec3d.ofCenter(pos).distanceTo(listener), hearing);
    }

    public static Candidate<SoundingBlockEntity> of(
        SoundingBlockEntity device, Vec3d listener, RadioSettings settings) {
      return at(device, device.getPos(), listener, device.hearing(settings));
    }

    public boolean isHeard() {
      return distance <= hearing;
    }
  }

  private StreamPicker() {}

  public static <T> List<T> nearest(Collection<Candidate<T>> candidates, int limit) {
    return candidates.stream()
        .filter(Candidate::isHeard)
        .sorted(Comparator.comparingDouble(Candidate::distance))
        .limit(limit)
        .map(Candidate::source)
        .toList();
  }
}
