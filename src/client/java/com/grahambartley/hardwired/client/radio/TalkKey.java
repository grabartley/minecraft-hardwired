package com.grahambartley.hardwired.client.radio;

import com.grahambartley.hardwired.screen.BroadcastDeskScreen;
import com.grahambartley.hardwired.screen.DialScreen;
import com.grahambartley.shared.controls.client.Conditions;
import com.grahambartley.shared.controls.client.Controls;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class TalkKey {

  private static KeyBinding binding;

  private TalkKey() {}

  public static void register() {
    binding =
        Controls.register(
            new KeyBinding(
                "key.hardwired.talk",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_V,
                "key.categories.hardwired"),
            Conditions.anyOf(
                Conditions.screen(BroadcastDeskScreen.class), Conditions.screen(DialScreen.class)));
  }

  public static boolean matches(int keyCode, int scanCode) {
    return binding.matchesKey(keyCode, scanCode);
  }
}
