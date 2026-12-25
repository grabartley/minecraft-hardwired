package com.grahambartley.hardwired.network.handler;

import com.grahambartley.hardwired.network.ServerConfigPayloads.EditServerConfigC2SPayload;
import com.grahambartley.hardwired.server.ServerConfigService;
import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class ServerConfigNetworkHandler {

  private ServerConfigNetworkHandler() {}

  public static void handleEditServerConfig(
      final EditServerConfigC2SPayload payload, final ServerPlayNetworking.Context context) {
    final ServerPlayerEntity player = context.player();
    if (!ServerConfigService.canEdit(player, player.getServer())) {
      ServerConfigService.sendTo(player);
      return;
    }
    final Optional<Text> refusal = payload.config().radio().refusal();
    if (refusal.isPresent()) {
      player.sendMessage(refusal.get(), false);
      ServerConfigService.sendTo(player);
      return;
    }
    ServerConfigService.update(player.getServer(), payload.config());
  }
}
