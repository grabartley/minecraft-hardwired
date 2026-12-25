package com.grahambartley.hardwired.phone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.grahambartley.hardwired.config.PhoneSettings;
import com.grahambartley.hardwired.wire.TripDetector;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class SwitchboardTest {

  private static final long CALLER = 1L;
  private static final long PHONE = 2L;
  private static final long OTHER_PHONE = 3L;
  private static final long PHONE_BOX = 4L;
  private static final long PHONE_BOX_UPPER = 5L;
  private static final long STARTED = 1000L;
  private static final Function<Long, Collection<Long>> CELLS =
      phone ->
          Map.<Long, Collection<Long>>of(PHONE_BOX, List.of(PHONE_BOX, PHONE_BOX_UPPER))
              .getOrDefault(phone, List.of(phone));

  private static final long LOCAL = 10L;
  private static final long FAR = 20L;

  private static final Map<Long, Set<String>> NETWORKS =
      Map.of(1L, Set.of("struck"), 2L, Set.of("quiet"), 3L, Set.of("quiet"));

  private static Call call(List<Long> called) {
    return new Call(CALLER, UUID.randomUUID(), called, Set.of(), STARTED);
  }

  @ParameterizedTest(name = "phone {0} {1} ticks in, touching {2}: rings {3}")
  @CsvSource({
    "2,0,2,true",
    "2,39,2,true",
    "2,40,2,false",
    "2,119,2,false",
    "2,120,2,true",
    "2,0,3,false",
    "2,0,1,false",
    "4,0,5,true",
    "4,60,5,false"
  })
  void ringsOnTheStrokesOfACalledPhoneItTouches(
      long called, long ticks, long touched, boolean rings) {
    assertEquals(
        rings,
        Switchboard.ringingCall(
                List.of(call(List.of(called))), Set.of(touched), CELLS, STARTED + ticks)
            .isPresent());
  }

  @ParameterizedTest(name = "answered after {0} ticks")
  @ValueSource(longs = {0, 10, 39})
  void anAnsweredCallStopsTheBell(long ticks) {
    Call call = call(List.of(PHONE));
    call.answer(PHONE, UUID.randomUUID());
    assertFalse(
        Switchboard.ringingCall(List.of(call), Set.of(PHONE), CELLS, STARTED + ticks).isPresent());
  }

  @ParameterizedTest(name = "party line {0}")
  @ValueSource(booleans = {false, true})
  void theRingPatternNeverTripsANetwork(boolean party) {
    Call call = call(party ? List.of(PHONE, OTHER_PHONE) : List.of(PHONE));
    TripDetector detector = new TripDetector();
    long ringTicks = PhoneSettings.RING_SECONDS_MAX * 20L;
    boolean[] last = {false};
    boolean tripped =
        LongStream.range(0, ringTicks)
            .anyMatch(
                tick -> {
                  boolean on =
                      Switchboard.ringingCall(List.of(call), Set.of(PHONE), CELLS, STARTED + tick)
                          .isPresent();
                  boolean changed = on != last[0];
                  last[0] = on;
                  return changed && detector.recordChange(STARTED + tick);
                });
    assertFalse(tripped);
  }

  private static List<Call> calls(int local, int between) {
    return IntStream.range(0, local + between)
        .mapToObj(
            i ->
                new Call(
                    i,
                    new UUID(0, i),
                    List.of(100L + i),
                    i < local ? Set.of(LOCAL) : Set.of(LOCAL, FAR),
                    0))
        .toList();
  }

  @ParameterizedTest(name = "{0} local, {1} between, {2} lines")
  @CsvSource({
    "0,0,1,true",
    "3,0,4,true",
    "4,0,4,false",
    "2,2,4,false",
    "1,2,4,true",
    "1,1,2,false"
  })
  void aCallNeedsAFreeLineOnEveryExchangeItUses(int local, int between, int lines, boolean free) {
    List<Call> calls = calls(local, between);
    assertEquals(free, Switchboard.linesFree(calls, Set.of(LOCAL), lines));
    assertEquals(free, Switchboard.linesFree(calls, Set.of(LOCAL, FAR), lines));
  }

  @ParameterizedTest(name = "{0} local, {1} between, {2} lamps")
  @CsvSource({"0,0,12,0,0", "3,0,12,3,0", "2,1,12,3,1", "10,5,12,12,5", "4,0,2,2,0"})
  void eachCallLightsALampOnEveryExchangeItUsesUpToTheLimit(
      int local, int between, int lamps, int localLit, int farLit) {
    Map<Long, Integer> lit = Switchboard.countLampsLit(calls(local, between), lamps);
    assertEquals(localLit, lit.getOrDefault(LOCAL, 0));
    assertEquals(farLit, lit.getOrDefault(FAR, 0));
  }

  @ParameterizedTest(name = "caller {0} answerer {1} connected {2} crackles {3}")
  @CsvSource({"1,2,true,true", "2,1,true,true", "2,3,true,false", "1,2,false,false"})
  void aStrikeCracklesEveryLiveCallTouchingItsGrid(
      long caller, long answerer, boolean connected, boolean crackles) {
    Call call = new Call(caller, UUID.randomUUID(), List.of(answerer), Set.of(), 0L);
    if (connected) {
      call.answer(answerer, UUID.randomUUID());
    }
    List<Call> struck = Switchboard.callsStruck(List.of(call), NETWORKS::get, Set.of("struck"));
    assertEquals(crackles ? List.of(call) : List.of(), struck);
  }
}
