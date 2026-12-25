package com.grahambartley.hardwired.client.radio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.grahambartley.hardwired.screen.BroadcastDeskScreen;
import com.grahambartley.hardwired.screen.DialScreen;
import com.grahambartley.shared.controls.Condition;
import com.grahambartley.shared.controls.client.Conditions;
import com.grahambartley.shared.controls.client.Controls;
import net.minecraft.Bootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.lwjgl.glfw.GLFW;
import org.mockito.MockedStatic;

class TalkKeyTest {

  private static final int SCAN_CODE = 0;
  private static final InputUtil.Key TALK = InputUtil.Type.KEYSYM.createFromCode(GLFW.GLFW_KEY_V);

  private static final MinecraftClient CLIENT = mock(MinecraftClient.class);

  private static MockedStatic<MinecraftClient> running;
  private static KeyBinding worldPower;
  private static KeyBinding inventoryAction;
  private static KeyBinding anyScreenAction;
  private static KeyBinding unconditioned;

  private enum Place {
    WORLD(null),
    BROADCAST_DESK(BroadcastDeskScreen.class),
    TELEPHONE(DialScreen.class),
    INVENTORY(InventoryScreen.class),
    CHAT(ChatScreen.class);

    private final Class<? extends Screen> screen;

    Place(Class<? extends Screen> screen) {
      this.screen = screen;
    }

    private Screen open() {
      return screen == null ? null : mock(screen);
    }
  }

  @BeforeAll
  static void startTheClientWithAnotherModsKeys() {
    SharedConstants.createGameVersion();
    Bootstrap.initialize();
    running = mockStatic(MinecraftClient.class);
    running.when(MinecraftClient::getInstance).thenReturn(CLIENT);
    TalkKey.register();
    worldPower = anotherModsKey("power", Conditions.inWorld());
    inventoryAction = anotherModsKey("inventory", Conditions.screen(InventoryScreen.class));
    anyScreenAction = anotherModsKey("any_screen", Conditions.screen(Screen.class));
    unconditioned = anotherModsKey("unconditioned");
  }

  @AfterAll
  static void stopTheClient() {
    running.close();
  }

  @BeforeEach
  void joinAWorldWithNoKeyShared() {
    CLIENT.currentScreen = null;
    CLIENT.player = mock(ClientPlayerEntity.class);
    when(CLIENT.player.getMainHandStack()).thenReturn(ItemStack.EMPTY);
    when(CLIENT.player.getOffHandStack()).thenReturn(ItemStack.EMPTY);
    for (KeyBinding theirs :
        new KeyBinding[] {worldPower, inventoryAction, anyScreenAction, unconditioned}) {
      theirs.setBoundKey(InputUtil.UNKNOWN_KEY);
    }
    KeyBinding.updateKeysByCode();
    KeyBinding.unpressAll();
  }

  @ParameterizedTest(name = "{0}: {1}")
  @CsvSource({
    "WORLD, false",
    "BROADCAST_DESK, true",
    "TELEPHONE, true",
    "INVENTORY, false",
    "CHAT, false"
  })
  void theTalkKeyAppliesOnlyWhereAPlayerCanTalk(Place place, boolean talks) {
    CLIENT.currentScreen = place.open();

    assertEquals(talks, talks());
  }

  @ParameterizedTest(name = "{0}: talk {1}, world power {2}")
  @CsvSource({
    "WORLD, false, true",
    "BROADCAST_DESK, true, false",
    "TELEPHONE, true, false",
    "INVENTORY, false, false"
  })
  void aWorldKeyOfAnotherModSharesTheKey(Place place, boolean talks, boolean power) {
    assertShares(worldPower, place, talks, power);
  }

  @ParameterizedTest(name = "{0}: talk {1}, inventory action {2}")
  @CsvSource({
    "BROADCAST_DESK, true, false",
    "TELEPHONE, true, false",
    "INVENTORY, false, true",
    "CHAT, false, false"
  })
  void aScreenKeyOfAnotherModSharesTheKey(Place place, boolean talks, boolean action) {
    assertShares(inventoryAction, place, talks, action);
  }

  @ParameterizedTest(name = "{0}: talk {1}, any screen action {2}")
  @CsvSource({
    "BROADCAST_DESK, true, false",
    "TELEPHONE, true, false",
    "INVENTORY, false, true",
    "CHAT, false, true"
  })
  void aKeyForEveryScreenGivesWayWhereAPlayerCanTalk(Place place, boolean talks, boolean action) {
    assertShares(anyScreenAction, place, talks, action);
  }

  @ParameterizedTest(name = "{0}: talk {1}, key with no conditions {2}")
  @CsvSource({
    "WORLD, false, true",
    "BROADCAST_DESK, true, false",
    "TELEPHONE, true, false",
    "INVENTORY, false, true"
  })
  void aKeyWithNoConditionsGivesWayWhereAPlayerCanTalk(Place place, boolean talks, boolean action) {
    assertShares(unconditioned, place, talks, action);
  }

  @Test
  void aPressInTheWorldReachesTheOtherModsWorldKey() {
    share(worldPower);

    KeyBinding.onKeyPressed(TALK);

    assertTrue(worldPower.wasPressed());
  }

  private static void assertShares(
      KeyBinding theirs, Place place, boolean talks, boolean theirsApplies) {
    share(theirs);
    CLIENT.currentScreen = place.open();

    assertEquals(talks, talks());
    assertEquals(theirsApplies, theirs.matchesKey(TALK.getCode(), SCAN_CODE));
  }

  private static boolean talks() {
    return TalkKey.matches(TALK.getCode(), SCAN_CODE);
  }

  private static KeyBinding anotherModsKey(String name, Condition... conditions) {
    return Controls.register(
        new KeyBinding(
            "key.another-mod." + name, GLFW.GLFW_KEY_UNKNOWN, "key.categories.another-mod"),
        conditions);
  }

  private static void share(KeyBinding theirs) {
    theirs.setBoundKey(TALK);
    KeyBinding.updateKeysByCode();
  }
}
