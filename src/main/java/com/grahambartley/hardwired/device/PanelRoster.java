package com.grahambartley.hardwired.device;

import com.grahambartley.hardwired.wire.TouchPoint;
import com.grahambartley.hardwired.wire.WireEngine;
import com.grahambartley.hardwired.wire.WireNetwork;
import com.grahambartley.hardwired.wire.WireViewer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class PanelRoster {

  private PanelRoster() {}

  public record Listing(
      List<PanelRow> rows, int unknownPoints, int omitted, boolean memoryChanged) {}

  public static boolean reaches(
      WireEngine engine, BlockPos panel, BlockPos target, WireViewer viewer) {
    return networks(engine, panel, viewer).anyMatch(network -> network.isTouching(target));
  }

  public static Listing list(
      ServerWorld world, BlockPos panel, WireViewer viewer, PanelMemory memory) {
    WireEngine engine = WireEngine.of(world);
    Set<BlockPos> touched =
        networks(engine, panel, viewer)
            .flatMap(network -> network.touches().stream())
            .map(TouchPoint::pos)
            .collect(Collectors.toSet());
    Set<BlockPos> anchors = new HashSet<>();
    List<PanelRow> rows = new ArrayList<>();
    int unknown = 0;
    boolean memoryChanged = false;
    for (BlockPos pos : touched) {
      if (!engine.isLoaded(pos)) {
        PanelRow known = memory.recall(pos).map(PanelRow::asStale).orElse(null);
        if (known == null) {
          unknown++;
        } else {
          rows.add(known);
        }
        continue;
      }
      BlockState state = world.getBlockState(pos);
      if (state.getBlock() instanceof PanelDevice device) {
        if (anchors.add(device.anchor(pos, state))) {
          PanelRow row = device.read(world, pos, state);
          memoryChanged |= memory.remember(row);
          rows.add(row);
        }
      } else {
        memoryChanged |= memory.forget(pos);
      }
    }
    List<PanelRow> ordered = ordered(rows, panel);
    return new Listing(capped(ordered), unknown, omitted(ordered), memoryChanged);
  }

  private static Stream<WireNetwork> networks(
      WireEngine engine, BlockPos panel, WireViewer viewer) {
    return engine.grid().networksTouching(panel).stream().filter(viewer::canSee);
  }

  static List<PanelRow> ordered(List<PanelRow> rows, BlockPos panel) {
    return rows.stream()
        .sorted(
            Comparator.comparing(PanelRow::kind)
                .thenComparingDouble(row -> row.pos().getSquaredDistance(panel))
                .thenComparing(PanelRow::pos))
        .toList();
  }

  static List<PanelRow> capped(List<PanelRow> rows) {
    return rows.subList(0, Math.min(rows.size(), PanelRow.MAX_ROWS));
  }

  static int omitted(List<PanelRow> rows) {
    return Math.max(0, rows.size() - PanelRow.MAX_ROWS);
  }
}
