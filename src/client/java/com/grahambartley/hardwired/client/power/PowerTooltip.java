package com.grahambartley.hardwired.client.power;

import com.grahambartley.hardwired.block.LiftBlock;
import com.grahambartley.hardwired.config.PowerSettings;
import com.grahambartley.hardwired.config.SyncedServerConfig;
import com.grahambartley.hardwired.device.WireDevice;
import com.grahambartley.hardwired.power.PowerSource;
import java.util.Optional;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class PowerTooltip {

  record Label(String key, int amount) {
    private static final String GIVES = "tooltip.hardwired.gives_power";
    private static final String DRAWS = "tooltip.hardwired.draws_power";
    private static final String DRAWS_MOVING = "tooltip.hardwired.draws_power_moving";

    static Optional<Label> of(Block block, PowerSettings settings) {
      if (block instanceof PowerSource source) {
        return Optional.of(new Label(GIVES, source.sourceKind().rating(settings)));
      }
      if (block instanceof WireDevice device && device.ratedLoad(settings) > 0) {
        String key = block instanceof LiftBlock ? DRAWS_MOVING : DRAWS;
        return Optional.of(new Label(key, device.ratedLoad(settings)));
      }
      return Optional.empty();
    }
  }

  private PowerTooltip() {}

  public static void register() {
    ItemTooltipCallback.EVENT.register(
        (stack, context, type, lines) -> {
          if (stack.getItem() instanceof BlockItem item) {
            Label.of(item.getBlock(), SyncedServerConfig.get().power())
                .ifPresent(
                    label ->
                        lines.add(
                            Text.translatable(label.key(), label.amount())
                                .formatted(Formatting.GRAY)));
          }
        });
  }
}
