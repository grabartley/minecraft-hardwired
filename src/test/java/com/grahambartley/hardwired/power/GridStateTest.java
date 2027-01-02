package com.grahambartley.hardwired.power;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GridStateTest {

  @ParameterizedTest(name = "{0} and {1} give {2}")
  @CsvSource({
    "NO_SOURCE,LIVE,LIVE",
    "LIVE,NO_SOURCE,LIVE",
    "OVERLOADED,OUT_OF_FUEL,OVERLOADED",
    "RETURNING,RETURNING,RETURNING"
  })
  void theHigherStateWins(GridState first, GridState second, GridState higher) {
    assertEquals(higher, first.higherOf(second));
  }

  @ParameterizedTest(name = "index {0}")
  @CsvSource({"-1,NO_SOURCE", "5,LIVE", "99,LIVE"})
  void aBadSavedIndexStaysInRange(int index, GridState state) {
    assertEquals(state, GridState.byIndex(index));
  }
}
