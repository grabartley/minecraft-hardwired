package com.grahambartley.hardwired.block;

import java.util.Arrays;
import java.util.List;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public enum ExchangePart implements StringIdentifiable {
  LOWER_LEFT("lower_left", false, false),
  LOWER_RIGHT("lower_right", true, false),
  UPPER_LEFT("upper_left", false, true),
  UPPER_RIGHT("upper_right", true, true);

  private final String id;
  private final boolean right;
  private final boolean upper;

  ExchangePart(String id, boolean right, boolean upper) {
    this.id = id;
    this.right = right;
    this.upper = upper;
  }

  public boolean right() {
    return right;
  }

  public boolean upper() {
    return upper;
  }

  @Override
  public String asString() {
    return id;
  }

  static Direction rightOf(Direction facing) {
    return facing.rotateYCounterclockwise();
  }

  public static BlockPos cell(ExchangePart part, Direction facing, BlockPos anchor) {
    BlockPos cell = part.right() ? anchor.offset(rightOf(facing)) : anchor;
    return part.upper() ? cell.up() : cell;
  }

  static BlockPos anchorOf(ExchangePart part, Direction facing, BlockPos pos) {
    BlockPos anchor = part.right() ? pos.offset(rightOf(facing).getOpposite()) : pos;
    return part.upper() ? anchor.down() : anchor;
  }

  static List<BlockPos> cells(Direction facing, BlockPos anchor) {
    return Arrays.stream(values()).map(part -> cell(part, facing, anchor)).toList();
  }
}
