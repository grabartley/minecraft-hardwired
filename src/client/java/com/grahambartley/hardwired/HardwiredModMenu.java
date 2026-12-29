package com.grahambartley.hardwired;

import com.grahambartley.hardwired.config.HardwiredConfig;
import com.grahambartley.shared.config.client.api.ConfigScreens;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

public final class HardwiredModMenu implements ModMenuApi {
  @Override
  public ConfigScreenFactory<?> getModConfigScreenFactory() {
    return parent -> ConfigScreens.create(HardwiredConfig.SPEC, parent);
  }
}
