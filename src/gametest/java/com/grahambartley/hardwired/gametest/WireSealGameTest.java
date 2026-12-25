package com.grahambartley.hardwired.gametest;

import com.grahambartley.hardwired.device.DeviceActions;
import com.grahambartley.hardwired.network.OpenDevicePayload;
import com.grahambartley.hardwired.network.WireChunkPayload;
import com.grahambartley.hardwired.network.WireChunkPayload.CellView;
import com.grahambartley.hardwired.network.WireInspectPayload;
import com.grahambartley.hardwired.network.WireInspectResultPayload;
import com.grahambartley.hardwired.registry.ModBlocks;
import com.grahambartley.hardwired.registry.ModItems;
import com.grahambartley.hardwired.wire.Hue;
import com.grahambartley.hardwired.wire.LampLook;
import com.grahambartley.hardwired.wire.WireCell;
import com.grahambartley.hardwired.wire.WireEngine;
import com.grahambartley.hardwired.wire.WireFace;
import com.grahambartley.hardwired.wire.WireGrid;
import com.grahambartley.hardwired.wire.WireInspector;
import com.grahambartley.hardwired.wire.WireLaying;
import com.grahambartley.hardwired.wire.WireOverrides;
import com.grahambartley.shared.gametest.ClientActions;
import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayerItems;
import com.grahambartley.shared.gametest.TestPlayers;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.WallMountedBlock;
import net.minecraft.block.enums.BlockFace;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.state.property.Properties;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;

public class WireSealGameTest implements FabricGameTest {

  private static final String BENCH = "hardwired:bench";
  private static final int FLOOR_Y = -1;
  private static final int VIEW_TICKS = 6;
  private static final int MOVE_TICKS = 8;

  private static WireGrid grid(TestContext context) {
    return WireEngine.of(context.getWorld()).grid();
  }

  private static BlockPos standing(int x, int z) {
    return new BlockPos(x, FLOOR_Y + 1, z);
  }

  private static BlockPos onFloor(int x, int z) {
    return new BlockPos(x, FLOOR_Y, z);
  }

  private static WireFace floor(TestContext context, int x, int z) {
    return new WireFace(context.getAbsolutePos(onFloor(x, z)), Direction.UP);
  }

  private static List<WireFace> run(TestContext context, int fromX, int toX, int z) {
    return IntStream.rangeClosed(fromX, toX).mapToObj(x -> floor(context, x, z)).toList();
  }

  private static ItemStack wire(Hue hue, int count) {
    return new ItemStack(ModItems.wire(hue), count);
  }

  private static ItemStack honeycomb(int count) {
    return new ItemStack(Items.HONEYCOMB, count);
  }

  private static void lay(ServerPlayerEntity player, List<WireFace> faces, Hue hue) {
    TestPlayerItems.hold(player, wire(hue, faces.size()), ItemStack.EMPTY);
    WireLaying.lay(player, faces);
  }

  private static void layAndSeal(
      TestContext context,
      ServerPlayerEntity player,
      List<WireFace> faces,
      BlockPos waxed,
      Hue hue) {
    lay(player, faces, hue);
    TestPlayerItems.hold(player, honeycomb(1), wire(hue, 1));
    ClientActions.useOn(context, player, waxed, Direction.UP);
  }

  private static List<LampLook> openedLooks(ServerPlayerEntity player) {
    return ReceivedPackets.payloads(player, OpenDevicePayload.class).stream()
        .map(OpenDevicePayload::look)
        .toList();
  }

  private static WireCell cell(WireFace face, Hue hue, UUID owner) {
    return new WireCell(face, hue, owner);
  }

  private static int count(ServerPlayerEntity player, ItemStack kind) {
    int total = 0;
    for (ItemStack stack : player.getInventory().main) {
      total += ItemStack.areItemsEqual(stack, kind) ? stack.getCount() : 0;
    }
    for (ItemStack stack : player.getInventory().offHand) {
      total += ItemStack.areItemsEqual(stack, kind) ? stack.getCount() : 0;
    }
    return total;
  }

  private static int droppedWire(TestContext context, WireFace near, Hue hue) {
    return context
        .getWorld()
        .getEntitiesByClass(
            ItemEntity.class,
            new Box(near.pos()).expand(2),
            item -> item.getStack().isOf(ModItems.wire(hue)))
        .stream()
        .mapToInt(item -> item.getStack().getCount())
        .sum();
  }

