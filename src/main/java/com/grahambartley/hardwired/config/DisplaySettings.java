package com.grahambartley.hardwired.config;

import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.api.SettingUnit;

public final class DisplaySettings {

  public static final Setting<Integer> THROUGH_BLOCKS =
      Setting.integer("throughblocks", 44, 10, 100)
          .unit(SettingUnit.PERCENT)
          .jsonKey("throughBlocksPercent");
  public static final Setting<Integer> ON_SURFACE =
      Setting.integer("onsurface", 100, 30, 100)
          .unit(SettingUnit.PERCENT)
          .jsonKey("onSurfacePercent");
  public static final Setting<Boolean> SHOW_MARKERS =
      Setting.bool("showmarkers", true).jsonKey("showMarkers");
  public static final Setting<Boolean> COLOURED_LIGHT =
      Setting.bool("colouredlight", true).jsonKey("colouredLight");

  private DisplaySettings() {}
}
