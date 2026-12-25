package com.grahambartley.hardwired.gametest;

import com.grahambartley.hardwired.network.WireChunkPayload;
import com.grahambartley.hardwired.network.WireChunkPayload.CellView;
import com.grahambartley.hardwired.network.WireViewClearPayload;
import com.grahambartley.shared.gametest.ReceivedPackets;
import java.util.List;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;

final class SentWire {

  private SentWire() {}

  static List<CellView> receivedCellsAt(ServerPlayerEntity player, BlockPos pos) {
    return ReceivedPackets.payloads(player, WireChunkPayload.class).stream()
        .flatMap(view -> cellsAt(view, pos).stream())
        .toList();
  }

  static List<CellView> shownCellsAt(ServerPlayerEntity player, BlockPos pos) {
    long chunk = new ChunkPos(pos).toLong();
    List<CellView> shown = List.of();
    for (CustomPayload payload : ReceivedPackets.payloads(player, CustomPayload.class)) {
      if (payload instanceof WireViewClearPayload) {
        shown = List.of();
      } else if (payload instanceof WireChunkPayload view && view.chunk() == chunk) {
        shown = cellsAt(view, pos);
      }
    }
    return shown;
  }

  private static List<CellView> cellsAt(WireChunkPayload view, BlockPos pos) {
    return view.cells().stream().filter(cell -> cell.pos() == pos.asLong()).toList();
  }
}