  @GameTest(templateName = BENCH)
  public void aStrangerGetsNoPacketDataForSealedWire(TestContext context) {
    ServerPlayerEntity owner = TestPlayers.join(context, standing(4, 4));
    List<WireFace> faces = run(context, 2, 4, 2);
    layAndSeal(context, owner, faces, onFloor(2, 2), Hue.RED);
    TestPlayerItems.hold(owner, wire(Hue.RED, 1), ItemStack.EMPTY);
    ServerPlayerEntity stranger = TestPlayers.join(context, standing(5, 4));
    TestPlayerItems.hold(stranger, wire(Hue.RED, 1), ItemStack.EMPTY);
    context.waitAndRun(
        VIEW_TICKS,
        () -> {
          BlockPos sealed = faces.get(1).pos();
          context.assertTrue(
              SentWire.shownCellsAt(owner, sealed).stream().anyMatch(CellView::isSealed),
              "the owner must be sent their sealed wire");
          context.assertTrue(
              SentWire.receivedCellsAt(stranger, sealed).isEmpty(),
              "a stranger must get no packet data for sealed wire");
          TestPlayers.finish(context, owner, stranger);
        });
  }

  @GameTest(templateName = BENCH)
  public void aPanelSendsASealedLookOnlyToThoseWhoMaySeeIt(TestContext context) {
    ServerPlayerEntity owner = TestPlayers.join(context, standing(4, 4));
    ServerPlayerEntity stranger = TestPlayers.join(context, standing(5, 4));
    ServerPlayerEntity operator = TestPlayers.join(context, standing(3, 4));
    TestPlayers.setOperator(operator, true);
    ClientActions.command(operator, "hardwired override");
    BlockPos panel = standing(3, 2);
    context.setBlockState(
        panel,
        ModBlocks.CONTROL_PANEL.getDefaultState().with(WallMountedBlock.FACE, BlockFace.FLOOR));
    layAndSeal(context, owner, run(context, 2, 4, 2), onFloor(2, 2), Hue.RED);
    LampLook sealedLook = new LampLook(Hue.BLUE, 5);
    context.waitAndRun(
        VIEW_TICKS,
        () -> {
          BlockPos opened = context.getAbsolutePos(panel);
          WireEngine.of(context.getWorld()).applyLook(opened, sealedLook);
          DeviceActions.open(owner, opened);
          DeviceActions.open(stranger, opened);
          DeviceActions.open(operator, opened);
          context.assertTrue(
              openedLooks(owner).equals(List.of(sealedLook)), "the owner sees their look");
          context.assertTrue(
              openedLooks(stranger).equals(List.of(LampLook.DEFAULT)),
              "a stranger must get the default look, not the sealed one");
          context.assertTrue(
              openedLooks(operator).equals(List.of(sealedLook)), "override shows the look");
          TestPlayers.finish(context, owner, stranger, operator);
        });
  }

  @GameTest(templateName = BENCH)
  public void aStrangerStopsSeeingWireOnceItIsSealed(TestContext context) {
    ServerPlayerEntity owner = TestPlayers.join(context, standing(4, 4));
    ServerPlayerEntity stranger = TestPlayers.join(context, standing(5, 4));
    List<WireFace> faces = run(context, 2, 4, 2);
    lay(owner, faces, Hue.RED);
    TestPlayerItems.hold(stranger, wire(Hue.RED, 1), ItemStack.EMPTY);
    context.waitAndRun(
        VIEW_TICKS,
        () -> {
          context.assertFalse(
              SentWire.shownCellsAt(stranger, faces.get(1).pos()).isEmpty(),
              "open wire is seen by anyone");
          TestPlayerItems.hold(owner, honeycomb(1), wire(Hue.RED, 1));
          ClientActions.useOn(context, owner, onFloor(3, 2), Direction.UP);
          context.waitAndRun(
              VIEW_TICKS,
              () -> {
                context.assertTrue(
                    SentWire.shownCellsAt(stranger, faces.get(1).pos()).isEmpty(),
                    "sealing must take the wire out of a stranger's view");
                TestPlayers.finish(context, owner, stranger);
              });
        });
  }

