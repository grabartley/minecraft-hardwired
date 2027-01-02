package com.grahambartley.hardwired.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import com.grahambartley.hardwired.Hardwired;
import com.grahambartley.hardwired.MinecraftBootstrap;
import com.grahambartley.hardwired.MockVisitor;
import com.grahambartley.hardwired.advancement.ModCriteria;
import com.grahambartley.hardwired.registry.ModBlocks;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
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

  @ParameterizedTest(name = "lit by {0}: earns {1}")
  @CsvSource({"wall_switch,true", "junction,false"})
  void lightingALampCountsOnlyWithASwitchOnItsNetwork(String source, boolean earns) {
    BlockPos lamp = new BlockPos(3, 64, 3);
    BlockPos input = lamp.west(3);
    MockVisitor witness = new MockVisitor().atTick(100).watchFor(ModCriteria.LAMP_LIT);
    AbstractLampBlock block = (AbstractLampBlock) ModBlocks.LIGHT_STRIP;
    BlockState dark = block.getDefaultState();
    witness.place(lamp, dark, new LampBlockEntity(lamp, dark));
    witness.place(
        input,
        Registries.BLOCK.get(Identifier.of(Hardwired.MOD_ID, source)).getDefaultState(),
        null);
    when(witness.player.getPos()).thenReturn(Vec3d.ofCenter(lamp));
    when(witness.world.getPlayers()).thenReturn(List.of(witness.player));
    when(witness.engine.isLive(lamp)).thenReturn(true);
    when(witness.engine.loadedOnNetwork(lamp)).thenReturn(List.of(input));
    block.onWireChange(witness.world, lamp, dark);
    assertEquals(earns, witness.earned(ModCriteria.LAMP_LIT));
  }
}
