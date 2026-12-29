package com.grahambartley.hardwired.radio;

import com.grahambartley.hardwired.config.HardwiredConfig;
import com.grahambartley.hardwired.config.RadioSettings;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.IntToDoubleFunction;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

public final class RadioTuner {

  private static final double TOUGHEST = 8;
  private static final double STONE_HARDNESS = 1.5;
  private static final Comparator<Reception> BEST_FIRST =
      Comparator.comparingDouble(Reception::strength)
          .reversed()
          .thenComparingLong(reception -> reception.station().onAirSince())
          .thenComparing(reception -> reception.station().desk());

  private RadioTuner() {}

  public static Optional<Reception> best(ServerWorld world, BlockPos pos, int frequency) {
    RadioSettings settings = HardwiredConfig.current().radio();
    BlockPos.Mutable probe = pos.mutableCopy();
    double depth =
        depthAbove(
            world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()),
            pos.getY(),
            y -> {
              BlockState state = world.getBlockState(probe.setY(y));
              return state.isSolidBlock(world, probe)
                  ? layerWeight(state.getHardness(world, probe))
                  : 0;
            });
    List<Reception> heard =
        StationRegistry.of(world).stations().stream()
            .filter(station -> world.isChunkLoaded(station.towerFoot()))
            .map(
                station ->
                    new Reception(
                        station,
                        Signal.strength(
                            station.flatDistanceTo(pos),
                            station.reach(),
                            depth,
                            Frequency.stepsApart(frequency, station.frequency()),
                            settings)))
            .toList();
    return strongest(heard);
  }

  static double layerWeight(float hardness) {
    return hardness < 0 ? TOUGHEST : Math.min(hardness / STONE_HARDNESS, TOUGHEST);
  }

  static double depthAbove(int topY, int radioY, IntToDoubleFunction layerAt) {
    double layers = 0;
    for (int y = topY - 1; y > radioY; y--) {
      layers += layerAt.applyAsDouble(y);
    }
    return layers;
  }

  static Optional<Reception> strongest(Collection<Reception> heard) {
    return heard.stream().filter(reception -> reception.strength() > 0).min(BEST_FIRST);
  }
}