  @GameTest(templateName = BENCH)
  public void theInspectorRefusesSealedWire(TestContext context) {
    ServerPlayerEntity owner = TestPlayers.join(context, standing(4, 4));
    ServerPlayerEntity stranger = TestPlayers.join(context, standing(5, 4));
    List<WireFace> faces = run(context, 2, 4, 2);
    layAndSeal(context, owner, faces, onFloor(2, 2), Hue.RED);
    TestPlayerItems.hold(owner, wire(Hue.RED, 1), ItemStack.EMPTY);
    TestPlayerItems.hold(stranger, wire(Hue.RED, 1), ItemStack.EMPTY);
    WireInspectPayload request = new WireInspectPayload(faces.get(0), Hue.RED.ordinal());
    WireInspector.inspect(owner, request);
    WireInspector.inspect(stranger, request);
    context.assertTrue(
        ReceivedPackets.payloads(owner, WireInspectResultPayload.class).size() == 1,
        "the owner may inspect their wire");
    context.assertTrue(
        ReceivedPackets.payloads(stranger, WireInspectResultPayload.class).size() == 0,
        "a stranger gets no reply at all");
    TestPlayers.finish(context, owner, stranger);
  }

  @GameTest(templateName = BENCH)
  public void twoPlayersSealingInOneTickUseOneHoneycomb(TestContext context) {
    ServerPlayerEntity first = TestPlayers.join(context, standing(3, 4));
    ServerPlayerEntity second = TestPlayers.join(context, standing(4, 4));
    List<WireFace> faces = run(context, 2, 4, 2);
    lay(first, faces, Hue.PLAIN);
    TestPlayerItems.hold(first, honeycomb(2), wire(Hue.PLAIN, 1));
    TestPlayerItems.hold(second, honeycomb(2), wire(Hue.PLAIN, 1));
    ClientActions.useOn(context, first, onFloor(2, 2), Direction.UP);
    ClientActions.useOn(context, second, onFloor(4, 2), Direction.UP);
    int honeycombs = count(first, honeycomb(1)) + count(second, honeycomb(1));
    context.assertTrue(honeycombs == 3, "one seal must use one honeycomb, left " + honeycombs);
    context.assertTrue(
        first
            .getUuid()
            .equals(
                grid(context).networkOf(cell(faces.get(1), Hue.PLAIN, first.getUuid())).owner()),
        "the first request wins the seal");
    TestPlayers.finish(context, first, second);
  }

  @GameTest(templateName = BENCH)
  public void sealingTwiceInOneTickUsesOneHoneycomb(TestContext context) {
    ServerPlayerEntity owner = TestPlayers.join(context, standing(3, 4));
    List<WireFace> faces = run(context, 2, 4, 2);
    lay(owner, faces, Hue.PLAIN);
    TestPlayerItems.hold(owner, honeycomb(2), wire(Hue.PLAIN, 1));
    ClientActions.useOn(context, owner, onFloor(2, 2), Direction.UP);
    ClientActions.useOn(context, owner, onFloor(4, 2), Direction.UP);
    context.assertTrue(count(owner, honeycomb(1)) == 1, "a sealed network takes no more wax");
    TestPlayers.finish(context, owner);
  }

  @GameTest(templateName = BENCH)
  public void aStrangerCannotCutSealedWire(TestContext context) {
    ServerPlayerEntity owner = TestPlayers.join(context, standing(4, 4));
    ServerPlayerEntity stranger = TestPlayers.join(context, standing(5, 4));
    List<WireFace> faces = run(context, 2, 4, 2);
    layAndSeal(context, owner, faces, onFloor(2, 2), Hue.RED);
    TestPlayerItems.hold(stranger, wire(Hue.RED, 1), ItemStack.EMPTY);
    WireLaying.remove(stranger, faces.get(1));
    context.assertTrue(
        grid(context).contains(cell(faces.get(1), Hue.RED, owner.getUuid())), "wire must stay");
    context.assertTrue(count(stranger, wire(Hue.RED, 1)) == 1, "a stranger gains nothing");
    TestPlayers.finish(context, owner, stranger);
  }

  @GameTest(templateName = BENCH)
  public void hiddenWireNeverDecidesWhichWireIsCut(TestContext context) {
    ServerPlayerEntity owner = TestPlayers.join(context, standing(4, 4));
    ServerPlayerEntity stranger = TestPlayers.join(context, standing(5, 4));
    List<WireFace> faces = run(context, 2, 3, 2);
    layAndSeal(context, owner, faces, onFloor(2, 2), Hue.RED);
    lay(stranger, faces.subList(0, 1), Hue.BLUE);
    TestPlayerItems.hold(stranger, wire(Hue.RED, 1), ItemStack.EMPTY);
    WireLaying.remove(stranger, faces.get(0));
    context.assertFalse(
        grid(context).contains(new WireCell(faces.get(0), Hue.BLUE)),
        "holding red with hidden red below, the visible blue wire is the one cut");
    context.assertTrue(
        grid(context).contains(cell(faces.get(0), Hue.RED, owner.getUuid())), "sealed wire stays");
    TestPlayers.finish(context, owner, stranger);
  }

