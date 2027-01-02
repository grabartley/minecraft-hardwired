package com.grahambartley.hardwired.gametest;

import static com.grahambartley.hardwired.gametest.RadioStage.*;

import com.grahambartley.hardwired.Hardwired;
import com.grahambartley.hardwired.block.RedstoneCellBlockEntity;
import com.grahambartley.hardwired.block.SpeakerBlockEntity;
import com.grahambartley.hardwired.device.DeviceStatus;
import com.grahambartley.hardwired.network.VoiceFramePayload;
import com.grahambartley.hardwired.radio.DeskAction;
import com.grahambartley.hardwired.radio.DeskVoice;
import com.grahambartley.hardwired.radio.Frequency;
import com.grahambartley.hardwired.radio.ReceptionMix;
import com.grahambartley.hardwired.radio.StationRegistry;
import com.grahambartley.hardwired.radio.VoiceFormat;
import com.grahambartley.hardwired.registry.ModBlocks;
import com.grahambartley.hardwired.wire.WireEngine;
import com.grahambartley.shared.gametest.TestAdvancements;
import com.grahambartley.shared.gametest.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public class VoiceGameTest implements FabricGameTest {

  private static final int ON_AIR_TICKS = SETTLE + BEAT;
  private static final Identifier LIVE_MIC = Identifier.of(Hardwired.MOD_ID, "live_mic");
  private static final byte[] FRAME = new byte[VoiceFormat.MOST_FRAME_BYTES];

  private static ServerPlayerEntity goOnAir(TestContext context) {
    buildStation(context, 2000);
    ServerPlayerEntity player = playerAt(context, 3);
    act(context, player, PANEL, DeskAction.TOGGLE_AIR);
    return player;
  }

  private static void takeMic(TestContext context, ServerPlayerEntity player) {
    act(context, player, PANEL, DeskAction.TAKE_MIC);
    context.assertTrue(
        player.getUuid().equals(desk(context).mic().speaker()), "the mic must be taken");
  }

  private static void send(TestContext context, ServerPlayerEntity player, byte[] frame) {
    DeskVoice.frame(player, new VoiceFramePayload(context.getAbsolutePos(PANEL), frame));
  }

  @GameTest(templateName = BENCH, batchId = BATCH, tickLimit = 80)
  public void aSealedDeskGivesItsMicOnlyToTheOwner(TestContext context) {
    TestPower.keepFed(context);
    ServerPlayerEntity owner = goOnAir(context);
    ServerPlayerEntity stranger = playerAt(context, 4);
    WireEngine engine = WireEngine.of(context.getWorld());
    engine.grid().networksTouching(context.getAbsolutePos(PANEL)).stream()
        .findFirst()
        .ifPresent(network -> engine.reown(network, owner.getUuid()));
    context.waitAndRun(
        ON_AIR_TICKS,
        () -> {
          act(context, stranger, PANEL, DeskAction.TAKE_MIC);
          context.assertTrue(desk(context).mic().speaker() == null, "a stranger gets no mic");
          act(context, owner, PANEL, DeskAction.TAKE_MIC);
          context.assertTrue(
              owner.getUuid().equals(desk(context).mic().speaker()), "the owner gets the mic");
          TestPlayers.finish(context, owner, stranger);
        });
  }

  @GameTest(templateName = BENCH, batchId = BATCH, tickLimit = 100)
  public void speakingToAReceivingRadioEarnsLiveMic(TestContext context) {
    TestPower.keepFed(context);
    ServerPlayerEntity player = goOnAir(context);
    context.waitAndRun(
        ON_AIR_TICKS + 2L * BEAT,
        () -> {
          expectStatus(context, RADIO, DeviceStatus.RUNNING);
          context.assertTrue(
              radio(context).station().equals(context.getAbsolutePos(PANEL)),
              "the Radio must know its station even with no song");
          act(context, player, PANEL, DeskAction.TAKE_MIC);
          send(context, player, FRAME);
          context.assertTrue(
              TestAdvancements.hasEarned(player, LIVE_MIC), "speaking to a Radio earns Live Mic");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(templateName = BENCH, batchId = BATCH, tickLimit = 100)
  public void aSpeakerFollowsItsRadiosStationAndDial(TestContext context) {
    TestPower.keepFed(context);
    ServerPlayerEntity player = goOnAir(context);
    context.waitAndRun(
        ON_AIR_TICKS + 2L * BEAT,
        () -> {
          expectStatus(context, SPEAKER, DeviceStatus.RUNNING);
          context.assertTrue(
              context.getAbsolutePos(PANEL).equals(speaker(context).station()),
              "the Speaker must know the station");
          context.assertTrue(
              speaker(context).dial() == radio(context).frequency(),
              "the Speaker must follow the dial");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(templateName = BENCH, batchId = BATCH, tickLimit = 100)
  public void breakingARadioTakesItOutOfTheAudience(TestContext context) {
    TestPower.keepFed(context);
    ServerPlayerEntity player = goOnAir(context);
    context.waitAndRun(
        ON_AIR_TICKS + 2L * BEAT,
        () -> {
          BlockPos panel = context.getAbsolutePos(PANEL);
          StationRegistry stations = StationRegistry.of(context.getWorld());
          context.assertTrue(
              stations.tunedTo(panel).contains(radio(context)),
              "the Radio must be in the audience");
          var radio = radio(context);
          context.setBlockState(RADIO, net.minecraft.block.Blocks.AIR);
          context.assertFalse(stations.tunedTo(panel).contains(radio), "a broken Radio must leave");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(templateName = BENCH, batchId = BATCH, tickLimit = 160)
  public void theMicIsFreedByWalkingAwayLeavingOrGoingOffTheAir(TestContext context) {
    TestPower.keepFed(context);
    ServerPlayerEntity first = goOnAir(context);
    ServerPlayerEntity leaver = playerAt(context, 4);
    BlockPos panel = context.getAbsolutePos(PANEL);
    context.waitAndRun(
        ON_AIR_TICKS,
        () -> {
          takeMic(context, first);
          first.requestTeleport(panel.getX() + 40.0, panel.getY(), panel.getZ());
          context.waitAndRun(
              BEAT + 2,
              () -> {
                context.assertTrue(desk(context).mic().speaker() == null, "out of reach frees it");
                takeMic(context, leaver);
                TestPlayers.leave(leaver);
                context.waitAndRun(
                    BEAT + 2,
                    () -> {
                      context.assertTrue(
                          desk(context).mic().speaker() == null, "a leaver frees it");
                      ServerPlayerEntity last = playerAt(context, 4);
                      takeMic(context, last);
                      act(context, last, PANEL, DeskAction.TOGGLE_AIR);
                      context.assertTrue(desk(context).mic().speaker() == null, "off air frees it");
                      TestPlayers.finish(context, first, last);
                    });
              });
        });
  }

  @GameTest(templateName = BENCH, batchId = BATCH, tickLimit = 60)
  public void aSpeakerHissesWithItsRadio(TestContext context) {
    RedstoneCellBlockEntity cell = wiredCell(context, 50);
    context.setBlockState(RADIO, ModBlocks.RADIO);
    context.setBlockState(SPEAKER, ModBlocks.SPEAKER);
    radio(context).set(true, Frequency.MAX, ReceptionMix.MAX_VOLUME);
    context.waitAndRun(
        SETTLE + BEAT,
        () -> {
          SpeakerBlockEntity speaker = context.getBlockEntity(SPEAKER);
          context.assertTrue(speaker.hisses(), "a Speaker repeats its Radio's static");
          cell.setCharge(0);
          context.waitAndRun(
              BEAT + 2,
              () -> {
                context.assertFalse(speaker.hisses(), "and stops with it");
                context.complete();
              });
        });
  }

  @GameTest(templateName = BENCH, batchId = BATCH, tickLimit = 60)
  public void anEmptyDialHissesOnlyWithChargeOnTheWire(TestContext context) {
    RedstoneCellBlockEntity cell = wiredCell(context, 50);
    context.setBlockState(RADIO, ModBlocks.RADIO);
    radio(context).set(true, Frequency.MAX, ReceptionMix.MAX_VOLUME);
    context.waitAndRun(
        SETTLE + BEAT,
        () -> {
          expectStatus(context, RADIO, DeviceStatus.NO_STATION);
          context.assertTrue(radio(context).hisses(), "a charged Radio hisses");
          cell.setCharge(0);
          context.waitAndRun(
              BEAT + 2,
              () -> {
                context.assertFalse(radio(context).hisses(), "an empty cell gives no hiss");
                context.complete();
              });
        });
  }
}
