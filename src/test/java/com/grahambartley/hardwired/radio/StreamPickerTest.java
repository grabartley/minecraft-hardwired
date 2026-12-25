package com.grahambartley.hardwired.radio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.hardwired.radio.StreamPicker.Candidate;
import java.util.Arrays;
import java.util.List;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StreamPickerTest {

  private static List<Candidate<String>> candidates(String spec) {
    return Arrays.stream(spec.split(" "))
        .filter(part -> !part.isEmpty())
        .map(
            part -> {
              String[] fields = part.split(":");
              return new Candidate<>(
                  fields[0], Double.parseDouble(fields[1]), Double.parseDouble(fields[2]));
            })
        .toList();
  }

  @ParameterizedTest(name = "{0} limit {1}")
  @CsvSource({
    "'a:5:24 b:1:24',2,b a",
    "'a:30:24',2,''",
    "'a:30:64 b:30:24',2,a",
    "'a:1:24 b:2:24 c:3:24',2,a b",
    "'',2,''"
  })
  void onlyTheNearestSourcesInHearingPlay(String spec, int limit, String expected) {
    List<String> wanted = expected.isEmpty() ? List.of() : Arrays.asList(expected.split(" "));
    assertEquals(wanted, StreamPicker.nearest(candidates(spec), limit));
  }

  @ParameterizedTest(name = "{0},{1},{2} in hearing {3} heard {4}")
  @CsvSource({
    "0.5,0.5,0.5,24,true",
    "24.5,0.5,0.5,24,true",
    "24.6,0.5,0.5,24,false",
    "0.5,0.5,-23.5,24,true",
    "0.5,24.6,0.5,24,false",
    "24.6,0.5,0.5,64,true"
  })
  void hearingIsMeasuredFromTheMiddleOfTheBlock(
      double x, double y, double z, double hearing, boolean heard) {
    Vec3d listener = new Vec3d(x, y, z);
    assertEquals(heard, Candidate.at("a", BlockPos.ORIGIN, listener, hearing).isHeard());
  }
}
