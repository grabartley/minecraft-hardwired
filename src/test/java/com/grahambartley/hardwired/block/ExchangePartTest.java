package com.grahambartley.hardwired.block;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class ExchangePartTest {

  private static final BlockPos ANCHOR = new BlockPos(10, 64, -3);

  @ParameterizedTest(name = "{0}")
  @CsvSource({
    "LOWER_LEFT,lower_left,false,false",
    "LOWER_RIGHT,lower_right,true,false",
    "UPPER_LEFT,upper_left,false,true",
    "UPPER_RIGHT,upper_right,true,true"
  })
  void eachPartKnowsItsCornerAndStateName(
      ExchangePart part, String name, boolean right, boolean upper) {
    assertEquals(name, part.asString());
    assertEquals(right, part.right());
    assertEquals(upper, part.upper());
  }

  @ParameterizedTest(name = "facing {0} extends {1}")
  @CsvSource({"NORTH,WEST", "SOUTH,EAST", "EAST,NORTH", "WEST,SOUTH"})
  void theBoardExtendsToTheRightOfAPlayerFacingIt(Direction facing, Direction right) {
    assertEquals(right, ExchangePart.rightOf(facing));
    assertEquals(facing.getOpposite().rotateYClockwise(), ExchangePart.rightOf(facing));
  }

  @ParameterizedTest(name = "facing {0}")
  @EnumSource(
      value = Direction.class,
      names = {"NORTH", "SOUTH", "EAST", "WEST"})
  void everyPartFindsTheSameAnchor(Direction facing) {
    for (ExchangePart part : ExchangePart.values()) {
      BlockPos cell = ExchangePart.cell(part, facing, ANCHOR);
      assertEquals(ANCHOR, ExchangePart.anchorOf(part, facing, cell));
    }
  }

  @ParameterizedTest(name = "facing {0}")
  @EnumSource(
      value = Direction.class,
      names = {"NORTH", "SOUTH", "EAST", "WEST"})
  void theBoardIsTwoWideAndTwoTall(Direction facing) {
    List<BlockPos> cells = ExchangePart.cells(facing, ANCHOR);
    Set<BlockPos> distinct = new HashSet<>(cells);
    assertEquals(4, distinct.size());
    assertEquals(ANCHOR, cells.getFirst());
    assertEquals(2, distinct.stream().filter(cell -> cell.getY() == ANCHOR.getY() + 1).count());
    assertEquals(
        2,
        distinct.stream()
            .filter(
                cell ->
                    cell.equals(ANCHOR) || cell.equals(ANCHOR.offset(ExchangePart.rightOf(facing))))
            .count());
  }
}
