package com.grahambartley.hardwired.block;

import java.util.List;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public enum DeskPart implements StringIdentifiable {
  PANEL("panel"),
  TOP("top"),
  DESK("desk");

  private final String name;

  DeskPart(String name) {
    this.name = name;
  }

  @Override
  public String asString() {
    return name;
  }

  static Direction facingFor(Direction playerFacing) {
    return playerFacing.rotateYCounterclockwise();
  }

  static BlockPos panelOf(DeskPart part, Direction facing, BlockPos pos) {
    return switch (part) {
      case PANEL -> pos;
      case TOP -> pos.down();
      case DESK -> pos.offset(facing);
    };
  }

  static BlockPos cell(DeskPart part, Direction facing, BlockPos panel) {
    return switch (part) {
      case PANEL -> panel;
      case TOP -> panel.up();
      case DESK -> panel.offset(facing.getOpposite());
    };
  }

  public static List<BlockPos> cells(Direction facing, BlockPos panel) {
    return List.of(cell(PANEL, facing, panel), cell(TOP, facing, panel), cell(DESK, facing, panel));
  }
}