  @GameTest(templateName = BENCH)
  public void aStrangersWireSitsOnAndBesideSealedWireWithNoSign(TestContext context) {
    ServerPlayerEntity owner = TestPlayers.join(context, standing(4, 4));
    ServerPlayerEntity stranger = TestPlayers.join(context, standing(5, 4));
    List<WireFace> faces = run(context, 2, 4, 2);
    layAndSeal(context, owner, faces, onFloor(2, 2), Hue.RED);
    WireFace shared = faces.get(1);
    WireFace beside = floor(context, 5, 2);
    lay(stranger, List.of(shared, beside), Hue.RED);
    TestPlayerItems.hold(stranger, wire(Hue.RED, 1), ItemStack.EMPTY);
    WireGrid grid = grid(context);
    context.assertTrue(
        stranger.getMainHandStack().getCount() == 1
            && grid.networkOf(new WireCell(shared, Hue.RED)).size() == 1
            && grid.networkOf(new WireCell(beside, Hue.RED)).size() == 1,
        "each stranger's wire must stand alone");
    context.assertTrue(
        grid.networkOf(cell(faces.get(0), Hue.RED, owner.getUuid())).size() == 3,
        "the sealed network must not grow");
    context.waitAndRun(
        VIEW_TICKS,
        () -> {
          CellView view = SentWire.shownCellsAt(stranger, shared.pos()).get(0);
          context.assertTrue(
              SentWire.shownCellsAt(stranger, shared.pos()).size() == 1
                  && view.arms() == 0
                  && (view.flags() & WireChunkPayload.LOOSE_END) != 0
                  && !view.isSealed(),
              "the stranger must see a lone open wire and nothing else: " + view);
          TestPlayers.finish(context, owner, stranger);
        });
  }

  @GameTest(templateName = BENCH)
  public void joiningASealedNetworkSealsOpenWireAtNoCost(TestContext context) {
    ServerPlayerEntity owner = TestPlayers.join(context, standing(4, 4));
    ServerPlayerEntity stranger = TestPlayers.join(context, standing(5, 4));
    layAndSeal(context, owner, run(context, 1, 2, 2), onFloor(1, 2), Hue.PLAIN);
    lay(stranger, run(context, 4, 5, 2), Hue.PLAIN);
    lay(owner, run(context, 3, 3, 2), Hue.PLAIN);
    WireCell far = cell(floor(context, 5, 2), Hue.PLAIN, owner.getUuid());
    context.assertTrue(grid(context).contains(far), "connected open wire must become sealed");
    context.assertTrue(grid(context).networkOf(far).size() == 5, "all of it is one network");
    context.assertFalse(
        grid(context).contains(new WireCell(far.face(), Hue.PLAIN)), "no open copy may stay");
    TestPlayers.finish(context, owner, stranger);
  }

  @GameTest(templateName = BENCH)
  public void networksOfDifferentOwnersNeverJoin(TestContext context) {
    ServerPlayerEntity first = TestPlayers.join(context, standing(3, 4));
    ServerPlayerEntity second = TestPlayers.join(context, standing(4, 4));
    layAndSeal(context, first, run(context, 1, 3, 2), onFloor(1, 2), Hue.PLAIN);
    layAndSeal(context, second, run(context, 4, 6, 2), onFloor(4, 2), Hue.PLAIN);
    context.assertTrue(
        grid(context).networkOf(cell(floor(context, 3, 2), Hue.PLAIN, first.getUuid())).size() == 3
            && grid(context)
                    .networkOf(cell(floor(context, 4, 2), Hue.PLAIN, second.getUuid()))
                    .size()
                == 3,
        "touching lines of two owners must stay apart");
    TestPlayers.finish(context, first, second);
  }

