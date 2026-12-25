package com.grahambartley.hardwired.client.radio;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleSupplier;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

final class CrackleSchedule<S> {
  static final int SWEEP_GAP_TICKS = 16;
  private static final double FULL_SIGNAL_GAP_TICKS = 600;
  private static final double NO_SIGNAL_GAP_TICKS = 100;
  private static final double SHORTEST_SHARE = 0.5;

  private final Map<S, Long> next = new HashMap<>();

  static <D, S> Map<S, List<D>> byStation(
      Collection<D> devices, Function<D, S> station, Predicate<D> receiving) {
    Map<S, List<D>> stations = new HashMap<>();
    for (D device : devices) {
      S tuned = station.apply(device);
      if (tuned != null && receiving.test(device)) {
        stations.computeIfAbsent(tuned, key -> new ArrayList<>()).add(device);
      }
    }
    return stations;
  }

  <D> List<S> due(
      Map<S, List<D>> stations, ToDoubleFunction<D> strength, long now, DoubleSupplier roll) {
    next.keySet().retainAll(stations.keySet());
    List<S> firing = new ArrayList<>();
    stations.forEach(
        (station, tuned) -> {
          Long due = next.get(station);
          if (due != null && now >= due) {
            firing.add(station);
          }
          if (due == null || now >= due) {
            double strongest = tuned.stream().mapToDouble(strength).max().orElse(0);
            next.put(station, now + gapTicks(strongest, roll.getAsDouble()));
          }
        });
    return firing;
  }

  void clear() {
    next.clear();
  }

  static int gapTicks(double strength, double unitRandom) {
    double signal = Math.clamp(strength, 0, 1);
    double mean = NO_SIGNAL_GAP_TICKS + (FULL_SIGNAL_GAP_TICKS - NO_SIGNAL_GAP_TICKS) * signal;
    return (int) Math.round(mean * (SHORTEST_SHARE + Math.clamp(unitRandom, 0, 1)));
  }
}
