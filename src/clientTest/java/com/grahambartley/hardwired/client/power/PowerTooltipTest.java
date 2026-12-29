package com.grahambartley.hardwired.client.power;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.hardwired.MinecraftBootstrap;
import com.grahambartley.hardwired.config.HardwiredConfig;
import com.grahambartley.hardwired.config.PowerLoads;
import com.grahambartley.hardwired.config.PowerSettings;
import com.grahambartley.hardwired.registry.ModBlocks;
import com.grahambartley.shared.config.api.ConfigValues;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.block.Block;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@ExtendWith(MinecraftBootstrap.class)
class PowerTooltipTest {

  private static final PowerSettings DEFAULTS =
      HardwiredConfig.from(ConfigValues.defaults(HardwiredConfig.SPEC)).power();

  private static final String GIVES = "tooltip.hardwired.gives_power";
  private static final String DRAWS = "tooltip.hardwired.draws_power";

  private static Stream<Arguments> labels() {
    return Stream.of(
        Arguments.of(ModBlocks.REDSTONE_CELL, GIVES, 16),
        Arguments.of(ModBlocks.REDSTONE_GENERATOR, GIVES, 64),
        Arguments.of(ModBlocks.SOLAR_PANEL, GIVES, 6),
        Arguments.of(ModBlocks.LODESTONE_DYNAMO, GIVES, 24),
        Arguments.of(ModBlocks.LIGHT_STRIP, DRAWS, 1),
        Arguments.of(ModBlocks.STREETLIGHT, DRAWS, 2),
        Arguments.of(ModBlocks.CONTROLLER, DRAWS, 2),
        Arguments.of(ModBlocks.CIRCUIT_BLOCK, DRAWS, 2),
        Arguments.of(ModBlocks.MAIN_PANEL, DRAWS, 2),
        Arguments.of(ModBlocks.RADIO, DRAWS, 4),
        Arguments.of(ModBlocks.SPEAKER, DRAWS, 4),
        Arguments.of(ModBlocks.INTERCOM, DRAWS, 4),
        Arguments.of(ModBlocks.ALARM, DRAWS, 8),
        Arguments.of(ModBlocks.BROADCAST_DESK, DRAWS, 16),
        Arguments.of(ModBlocks.LIFT, "tooltip.hardwired.draws_power_moving", 32),
        Arguments.of(ModBlocks.LARGE_LIFT, "tooltip.hardwired.draws_power_moving", 64));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("labels")
  void everyPowerBlockSaysItsNumber(Block block, String key, int amount) {
    assertEquals(
        Optional.of(new PowerTooltip.Label(key, amount)), PowerTooltip.Label.of(block, DEFAULTS));
  }

  @Test
  void aBlockWithNoLoadSaysNothing() {
    assertEquals(Optional.empty(), PowerTooltip.Label.of(ModBlocks.WALL_SWITCH, DEFAULTS));
    assertEquals(Optional.empty(), PowerTooltip.Label.of(ModBlocks.MASTER_SWITCH, DEFAULTS));
  }

  @Test
  void aChangedSettingChangesTheLabel() {
    assertEquals(
        Optional.of(new PowerTooltip.Label(DRAWS, 9)),
        PowerTooltip.Label.of(
            ModBlocks.ALARM,
            HardwiredConfig.from(
                    ConfigValues.defaults(HardwiredConfig.SPEC).with(PowerLoads.ALARM_LOAD, 9))
                .power()));
  }
}
