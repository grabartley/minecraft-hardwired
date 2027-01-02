package com.grahambartley.hardwired.device;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.grahambartley.hardwired.MinecraftBootstrap;
import com.grahambartley.hardwired.MockVisitor;
import com.grahambartley.hardwired.block.CircuitBoardBlockEntity;
import com.grahambartley.hardwired.circuit.Design;
import com.grahambartley.hardwired.circuit.DesignText;
import com.grahambartley.hardwired.circuit.Part;
import com.grahambartley.hardwired.circuit.PartType;
import com.grahambartley.hardwired.circuit.Refusal;
import com.grahambartley.hardwired.network.CircuitActionPayload;
import com.grahambartley.hardwired.network.CircuitResultPayload;
import com.grahambartley.hardwired.registry.ModBlocks;
import java.util.List;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

@ExtendWith(MinecraftBootstrap.class)
class CircuitActionsTest {

  private static final BlockPos BOARD = new BlockPos(3, 64, 3);
  private static final int START = 100;
  private static final Design SAVED =
      new Design(Design.EMPTY.sides(), List.of(Part.of(PartType.NOT, 1, 1)), List.of());
  private static final Design SECOND =
      new Design(Design.EMPTY.sides(), List.of(Part.of(PartType.AND, 1, 1)), List.of());
  private static final String SAVED_MESSAGE = "screen.hardwired.circuit.saved";

  private final MockVisitor visitor = new MockVisitor().atTick(START);
  private final CircuitBoardBlockEntity board = mock(CircuitBoardBlockEntity.class);

  @BeforeEach
  void placeBoard() {
    when(board.getPos()).thenReturn(BOARD);
    when(board.design()).thenReturn(Design.EMPTY);
    when(visitor.player.getStackInHand(any())).thenReturn(ItemStack.EMPTY);
    visitor.place(BOARD, ModBlocks.CIRCUIT_BOARD.getDefaultState(), board);
  }

  private void act(CircuitAction action, String text) {
    CircuitActions.act(visitor.player, new CircuitActionPayload(BOARD, action.ordinal(), text));
  }

  private List<String> replies() {
    return visitor.received(CircuitResultPayload.class).stream()
        .map(CircuitResultPayload::message)
        .toList();
  }

  private void assertRefused(Refusal reason) {
    assertEquals(List.of(reason.key()), replies());
    verify(board, never()).setDesign(any(), anyBoolean());
  }

  @Test
  void aSaveReachesTheBoard() {
    act(CircuitAction.SAVE, DesignText.encode(SAVED));
    verify(board).setDesign(SAVED, false);
    assertEquals(List.of(SAVED_MESSAGE), replies());
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(MockVisitor.Bar.class)
  void aBarredPlayerChangesNothingAndGetsNoReply(MockVisitor.Bar bar) {
    visitor.barred(bar);
    act(CircuitAction.SAVE, DesignText.encode(SAVED));
    verifyNoInteractions(board);
    assertEquals(List.of(), replies());
  }

  @Test
  void anotherBlockGetsNoReply() {
    visitor.place(BOARD, ModBlocks.CONTROLLER.getDefaultState(), null);
    act(CircuitAction.SAVE, DesignText.encode(SAVED));
    assertEquals(List.of(), replies());
  }

  @Test
  void anUnknownActionNumberGetsNoReply() {
    CircuitActions.act(visitor.player, new CircuitActionPayload(BOARD, 99, "HWC1|uuuu||"));
    assertEquals(List.of(), replies());
  }

  @ParameterizedTest(name = "a second save {0} ticks later lands: {1}")
  @CsvSource({"0,false", "3,false", "4,true"})
  void aSecondActionTooSoonIsHeldBack(int gap, boolean lands) {
    act(CircuitAction.SAVE, DesignText.encode(SAVED));
    visitor.atTick(START + gap);
    act(CircuitAction.SAVE, DesignText.encode(SECOND));
    assertEquals(List.of(SAVED_MESSAGE, lands ? SAVED_MESSAGE : Refusal.TOO_FAST.key()), replies());
    verify(board, lands ? times(1) : never()).setDesign(SECOND, false);
  }

  @ParameterizedTest(name = "{1}")
  @CsvSource({"HWC1|uuuu|not:1:1:0|4:4:0,LOOP_WITHOUT_DELAY", "not a design at all,BAD_TEXT"})
  void aHostilePasteIsRefusedAndKeepsTheDesign(String text, Refusal reason) {
    act(CircuitAction.PASTE, text);
    assertRefused(reason);
  }

  @Test
  void loadingWithNoCircuitBlockInHandIsRefused() {
    when(visitor.player.getStackInHand(any())).thenReturn(new ItemStack(Items.REDSTONE));
    act(CircuitAction.LOAD, "");
    assertRefused(Refusal.NOT_HOLDING_CIRCUIT);
  }

  @Test
  void anEmptyBoardMakesNothingAndCostsNothing() {
    PlayerInventory inventory = mock(PlayerInventory.class);
    when(visitor.player.getInventory()).thenReturn(inventory);
    act(CircuitAction.MAKE, "");
    assertRefused(Refusal.EMPTY);
    verifyNoInteractions(inventory);
  }
}