  @GameTest(templateName = BENCH)
  public void overrideOpensSealedWireToAnOperatorOnly(TestContext context) {
    ServerPlayerEntity owner = TestPlayers.join(context, standing(4, 4));
    ServerPlayerEntity operator = TestPlayers.join(context, standing(5, 4));
    ServerPlayerEntity visitor = TestPlayers.join(context, standing(3, 4));
    List<WireFace> faces = run(context, 2, 4, 2);
    layAndSeal(context, owner, faces, onFloor(2, 2), Hue.RED);
    TestPlayers.setOperator(operator, true);
    TestPlayerItems.hold(operator, wire(Hue.RED, 1), ItemStack.EMPTY);
    TestPlayerItems.hold(visitor, wire(Hue.RED, 1), ItemStack.EMPTY);
    ClientActions.command(visitor, "hardwired override");
    context.assertFalse(
        WireOverrides.of(context.getWorld().getServer()).isOn(visitor.getUuid()),
        "the command is for operators");
    context.waitAndRun(
        VIEW_TICKS,
        () -> {
          context.assertTrue(
              SentWire.receivedCellsAt(operator, faces.get(1).pos()).isEmpty(),
              "an operator sees nothing until override is on");
          ClientActions.command(operator, "hardwired override");
          context.waitAndRun(
              VIEW_TICKS,
              () -> {
                context.assertFalse(
                    SentWire.shownCellsAt(operator, faces.get(1).pos()).isEmpty(),
                    "override shows the wire");
                TestPlayers.setOperator(operator, false);
                context.waitAndRun(
                    VIEW_TICKS,
                    () -> {
                      context.assertTrue(
                          SentWire.shownCellsAt(operator, faces.get(1).pos()).isEmpty(),
                          "losing operator status must end the override");
                      TestPlayers.setOperator(operator, true);
                      WireLaying.remove(operator, faces.get(2));
                      context.assertFalse(
                          grid(context).contains(cell(faces.get(2), Hue.RED, owner.getUuid())),
                          "override lets an operator cut sealed wire");
                      ClientActions.command(operator, "hardwired override");
                      WireLaying.remove(operator, faces.get(1));
                      context.assertTrue(
                          grid(context).contains(cell(faces.get(1), Hue.RED, owner.getUuid())),
                          "with override off the operator is a stranger again");
                      TestPlayers.finish(context, owner, operator, visitor);
                    });
              });
        });
  }

  @GameTest(templateName = BENCH)
  public void anAxeRemovesTheOwnersSealAndReturnsNothing(TestContext context) {
    ServerPlayerEntity owner = TestPlayers.join(context, standing(4, 4));
    ServerPlayerEntity stranger = TestPlayers.join(context, standing(5, 4));
    List<WireFace> faces = run(context, 2, 4, 2);
    layAndSeal(context, owner, faces, onFloor(2, 2), Hue.RED);
    ItemStack strangersAxe = new ItemStack(Items.IRON_AXE);
    TestPlayerItems.hold(stranger, strangersAxe, wire(Hue.RED, 1));
    ClientActions.useOn(context, stranger, onFloor(2, 2), Direction.UP);
    context.assertTrue(
        grid(context).contains(cell(faces.get(0), Hue.RED, owner.getUuid())),
        "a stranger cannot remove a seal");
    context.assertTrue(strangersAxe.getDamage() == 0, "a refused axe takes no wear");
    ItemStack axe = new ItemStack(Items.IRON_AXE);
    TestPlayerItems.hold(owner, axe, wire(Hue.RED, 1));
    ClientActions.useOn(context, owner, onFloor(2, 2), Direction.UP);
    context.assertTrue(
        grid(context).contains(new WireCell(faces.get(2), Hue.RED)), "the whole network must open");
    context.assertTrue(count(owner, honeycomb(1)) == 0, "no honeycomb comes back");
    context.assertTrue(axe.getDamage() == 1, "scraping wears the axe as scraping copper does");
    TestPlayers.finish(context, owner, stranger);
  }

  @GameTest(templateName = BENCH)
  public void removingASealOverOpenWireConservesWire(TestContext context) {
    ServerPlayerEntity owner = TestPlayers.join(context, standing(4, 4));
    ServerPlayerEntity stranger = TestPlayers.join(context, standing(5, 4));
    List<WireFace> faces = run(context, 2, 3, 2);
    layAndSeal(context, owner, faces, onFloor(2, 2), Hue.RED);
    lay(stranger, faces.subList(0, 1), Hue.RED);
    TestPlayerItems.hold(owner, new ItemStack(Items.IRON_AXE), wire(Hue.RED, 1));
    ClientActions.useOn(context, owner, onFloor(3, 2), Direction.UP);
    context.assertTrue(
        grid(context).networkOf(new WireCell(faces.get(1), Hue.RED)).size() == 2,
        "two wires on one face become one network");
    context.assertTrue(droppedWire(context, faces.get(0), Hue.RED) == 1, "the spare wire drops");
    TestPlayers.finish(context, owner, stranger);
  }

