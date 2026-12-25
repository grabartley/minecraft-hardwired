package com.grahambartley.hardwired.block;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.hardwired.MinecraftBootstrap;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrap.class)
class AbstractLampBlockTest {

  @ParameterizedTest(name = "level {0} wanting {1}, darkened {2}")
  @CsvSource({
    "15,0,true,3",
    "8,0,true,2",
    "4,0,true,0",
    "3,0,true,0",
    "0,0,true,0",
    "15,0,false,0",
    "0,15,false,15",
    "5,15,false,15"
  })
  void onlyADarkGridStepsALampDown(int current, int wanted, boolean darkened, int next) {
    assertEquals(next, AbstractLampBlock.nextLevel(current, wanted, darkened));
  }

  @ParameterizedTest(name = "changed at {0}, now {1}: wait {2}")
  @CsvSource({"100,100,7", "100,103,4", "100,107,0", "100,500,0"})
  void lampsChangeAtMostThreeTimesASecond(long last, long now, long wait) {
    assertEquals(wait, AbstractLampBlock.ticksUntilAllowed(last, now));
  }
}
