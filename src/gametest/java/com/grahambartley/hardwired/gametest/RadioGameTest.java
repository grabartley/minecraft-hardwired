package com.grahambartley.hardwired.gametest;

import static com.grahambartley.hardwired.gametest.RadioStage.*;

import com.grahambartley.hardwired.block.BroadcastDeskBlock;
import com.grahambartley.hardwired.block.RadioBlock;
import com.grahambartley.hardwired.block.RadioBlockEntity;
import com.grahambartley.hardwired.block.RedstoneCellBlockEntity;
import com.grahambartley.hardwired.block.SpeakerBlock;
import com.grahambartley.hardwired.config.PowerRatings;
import com.grahambartley.hardwired.config.RadioSettings;
import com.grahambartley.hardwired.device.DeviceStatus;
import com.grahambartley.hardwired.radio.DeskAction;
import com.grahambartley.hardwired.radio.Frequency;
import com.grahambartley.hardwired.radio.ReceptionMix;
import com.grahambartley.hardwired.radio.SongClock;
import com.grahambartley.hardwired.registry.ModBlocks;
import com.grahambartley.shared.gametest.TestAdvancements;
import com.grahambartley.shared.gametest.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.AfterBatch;
import net.minecraft.test.BeforeBatch;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public class RadioGameTest implements FabricGameTest {

  private static final int STRONG_CELL = 64;

  @BeforeBatch(batchId = BATCH)
  public void lowerTheTowerRule(ServerWorld world) {
    TestSettings.use(world, RadioSettings.TOWER_MIN_MASTS, MASTS);
    TestSettings.use(world, PowerRatings.CELL_RATING, STRONG_CELL);
  }

  @AfterBatch(batchId = BATCH)
  public void restoreTheTowerRule(ServerWorld world) {
    TestSettings.restore();
  }

  @GameTest(templateName = BENCH, batchId = BATCH, tickLimit = 100)
  public void aSongOnTheAirReachesARadioAndItsSpeaker(TestContext context) {
    TestPower.keepFed(context);
    RedstoneCellBlockEntity cell = buildStation(context, 500);
    ServerPlayerEntity player = playerAt(context, 3);
    context.waitAndRun(
        SETTLE,
        () -> {
          goOnAirWithSong(context, player);
          context.expectBlockProperty(PANEL, BroadcastDeskBlock.ON_AIR, true);
          context.expectBlockProperty(DESK, BroadcastDeskBlock.DISC, true);
          context.assertTrue(desk(context).songPlaying(), "Play must start the song");
        });
    context.waitAndRun(
        SETTLE + 2L * BEAT,
        () -> {
          expectStatus(context, RADIO, DeviceStatus.RUNNING);
          context.expectBlockProperty(RADIO, RadioBlock.PLAYING, true);
          context.expectBlockProperty(SPEAKER, SpeakerBlock.PLAYING, true);
          Identifier song = Identifier.ofVanilla("13");
          context.assertTrue(song.equals(radio(context).song()), "the Radio plays the song");
          context.assertTrue(song.equals(speaker(context).song()), "the Speaker repeats it");
          long start = desk(context).songStart();
          context.assertTrue(radio(context).songStart() == start, "the Radio shares the moment");
          context.assertTrue(speaker(context).songStart() == start, "the Speaker shares it too");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(templateName = BENCH, batchId = BATCH, tickLimit = 140)
  public void stoppingAndGoingOffTheAirSilencesEverything(TestContext context) {
    TestPower.keepFed(context);
    buildStation(context, 500);
    ServerPlayerEntity player = playerAt(context, 3);
    context.waitAndRun(SETTLE, () -> goOnAirWithSong(context, player));
    context.waitAndRun(
        SETTLE + 2L * BEAT,
        () -> {
          act(context, player, PANEL, DeskAction.STOP);
          context.assertFalse(desk(context).songPlaying(), "Stop must stop the song");
        });
    context.waitAndRun(
        SETTLE + 3L * BEAT,
        () -> {
          context.assertTrue(radio(context).song() == null, "a stopped song leaves silence");
          expectStatus(context, RADIO, DeviceStatus.RUNNING);
          act(context, player, PANEL, DeskAction.TOGGLE_AIR);
          context.expectBlockProperty(PANEL, BroadcastDeskBlock.ON_AIR, false);
          context.assertFalse(onTheAir(context, PANEL), "off the air means no station");
        });
    context.waitAndRun(
        SETTLE + 4L * BEAT,
        () -> {
          expectStatus(context, RADIO, DeviceStatus.NO_STATION);
          expectStatus(context, SPEAKER, DeviceStatus.NO_RADIO);
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(templateName = BENCH, batchId = BATCH, tickLimit = 200)
  public void stopPausesPlayResumesAndRestartGoesToTheTop(TestContext context) {
    TestPower.keepFed(context);
    buildStation(context, 500);
    ServerPlayerEntity player = playerAt(context, 3);
    long[] place = new long[1];
    context.waitAndRun(SETTLE, () -> goOnAirWithSong(context, player));
    context.waitAndRun(
        SETTLE + BEAT,
        () -> {
          context.expectBlockProperty(PANEL, BroadcastDeskBlock.SPINNING, true);
          place[0] = SongClock.placeAt(context.getWorld().getTime(), desk(context).songStart());
          act(context, player, PANEL, DeskAction.STOP);
          context.expectBlockProperty(PANEL, BroadcastDeskBlock.SPINNING, false);
        });
    context.waitAndRun(
        SETTLE + 3L * BEAT,
        () -> {
          context.expectBlockProperty(PANEL, BroadcastDeskBlock.SPINNING, false);
          act(context, player, PANEL, DeskAction.PLAY);
          long resumedAt =
              SongClock.placeAt(context.getWorld().getTime(), desk(context).songStart());
          context.assertTrue(resumedAt == place[0], "Play carries on, at " + resumedAt);
          context.expectBlockProperty(PANEL, BroadcastDeskBlock.SPINNING, true);
        });
    context.waitAndRun(
        SETTLE + 4L * BEAT,
        () -> {
          act(context, player, PANEL, DeskAction.RESTART);
          context.assertTrue(
              desk(context).songStart() == context.getWorld().getTime(), "Restart goes to the top");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(templateName = BENCH, batchId = BATCH, tickLimit = 60)
  public void theLastOfABurstOfRadioSetsIsTheOneThatHolds(TestContext context) {
    buildStation(context, 500);
    ServerPlayerEntity player = playerAt(context, 3);
    context.waitAndRun(
        SETTLE,
        () -> {
          int frequency = radio(context).frequency();
          setRadio(context, player, false, frequency, ReceptionMix.MAX_VOLUME);
          expectStatus(context, RADIO, DeviceStatus.RADIO_OFF);
          setRadio(context, player, true, frequency, ReceptionMix.MAX_VOLUME);
          expectStatus(context, RADIO, DeviceStatus.RADIO_OFF);
          setRadio(context, player, false, frequency, ReceptionMix.MAX_VOLUME);
          setRadio(context, player, true, Frequency.MAX, 40);
        });
    context.waitAndRun(
        SETTLE + BEAT,
        () -> {
          expectStatus(context, RADIO, DeviceStatus.NO_STATION);
          context.assertTrue(radio(context).frequency() == Frequency.MAX, "the dial must land");
          context.assertTrue(radio(context).volume() == 40, "the volume must land");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(templateName = BENCH, batchId = BATCH, tickLimit = 100)
  public void aRadioWithNoChargeIsNotToldWhatItCouldHear(TestContext context) {
    TestPower.keepFed(context);
    buildStation(context, 500);
    ServerPlayerEntity player = playerAt(context, 3);
    BlockPos unwired = at(6, 3);
    context.setBlockState(unwired, ModBlocks.RADIO);
    RadioBlockEntity silent = context.getBlockEntity(unwired);
    silent.set(true, radio(context).frequency(), ReceptionMix.MAX_VOLUME);
    context.waitAndRun(SETTLE, () -> act(context, player, PANEL, DeskAction.TOGGLE_AIR));
    context.waitAndRun(
        SETTLE + 2L * BEAT,
        () -> {
          expectStatus(context, unwired, DeviceStatus.NO_SOURCE);
          DeviceStatus demand =
              ((RadioBlock) ModBlocks.RADIO)
                  .demand(context.getWorld(), silent.getPos(), context.getBlockState(unwired));
          context.assertTrue(demand == DeviceStatus.RUNNING, "the station must be in reach");
          context.assertTrue(silent.station() == null, "working out demand must not tune it");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(templateName = BENCH, batchId = BATCH, tickLimit = 100)
  public void aTowerCarriesOneStationAndTheNextDeskTakesOver(TestContext context) {
    TestPower.keepFed(context);
    wiredCell(context, 500);
    placeDesk(context, PANEL);
    placeDesk(context, SECOND_PANEL);
    raiseTower(context, MASTS, true);
    ServerPlayerEntity first = playerAt(context, 5);
    ServerPlayerEntity second = playerAt(context, 6);
    context.waitAndRun(
        SETTLE,
        () -> {
          act(context, first, PANEL, DeskAction.TOGGLE_AIR);
          act(context, second, SECOND_PANEL, DeskAction.TOGGLE_AIR);
          expectStatus(context, PANEL, DeviceStatus.RUNNING);
          expectStatus(context, SECOND_PANEL, DeviceStatus.TOWER_IN_USE);
          context.assertFalse(
              onTheAir(context, SECOND_PANEL), "two Desks on one tower give one station");
        });
    context.waitAndRun(SETTLE + 5L, () -> act(context, first, PANEL, DeskAction.TOGGLE_AIR));
    context.waitAndRun(
        SETTLE + BEAT,
        () -> {
          expectStatus(context, SECOND_PANEL, DeviceStatus.RUNNING);
          TestPlayers.finish(context, first, second);
        });
  }

  @GameTest(templateName = BENCH, batchId = BATCH, tickLimit = 200)
  public void aStationOutOfChargeComesBackWithTheSongFromTheTop(TestContext context) {
    RedstoneCellBlockEntity cell = buildStation(context, 500);
    ServerPlayerEntity player = playerAt(context, 3);
    long[] firstStart = new long[1];
    context.waitAndRun(
        SETTLE,
        () -> {
          goOnAirWithSong(context, player);
          firstStart[0] = desk(context).songStart();
          cell.setCharge(0);
        });
    context.waitAndRun(
        SETTLE + BEAT,
        () -> {
          expectStatus(context, PANEL, DeviceStatus.OUT_OF_FUEL);
          context.expectBlockProperty(PANEL, BroadcastDeskBlock.ON_AIR, false);
          context.assertFalse(onTheAir(context, PANEL), "out of charge means off the air");
          cell.fill(200);
        });
    context.waitAndRun(
        SETTLE + 3L * BEAT,
        () -> {
          expectStatus(context, PANEL, DeviceStatus.RUNNING);
          context.assertTrue(desk(context).songPlaying(), "the song must come back");
          context.assertTrue(
              desk(context).songStart() > firstStart[0], "the song must start from the top");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(templateName = BENCH, batchId = BATCH, tickLimit = 80)
  public void aSongEndingLeavesTheStationOnTheAirInSilence(TestContext context) {
    TestPower.keepFed(context);
    buildStation(context, 500);
    ServerPlayerEntity player = playerAt(context, 3);
    context.waitAndRun(
        SETTLE,
        () -> {
          goOnAirWithSong(context, player);
          long length = desk(context).song().orElseThrow().value().getLengthInTicks();
          NbtCompound nbt = desk(context).createNbt(context.getWorld().getRegistryManager());
          nbt.putLong("song_start", context.getWorld().getTime() - length);
          desk(context).read(nbt, context.getWorld().getRegistryManager());
        });
    context.waitAndRun(
        SETTLE + BEAT,
        () -> {
          expectStatus(context, PANEL, DeviceStatus.RUNNING);
          context.assertFalse(desk(context).songPlaying(), "the song must be over");
          context.assertTrue(
              desk(context).songStart() == SongClock.STOPPED, "nothing is left playing");
          context.assertTrue(desk(context).hasDisc(), "the disc stays on the turntable");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(templateName = BENCH, batchId = BATCH, tickLimit = 140)
  public void aRadioThatIsOffUsesNoCharge(TestContext context) {
    RedstoneCellBlockEntity cell = wiredCell(context, 50);
    context.setBlockState(RADIO, ModBlocks.RADIO);
    radio(context).set(true, Frequency.MAX, ReceptionMix.MAX_VOLUME);
    context.waitAndRun(
        SETTLE + 2L * BEAT,
        () -> {
          expectStatus(context, RADIO, DeviceStatus.NO_STATION);
          ServerPlayerEntity player = playerAt(context, 3);
          setRadio(context, player, false, Frequency.DEFAULT, 100);
          expectStatus(context, RADIO, DeviceStatus.RADIO_OFF);
          int charge = cell.charge();
          context.waitAndRun(
              2L * BEAT,
              () -> {
                context.assertTrue(cell.charge() == charge, "off must cost nothing");
                TestPlayers.finish(context, player);
              });
        });
  }

  @GameTest(templateName = BENCH, batchId = BATCH, tickLimit = 80)
  public void tuningInAndBroadcastingEarnTheirAdvancements(TestContext context) {
    buildStation(context, 500);
    ServerPlayerEntity player = playerAt(context, 3);
    context.waitAndRun(
        SETTLE,
        () -> {
          context.assertFalse(TestAdvancements.hasEarned(player, ON_THE_AIR), "nothing earned yet");
          goOnAirWithSong(context, player);
          context.assertTrue(
              TestAdvancements.hasEarned(player, ON_THE_AIR), "playing a disc earns On The Air");
          setRadio(context, player, true, radio(context).frequency(), 100);
          context.assertTrue(
              TestAdvancements.hasEarned(player, TUNED_IN), "tuning to a station earns Tuned In");
          TestPlayers.finish(context, player);
        });
  }
}
