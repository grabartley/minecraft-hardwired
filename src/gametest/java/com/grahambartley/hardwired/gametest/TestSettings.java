package com.grahambartley.hardwired.gametest;

import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.api.WorldSettings;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;

final class TestSettings {

  private static final Deque<Runnable> RESTORES = new ArrayDeque<>();

  private TestSettings() {}

  static <T> void use(final ServerWorld world, final Setting<T> setting, final T value) {
    final MinecraftServer server = world.getServer();
    final T before = WorldSettings.value(setting);
    set(server, setting, value);
    RESTORES.push(() -> set(server, setting, before));
  }

  static void restore() {
    while (!RESTORES.isEmpty()) {
      RESTORES.pop().run();
    }
  }

  private static <T> void set(
      final MinecraftServer server, final Setting<T> setting, final T value) {
    WorldSettings.set(server, setting, value)
        .ifPresent(
            reason -> {
              throw new IllegalStateException(setting.id() + ": " + reason.getString());
            });
  }
}
