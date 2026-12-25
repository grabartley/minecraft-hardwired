package com.grahambartley.hardwired.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LiftScreenTest {

  private static final List<Integer> ORDERED = List.of(10, 14, 20);

  @Test
  void theTopFloorIsListedFirstAndNumbersCountFromTheBottom() {
    assertEquals(
        List.of(new LiftScreen.Row(3, 20), new LiftScreen.Row(2, 14), new LiftScreen.Row(1, 10)),
        LiftScreen.Row.topDown(ORDERED));
  }

  @ParameterizedTest(name = "level {0} with {1} per page")
  @CsvSource({"20,1,0", "14,1,1", "10,1,2", "10,2,1", "99,2,0"})
  void theScreenOpensOnThePageOfThisFloor(int level, int perPage, int page) {
    assertEquals(page, LiftScreen.Row.pageOf(LiftScreen.Row.topDown(ORDERED), level, perPage));
  }
}
