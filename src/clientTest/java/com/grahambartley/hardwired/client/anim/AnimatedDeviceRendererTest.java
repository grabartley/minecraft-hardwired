package com.grahambartley.hardwired.client.anim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.block.enums.BlockFace;
import net.minecraft.util.math.Direction;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AnimatedDeviceRendererTest {

  @ParameterizedTest(name = "speed {0}")
  @CsvSource({"0", "1", "2"})
  void theFirstFrameDoesNotJump(float speed) {
    assertEquals(0F, new AnimatedDeviceRenderer.Phase().advance(speed, 500D));
  }

  @ParameterizedTest(name = "speed {0} for {1} ticks")
  @CsvSource({"1,100", "2,400"})
  void speedEasesInSoThePhaseNeverJumps(float speed, int ticks) {
    AnimatedDeviceRenderer.Phase phase = new AnimatedDeviceRenderer.Phase();
    phase.advance(speed, 0D);
    float seconds = phase.advance(speed, ticks);
    assertTrue(seconds > 0F && seconds <= speed * ticks / 20F);
  }

  @ParameterizedTest(name = "time steps back by {0}")
  @CsvSource({"0", "5"})
  void timeThatStandsStillHoldsThePhase(int back) {
    AnimatedDeviceRenderer.Phase phase = new AnimatedDeviceRenderer.Phase();
    phase.advance(1F, 100D);
    float seconds = phase.advance(1F, 200D);
    assertEquals(seconds, phase.advance(1F, 200D - back));
  }

  @ParameterizedTest(name = "{0} {1} upright {2} turns x{3} y{4}")
  @CsvSource({
    "FLOOR,NORTH,false,0,0",
    "FLOOR,EAST,false,0,90",
    "FLOOR,SOUTH,false,0,180",
    "FLOOR,WEST,false,0,270",
    "WALL,NORTH,false,90,0",
    "WALL,EAST,false,90,90",
    "WALL,SOUTH,false,90,180",
    "WALL,WEST,false,90,270",
    "CEILING,NORTH,false,180,180",
    "CEILING,EAST,false,180,270",
    "CEILING,SOUTH,false,180,0",
    "CEILING,WEST,false,180,90",
    "FLOOR,NORTH,true,0,0",
    "FLOOR,EAST,true,0,90",
    "FLOOR,SOUTH,true,0,180",
    "FLOOR,WEST,true,0,270",
    "WALL,NORTH,true,0,0",
    "WALL,EAST,true,0,90",
    "WALL,SOUTH,true,0,180",
    "WALL,WEST,true,0,270",
    "CEILING,NORTH,true,180,180",
    "CEILING,EAST,true,180,270",
    "CEILING,SOUTH,true,180,0",
    "CEILING,WEST,true,180,90"
  })
  void turnMatchesTheBlockstateFiles(
      BlockFace face, Direction facing, boolean upright, int x, int y) {
    assertEquals(
        new AnimatedDeviceRenderer.Turn(x, y),
        AnimatedDeviceRenderer.Turn.of(face, facing, upright));
  }
}
