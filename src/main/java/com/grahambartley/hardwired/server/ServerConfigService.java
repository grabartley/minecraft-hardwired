package com.grahambartley.hardwired.server;

import com.grahambartley.hardwired.Hardwired;
import com.grahambartley.hardwired.config.HardwiredConfig;
import com.grahambartley.hardwired.network.ServerConfigPayloads.EditServerConfigC2SPayload;
import com.grahambartley.hardwired.network.ServerConfigPayloads.SyncServerConfigS2CPayload;
import com.grahambartley.hardwired.wire.WireEngine;
import java.nio.file.Path;
import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.WorldSavePath;
import net.minecraft.world.level.storage.LevelStorage;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ServerConfigService {
  public static final int OP_PERMISSION_LEVEL = 2;
  private static final String CONFIG_FOLDER = "hardwired";
  private static final String CONFIG_FILE = "server-config.json";

  private static final Logger LOGGER = LoggerFactory.getLogger(ServerConfigService.class);

  private ServerConfigService() {}

  public static void loadFromSession(final LevelStorage.Session session) {
    if (session == null) {
      Hardwired.SERVER_CONFIG = HardwiredConfig.defaults();
      return;
    }
    loadFromPath(session.getDirectory(WorldSavePath.ROOT).normalize());
  }

  public static void loadFromWorld(final MinecraftServer server) {
    if (server == null) {
      Hardwired.SERVER_CONFIG = HardwiredConfig.defaults();
      return;
    }
    loadFromPath(worldRoot(server));
  }

  private static void loadFromPath(final Path worldRoot) {
    Hardwired.SERVER_CONFIG = HardwiredConfig.loadOrCreate(configPath(worldRoot));
    LOGGER.info("Hardwired server config loaded for {}", worldRoot.getFileName());
  }

  public static boolean canEdit(final PlayerEntity player, @Nullable final MinecraftServer server) {
    return player.hasPermissionLevel(OP_PERMISSION_LEVEL)
        || (server != null && server.isHost(player.getGameProfile()));
  }

  public static void edit(
      final EditServerConfigC2SPayload payload, final ServerPlayNetworking.Context context) {
    final ServerPlayerEntity player = context.player();
    if (!canEdit(player, player.getServer())) {
      sendTo(player);
      return;
    }
    final Optional<Text> refusal = payload.config().radio().refusal();
    if (refusal.isPresent()) {
      player.sendMessage(refusal.get(), false);
      sendTo(player);
      return;
    }
    update(player.getServer(), payload.config());
  }

  public static boolean update(final MinecraftServer server, final HardwiredConfig updated) {
    if (server == null || updated == null) {
      return false;
    }
    if (!HardwiredConfig.save(configPath(worldRoot(server)), updated)) {
      return false;
    }
    Hardwired.SERVER_CONFIG = updated;
    server.getWorlds().forEach(world -> WireEngine.of(world).power().recountAll());
    broadcast(server, updated);
    return true;
  }

  public static void sendTo(final ServerPlayerEntity player) {
    ServerPlayNetworking.send(player, new SyncServerConfigS2CPayload(Hardwired.SERVER_CONFIG));
  }

  public static void broadcast(final MinecraftServer server, final HardwiredConfig config) {
    if (server == null) {
      return;
    }
    final SyncServerConfigS2CPayload payload = new SyncServerConfigS2CPayload(config);
    for (final ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
      ServerPlayNetworking.send(player, payload);
    }
  }

  static Path configPath(final Path worldRoot) {
    return worldRoot.resolve(CONFIG_FOLDER).resolve(CONFIG_FILE);
  }

  private static Path worldRoot(final MinecraftServer server) {
    return server.getSavePath(WorldSavePath.ROOT).normalize();
  }
}
