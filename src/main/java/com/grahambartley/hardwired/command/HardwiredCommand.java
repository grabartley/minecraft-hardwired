package com.grahambartley.hardwired.command;

import com.grahambartley.hardwired.Hardwired;
import com.grahambartley.hardwired.config.HardwiredConfig;
import com.grahambartley.hardwired.wire.WireOverrides;
import com.grahambartley.shared.config.api.WorldSettings;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

public final class HardwiredCommand {

  private HardwiredCommand() {}

  public static void register(final CommandDispatcher<ServerCommandSource> dispatcher) {
    dispatcher.register(
        CommandManager.literal(Hardwired.MOD_ID)
            .executes(HardwiredCommand::overview)
            .then(
                CommandManager.literal("status")
                    .executes(
                        ctx -> WorldSettings.showStatus(ctx.getSource(), HardwiredConfig.SPEC)))
            .then(
                CommandManager.literal("override")
                    .requires(HardwiredCommand::canOverride)
                    .executes(HardwiredCommand::override)));
  }

  private static boolean canOverride(final ServerCommandSource source) {
    return source.hasPermissionLevel(WireOverrides.PERMISSION_LEVEL);
  }

  private static int overview(final CommandContext<ServerCommandSource> ctx) {
    final ServerCommandSource source = ctx.getSource();
    final int listed = WorldSettings.showStatus(source, HardwiredConfig.SPEC);
    source.sendFeedback(() -> Text.translatable("command.hardwired.help.config"), false);
    if (canOverride(source)) {
      source.sendFeedback(() -> Text.translatable("command.hardwired.help.override"), false);
    }
    return listed;
  }

  private static int override(final CommandContext<ServerCommandSource> ctx)
      throws CommandSyntaxException {
    final ServerCommandSource source = ctx.getSource();
    final boolean on =
        WireOverrides.of(source.getServer()).toggle(source.getPlayerOrThrow().getUuid());
    source.sendFeedback(
        () ->
            Text.translatable(
                on ? "command.hardwired.override.on" : "command.hardwired.override.off"),
        true);
    return 1;
  }
}
