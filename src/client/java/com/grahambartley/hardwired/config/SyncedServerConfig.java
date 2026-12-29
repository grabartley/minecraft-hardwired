package com.grahambartley.hardwired.config;

import com.grahambartley.shared.config.api.ConfigValues;
import com.grahambartley.shared.config.client.api.SyncedSettings;
import java.util.function.Supplier;

public final class SyncedServerConfig {

  private static final Supplier<HardwiredConfig> CURRENT =
      ConfigValues.derived(
          () -> SyncedSettings.values(HardwiredConfig.SPEC), HardwiredConfig::from);

  private SyncedServerConfig() {}

  public static HardwiredConfig get() {
    return CURRENT.get();
  }
}
