package com.grahambartley.hardwired.client.glow;

import com.grahambartley.hardwired.light.Glow;
import com.grahambartley.hardwired.light.GlowSource;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Supplier;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class GlowTracker {

  private static final Logger LOGGER = LoggerFactory.getLogger(GlowTracker.class);
  private static final int CHUNK_RADIUS = 4;
  private static final int MAX_GLOWS = 64;
  private static final int CHECK_TICKS = 5;
  private static final int REBUILD_TICKS = 20;

  private final BuildSlot<GlowMesh> slot = new BuildSlot<>(GlowMesh.EMPTY);
  private final GlowClock clock = new GlowClock(CHECK_TICKS, REBUILD_TICKS);
  private List<Glow> shown = List.of();
  private ClientWorld world;

  static final class BuildSlot<T> {
    private final T empty;
    private T current;
    private CompletableFuture<T> pending;

    BuildSlot(T empty) {
      this.empty = empty;
      this.current = empty;
    }

    T current() {
      if (pending != null && pending.isDone()) {
        current = pending.join();
        pending = null;
      }
      return current;
    }

    boolean isBusy() {
      return pending != null;
    }

    void build(Supplier<T> task, Executor executor) {
      pending = CompletableFuture.supplyAsync(task, executor);
    }

    void clear() {
      current = empty;
      pending = null;
    }
  }

  GlowMesh mesh(ClientWorld current, BlockPos center) {
    if (current != world) {
      clear();
      world = current;
    }
    GlowMesh mesh = slot.current();
    if (!slot.isBusy() && clock.checkDue(world.getTime())) {
      refresh(center);
    }
    return mesh;
  }

  void clear() {
    world = null;
    clock.reset();
    shown = List.of();
    slot.clear();
  }

  private void refresh(BlockPos center) {
    List<Glow> glows = nearest(glowsAround(center), center, MAX_GLOWS);
    if (clock.rebuildDue(world.getTime(), !glows.equals(shown))) {
      shown = glows;
      GlowMesh.Surfaces surfaces = new WorldGlowSurfaces(world);
      slot.build(() -> buildSafely(glows, surfaces), Util.getMainWorkerExecutor());
    }
  }

  private static GlowMesh buildSafely(List<Glow> glows, GlowMesh.Surfaces surfaces) {
    try {
      return GlowMesh.build(glows, surfaces);
    } catch (RuntimeException ex) {
      LOGGER.warn("Failed to build cast light: {}", ex.toString());
      return GlowMesh.EMPTY;
    }
  }

  private List<Glow> glowsAround(BlockPos center) {
    List<Glow> glows = new ArrayList<>();
    ChunkPos middle = new ChunkPos(center);
    for (int x = middle.x - CHUNK_RADIUS; x <= middle.x + CHUNK_RADIUS; x++) {
      for (int z = middle.z - CHUNK_RADIUS; z <= middle.z + CHUNK_RADIUS; z++) {
        for (BlockEntity entity : world.getChunk(x, z).getBlockEntities().values()) {
          if (entity instanceof GlowSource source) {
            source.glow().ifPresent(glows::add);
          }
        }
      }
    }
    return glows;
  }

  static List<Glow> nearest(List<Glow> glows, BlockPos center, int limit) {
    return glows.stream()
        .sorted(
            Comparator.comparingDouble((Glow glow) -> glow.pos().getSquaredDistance(center))
                .thenComparingLong(glow -> glow.pos().asLong()))
        .limit(limit)
        .toList();
  }
}
