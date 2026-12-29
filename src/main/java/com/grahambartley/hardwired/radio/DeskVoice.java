package com.grahambartley.hardwired.radio;

import com.grahambartley.hardwired.advancement.ModCriteria;
import com.grahambartley.hardwired.block.BroadcastDeskBlockEntity;
import com.grahambartley.hardwired.block.SoundingBlockEntity;
import com.grahambartley.hardwired.config.HardwiredConfig;
import com.grahambartley.hardwired.config.RadioSettings;
import com.grahambartley.hardwired.device.DeviceActions;
import com.grahambartley.hardwired.network.VoiceFramePayload;
import com.grahambartley.hardwired.radio.StreamPicker.Candidate;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class DeskVoice {

  private DeskVoice() {}

  public static void take(ServerPlayerEntity player, BroadcastDeskBlockEntity desk) {
    if (DeskMic.mayBeLive(desk.status(), voiceBroadcasts())) {
      desk.takeMic(player.getUuid(), Util.getMeasuringTimeMs());
    }
  }

  public static void release(ServerPlayerEntity player, BroadcastDeskBlockEntity desk) {
    desk.releaseMic(player.getUuid());
  }

  public static void frame(ServerPlayerEntity player, VoiceFramePayload frame) {
    BlockPos panel = frame.desk();
    ServerWorld world = player.getServerWorld();
    if (!DeviceActions.canUse(player, panel)
        || !(world.getBlockEntity(panel) instanceof BroadcastDeskBlockEntity desk)
        || !DeskMic.mayBeLive(desk.status(), voiceBroadcasts())
        || !desk.mic().accepts(player.getUuid(), frame.adpcm().length, Util.getMeasuringTimeMs())) {
      return;
    }
    if (!StationRegistry.of(world).tunedTo(panel).isEmpty()) {
      ModCriteria.DEVICE.trigger(player, ModCriteria.LIVE_MIC);
    }
    for (ServerPlayerEntity listener : listeners(world, panel, player)) {
      if (ServerPlayNetworking.canSend(listener, VoiceFramePayload.ID)) {
        ServerPlayNetworking.send(listener, frame);
      }
    }
  }

  public static List<ServerPlayerEntity> listeners(
      ServerWorld world, BlockPos panel, ServerPlayerEntity speaker) {
    RadioSettings settings = HardwiredConfig.current().radio();
    Set<SoundingBlockEntity> tuned = StationRegistry.of(world).tunedTo(panel);
    if (tuned.isEmpty()) {
      return List.of();
    }
    return world.getPlayers(
        listener -> listener != speaker && hearsAny(tuned, listener.getPos(), settings));
  }

  static boolean hearsAny(
      Collection<SoundingBlockEntity> devices, Vec3d listener, RadioSettings settings) {
    return devices.stream()
        .map(device -> Candidate.of(device, listener, settings))
        .anyMatch(Candidate::isHeard);
  }

  public static void beat(ServerWorld world, BroadcastDeskBlockEntity desk) {
    UUID speaker = desk.mic().speaker();
    if (speaker == null) {
      return;
    }
    ServerPlayerEntity player = world.getServer().getPlayerManager().getPlayer(speaker);
    if (player == null
        || player.getServerWorld() != world
        || !DeskMic.mayBeLive(desk.status(), voiceBroadcasts())
        || desk.mic().gaveUp(Util.getMeasuringTimeMs())
        || !DeskActions.mayWork(player, desk.getPos())) {
      desk.clearMic();
    }
  }

  private static boolean voiceBroadcasts() {
    return HardwiredConfig.current().radio().voiceBroadcasts();
  }
}
