package com.grahambartley.hardwired.client.glow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.hardwired.light.Glow;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class GlowTrackerTest {

  private static Glow glowAt(int x) {
    return new Glow(new BlockPos(x, 0, 0), 15, 0xFF0000);
  }

  @ParameterizedTest(name = "limit {0} keeps {1} glows")
  @CsvSource({"1,1", "2,2", "3,3", "9,3"})
  void keepsTheNearest(int limit, int kept) {
    List<Glow> all = List.of(glowAt(30), glowAt(10), glowAt(20));
    List<Glow> nearestFirst = List.of(glowAt(10), glowAt(20), glowAt(30));
    assertEquals(nearestFirst.subList(0, kept), GlowTracker.nearest(all, BlockPos.ORIGIN, limit));
  }

  @ParameterizedTest(name = "input order flipped: {0}")
  @ValueSource(booleans = {true, false})
  void equalDistancesGiveTheSameListWhateverTheInputOrder(boolean flipped) {
    List<Glow> input = flipped ? List.of(glowAt(5), glowAt(-5)) : List.of(glowAt(-5), glowAt(5));
    assertEquals(
        GlowTracker.nearest(List.of(glowAt(5), glowAt(-5)), BlockPos.ORIGIN, 2),
        GlowTracker.nearest(input, BlockPos.ORIGIN, 2));
  }

  @Test
  void startsEmptyAndIdle() {
    GlowTracker.BuildSlot<String> slot = new GlowTracker.BuildSlot<>("empty");
    assertEquals("empty", slot.current());
    assertFalse(slot.isBusy());
  }

  @ParameterizedTest(name = "builds {0}")
  @ValueSource(strings = {"one", "two"})
  void finishedBuildReplacesTheCurrentValue(String value) {
    GlowTracker.BuildSlot<String> slot = new GlowTracker.BuildSlot<>("empty");
    slot.build(() -> value, Runnable::run);
    assertEquals(value, slot.current());
    assertFalse(slot.isBusy());
  }

  @Test
  void unfinishedBuildKeepsTheOldValueAndStaysBusy() {
    GlowTracker.BuildSlot<String> slot = new GlowTracker.BuildSlot<>("empty");
    List<Runnable> queued = new ArrayList<>();
    slot.build(() -> "new", queued::add);
    assertEquals("empty", slot.current());
    assertTrue(slot.isBusy());
    queued.forEach(Runnable::run);
    assertEquals("new", slot.current());
  }

  @Test
  void clearDropsABuildStillRunning() {
    GlowTracker.BuildSlot<String> slot = new GlowTracker.BuildSlot<>("empty");
    List<Runnable> queued = new ArrayList<>();
    slot.build(() -> "stale", queued::add);
    slot.clear();
    queued.forEach(Runnable::run);
    assertEquals("empty", slot.current());
    assertFalse(slot.isBusy());
  }
}
