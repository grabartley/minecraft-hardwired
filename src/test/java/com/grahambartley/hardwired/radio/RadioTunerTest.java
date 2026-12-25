package com.grahambartley.hardwired.radio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class RadioTunerTest {

  private static final Map<Integer, Double> ROOF = Map.of(63, 1D, 40, 8D, 20, 0.5D);

  private static final Reception STRONG = heard(1, 500, 0.9);
  private static final Reception WEAK_OLD = heard(2, 10, 0.3);
  private static final Reception TIE_OLD = heard(3, 100, 0.5);
  private static final Reception TIE_NEW = heard(4, 200, 0.5);
  private static final Reception TIE_NEW_SAME = heard(5, 200, 0.5);
  private static final Reception NOTHING = heard(6, 1, 0);

  @ParameterizedTest(name = "hardness {0} weighs {1}")
  @CsvSource({"0,0", "0.5,0.3333", "1.5,1", "3,2", "12,8", "50,8", "-1,8"})
  void toughnessIsMeasuredAgainstStoneUpToACap(float hardness, double weight) {
    assertEquals(weight, RadioTuner.layerWeight(hardness), 1E-3);
  }

  @ParameterizedTest(name = "top {0}, radio {1}")
  @CsvSource({"64,10,9.5", "64,30,9", "64,50,1", "64,63,0", "64,70,0"})
  void onlyLayersAboveTheRadioCountAndAirCountsNothing(int top, int radio, double depth) {
    assertEquals(depth, RadioTuner.depthAbove(top, radio, y -> ROOF.getOrDefault(y, 0D)), 1E-9);
  }

  private static Reception heard(int x, long since, double strength) {
    Station station =
        new Station(new BlockPos(x, 0, 0), BlockPos.ORIGIN, 1000, 100, since, null, -1);
    return new Reception(station, strength);
  }

  private static Stream<Arguments> cases() {
    return Stream.of(
        Arguments.of("strongest wins", List.of(WEAK_OLD, STRONG), STRONG),
        Arguments.of("a tie goes to the longest on air", List.of(TIE_NEW, TIE_OLD), TIE_OLD),
        Arguments.of("a full tie is stable", List.of(TIE_NEW_SAME, TIE_NEW), TIE_NEW),
        Arguments.of("no signal is not heard", List.of(NOTHING), null),
        Arguments.of("nothing on the air", List.of(), null));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("cases")
  void aRadioPlaysTheStrongestStationItFinds(
      String name, List<Reception> heard, Reception expected) {
    assertEquals(Optional.ofNullable(expected), RadioTuner.strongest(heard));
  }
}