  @GameTest(templateName = BENCH)
  public void honeycombOnHiddenWireWaxesCopperAsUsual(TestContext context) {
    ServerPlayerEntity owner = TestPlayers.join(context, standing(4, 4));
    ServerPlayerEntity stranger = TestPlayers.join(context, standing(5, 4));
    BlockPos host = standing(3, 2);
    context.setBlockState(host, Blocks.COPPER_BLOCK);
    WireFace face = new WireFace(context.getAbsolutePos(host), Direction.UP);
    layAndSeal(context, owner, List.of(face), host, Hue.RED);
    context.expectBlock(Blocks.COPPER_BLOCK, host);
    TestPlayerItems.hold(stranger, honeycomb(1), wire(Hue.RED, 1));
    ClientActions.useOn(context, stranger, host, Direction.UP);
    context.expectBlock(Blocks.WAXED_COPPER_BLOCK, host);
    TestPlayers.finish(context, owner, stranger);
  }

  @GameTest(templateName = BENCH)
  public void anOwnerWhoLeavesKeepsTheSealUntilAnOperatorClearsIt(TestContext context) {
    ServerPlayerEntity owner = TestPlayers.join(context, standing(4, 4));
    ServerPlayerEntity stranger = TestPlayers.join(context, standing(5, 4));
    ServerPlayerEntity operator = TestPlayers.join(context, standing(3, 4));
    List<WireFace> faces = run(context, 2, 4, 2);
    layAndSeal(context, owner, faces, onFloor(2, 2), Hue.RED);
    UUID ownerId = owner.getUuid();
    TestPlayers.leave(owner);
    TestPlayerItems.hold(stranger, wire(Hue.RED, 1), ItemStack.EMPTY);
    WireLaying.remove(stranger, faces.get(0));
    context.assertTrue(
        grid(context).contains(cell(faces.get(0), Hue.RED, ownerId)),
        "the seal outlives its owner");
    TestPlayers.setOperator(operator, true);
    ClientActions.command(operator, "hardwired override");
    TestPlayerItems.hold(operator, new ItemStack(Items.IRON_AXE), wire(Hue.RED, 1));
    ClientActions.useOn(context, operator, onFloor(2, 2), Direction.UP);
    context.assertTrue(
        grid(context).contains(new WireCell(faces.get(0), Hue.RED)),
        "an operator using override can clear it");
    TestPlayers.finish(context, stranger, operator);
  }

  @GameTest(templateName = BENCH)
  public void breakingTheBlockDropsSealedWireForAnyone(TestContext context) {
    ServerPlayerEntity owner = TestPlayers.join(context, standing(4, 4));
    BlockPos host = standing(3, 2);
    context.setBlockState(host, Blocks.STONE);
    WireFace face = new WireFace(context.getAbsolutePos(host), Direction.UP);
    layAndSeal(context, owner, List.of(face), host, Hue.RED);
    context.setBlockState(host, Blocks.AIR);
    context.waitAndRun(
        VIEW_TICKS,
        () -> {
          context.assertFalse(
              grid(context).contains(cell(face, Hue.RED, owner.getUuid())),
              "the wire must come off");
          context.assertTrue(droppedWire(context, face, Hue.RED) == 1, "the wire must drop");
          TestPlayers.finish(context, owner);
        });
  }

  @GameTest(templateName = BENCH)
  public void aPistonCarriesTheSealWithItsWire(TestContext context) {
    UUID owner = UUID.randomUUID();
    BlockPos host = standing(3, 3);
    context.setBlockState(
        standing(2, 3), Blocks.PISTON.getDefaultState().with(Properties.FACING, Direction.EAST));
    context.setBlockState(host, Blocks.STONE);
    WireFace face = new WireFace(context.getAbsolutePos(host), Direction.UP);
    WireEngine.of(context.getWorld()).lay(cell(face, Hue.PLAIN, owner));
    context.setBlockState(standing(2, 3).west(), Blocks.REDSTONE_BLOCK);
    context.waitAndRun(
        MOVE_TICKS,
        () -> {
          WireFace landed = new WireFace(context.getAbsolutePos(host.east()), Direction.UP);
          context.assertTrue(
              grid(context).contains(cell(landed, Hue.PLAIN, owner)),
              "the seal must land with the wire");
          context.assertFalse(
              grid(context).contains(new WireCell(landed, Hue.PLAIN)), "it must not land open");
          context.complete();
        });
  }
}
