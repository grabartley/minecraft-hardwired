package com.grahambartley.hardwired.power;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import com.grahambartley.hardwired.MinecraftBootstrap;
import com.grahambartley.hardwired.MockVisitor;
import com.grahambartley.hardwired.device.DeviceStatus;
import com.grahambartley.hardwired.network.DeviceInspectPayload;
import com.grahambartley.hardwired.network.DeviceInspectResultPayload;
import com.grahambartley.hardwired.wire.Hue;
import com.grahambartley.hardwired.wire.WireCell;
import com.grahambartley.hardwired.wire.WireFace;
import com.grahambartley.hardwired.wire.WireNetwork;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrap.class)
class DeviceInspectorTest {

  private static final BlockPos DEVICE = new BlockPos(3, 64, 3);

  private final MockVisitor visitor = new MockVisitor();

  @BeforeEach
  void givePower() {
    when(visitor.power.stopReason(DEVICE)).thenReturn(DeviceStatus.READY);
  }

  private void wireDevice(UUID owner, int load, int supply) {
    WireCell cell = new WireCell(new WireFace(DEVICE, Direction.UP), Hue.PLAIN, owner);
    visitor.grid.add(cell);
    WireNetwork network = visitor.grid.networkOf(cell);
    network.showTotals(load, supply);
    when(visitor.power.networksAt(DEVICE)).thenReturn(Set.of(network));
  }

  private List<DeviceInspectResultPayload> inspect() {
    DeviceInspector.inspect(visitor.player, new DeviceInspectPayload(DEVICE));
    return visitor.received(DeviceInspectResultPayload.class);
  }

  @Test
  void anOwnerIsSentTheTotalsOfTheirSealedGrid() {
    wireDevice(visitor.player.getUuid(), 5, 24);
    DeviceInspectResultPayload totals = inspect().getFirst();
    assertEquals(5, totals.load());
    assertEquals(24, totals.supply());
  }

  @Test
  void aStrangerIsNeverSentTheTotalsOfASealedGrid() {
    wireDevice(new UUID(1, 1), 5, 24);
    assertEquals(List.of(), inspect());
  }

  @Test
  void aDeviceWithNoWireShowsNoTotals() {
    when(visitor.power.networksAt(DEVICE)).thenReturn(Set.of());
    DeviceInspectResultPayload totals = inspect().getFirst();
    assertEquals(0, totals.load());
    assertEquals(0, totals.supply());
  }

  @Test
  void aDistantPlayerIsSentNothing() {
    visitor.barred(MockVisitor.Bar.OUT_OF_REACH);
    wireDevice(null, 5, 24);
    assertEquals(List.of(), inspect());
  }
}
