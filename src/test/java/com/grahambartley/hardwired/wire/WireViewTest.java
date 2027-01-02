package com.grahambartley.hardwired.wire;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.grahambartley.hardwired.MinecraftBootstrap;
import com.grahambartley.hardwired.MockVisitor;
import com.grahambartley.hardwired.network.WireChunkPayload;
import com.grahambartley.hardwired.network.WireChunkPayload.CellView;
import java.util.List;
import java.util.UUID;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrap.class)
class WireViewTest {

  private static final UUID OWNER = new UUID(1, 1);
  private static final UUID STRANGER = new UUID(1, 2);
  private static final BlockPos SHARED = new BlockPos(4, 64, 4);
  private static final WireFace FACE = new WireFace(SHARED, Direction.UP);

  private final MockVisitor visitor = new MockVisitor();

  @BeforeEach
  void sealALineWithAStrangersWireOnIt() {
    when(visitor.engine.canRead(any())).thenReturn(true);
    for (BlockPos pos : List.of(SHARED.west(), SHARED, SHARED.east())) {
      visitor.grid.add(new WireCell(new WireFace(pos, Direction.UP), Hue.RED, OWNER));
    }
    visitor.grid.add(new WireCell(FACE, Hue.RED));
  }

  private List<CellView> seenBy(UUID viewer) {
    long chunk = new ChunkPos(SHARED).toLong();
    return WireView.describe(visitor.world, visitor.engine, chunk, new WireViewer(viewer, false))
        .cells();
  }

  @Test
  void aStrangerSeesOnlyALoneOpenWireWithNoSignOfTheSeal() {
    List<CellView> seen = seenBy(STRANGER);
    assertEquals(1, seen.size());
    assertEquals(SHARED.asLong(), seen.getFirst().pos());
    assertEquals(0, seen.getFirst().arms());
    assertEquals(WireChunkPayload.LOOSE_END, seen.getFirst().flags());
    assertFalse(seen.getFirst().isSealed());
  }

  @Test
  void anOwnerSeesTheirSealedLineAndTheOpenWire() {
    List<CellView> seen = seenBy(OWNER);
    assertEquals(4, seen.size());
    assertEquals(3, seen.stream().filter(CellView::isSealed).count());
  }
}
