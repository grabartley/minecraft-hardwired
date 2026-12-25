package com.grahambartley.hardwired.radio;

import com.grahambartley.hardwired.block.SoundingBlockEntity;
import com.grahambartley.hardwired.wire.WiredWorld;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

public final class StationRegistry {

  private final Map<BlockPos, Station> stations = new LinkedHashMap<>();
  private final Map<BlockPos, Set<SoundingBlockEntity>> tuned = new HashMap<>();

  public static StationRegistry of(ServerWorld world) {
    return ((WiredWorld) world).hardwired$stations();
  }

  public Collection<Station> stations() {
    return Collections.unmodifiableCollection(stations.values());
  }

  public Set<SoundingBlockEntity> tunedTo(BlockPos desk) {
    return Collections.unmodifiableSet(tuned.getOrDefault(desk, Set.of()));
  }

  public void retune(SoundingBlockEntity device, @Nullable BlockPos from, @Nullable BlockPos to) {
    if (Objects.equals(from, to)) {
      return;
    }
    if (from != null) {
      leave(device, from);
    }
    if (to != null) {
      tuned.computeIfAbsent(to.toImmutable(), desk -> new HashSet<>()).add(device);
    }
  }

  private void leave(SoundingBlockEntity device, BlockPos desk) {
    Set<SoundingBlockEntity> devices = tuned.get(desk);
    if (devices != null && devices.remove(device) && devices.isEmpty()) {
      tuned.remove(desk);
    }
  }

  public boolean publish(Station station) {
    Station before = stations.put(station.desk().toImmutable(), station);
    return before != null && station.reach() < before.reach();
  }

  public boolean withdraw(BlockPos desk) {
    return stations.remove(desk) != null;
  }

  public boolean towerUsedByAnother(BlockPos towerFoot, BlockPos desk) {
    return stations.values().stream()
        .anyMatch(station -> station.towerFoot().equals(towerFoot) && !station.desk().equals(desk));
  }
}
