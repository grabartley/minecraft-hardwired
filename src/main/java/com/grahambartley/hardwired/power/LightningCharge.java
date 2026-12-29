package com.grahambartley.hardwired.power;

import com.grahambartley.hardwired.advancement.ModCriteria;
import com.grahambartley.hardwired.config.HardwiredConfig;
import com.grahambartley.hardwired.phone.Switchboard;
import com.grahambartley.hardwired.wire.WireEngine;
import com.grahambartley.hardwired.wire.WireNetwork;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class LightningCharge {

  private LightningCharge() {}

  public static void struck(ServerWorld world, BlockPos rod) {
    int charge = HardwiredConfig.current().power().lightningCharge();
    List<ChargeStore> cells = new ArrayList<>(cellsFor(world, rod));
    cellsOnSpansAt(world, rod.down()).stream()
        .filter(cell -> !cells.contains(cell))
        .forEach(cells::add);
    if (fill(cells, charge) > 0) {
      ModCriteria.DEVICE.triggerNear(world, rod, ModCriteria.LIGHTNING_CHARGED);
    }
    WireEngine engine = WireEngine.of(world);
    Set<WireNetwork> struck = new HashSet<>(engine.power().networksAt(rod));
    struck.addAll(engine.grid().spanNetworksAt(rod.down()));
    Switchboard.of(world).crackle(engine.power().gridOf(struck));
  }

  static int fill(List<? extends ChargeStore> stores, int amount) {
    int remaining = Math.max(amount, 0);
    for (ChargeStore store : stores) {
      remaining -= store.fill(remaining);
    }
    return amount - remaining;
  }

  private static List<ChargeStore> cellsFor(ServerWorld world, BlockPos pos) {
    return WireEngine.of(world).allOnNetwork(pos, ChargeStore.class).stream()
        .filter(ChargeStore::acceptsEarnings)
        .toList();
  }

  private static List<ChargeStore> cellsOnSpansAt(ServerWorld world, BlockPos top) {
    return WireEngine.of(world).allOnSpansAt(top, ChargeStore.class).stream()
        .filter(ChargeStore::acceptsEarnings)
        .toList();
  }
}
