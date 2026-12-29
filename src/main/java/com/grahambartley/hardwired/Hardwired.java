package com.grahambartley.hardwired;

import com.grahambartley.hardwired.advancement.ModCriteria;
import com.grahambartley.hardwired.command.HardwiredCommand;
import com.grahambartley.hardwired.config.HardwiredConfig;
import com.grahambartley.hardwired.device.CircuitActions;
import com.grahambartley.hardwired.device.ControllerActions;
import com.grahambartley.hardwired.device.IntercomActions;
import com.grahambartley.hardwired.device.MainPanelActions;
import com.grahambartley.hardwired.lift.LiftActions;
import com.grahambartley.hardwired.line.PoleActions;
import com.grahambartley.hardwired.line.SpanCare;
import com.grahambartley.hardwired.line.SpanSync;
import com.grahambartley.hardwired.network.ModNetworking;
import com.grahambartley.hardwired.phone.CallVoice;
import com.grahambartley.hardwired.phone.PhoneActions;
import com.grahambartley.hardwired.phone.Switchboard;
import com.grahambartley.hardwired.power.HumView;
import com.grahambartley.hardwired.radio.DeskActions;
import com.grahambartley.hardwired.radio.RadioActions;
import com.grahambartley.hardwired.registry.ModBlockEntities;
import com.grahambartley.hardwired.registry.ModBlocks;
import com.grahambartley.hardwired.registry.ModComponents;
import com.grahambartley.hardwired.registry.ModEntities;
import com.grahambartley.hardwired.registry.ModItems;
import com.grahambartley.hardwired.registry.ModSounds;
import com.grahambartley.hardwired.wire.WireEngine;
import com.grahambartley.hardwired.wire.WireSealing;
import com.grahambartley.hardwired.wire.WireView;
import com.grahambartley.shared.config.api.WorldSettings;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Hardwired implements ModInitializer {

  public static final String MOD_ID = "hardwired";
  public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

  @Override
  public void onInitialize() {
    ModComponents.register();
    ModBlocks.register();
    ModBlockEntities.register();
    ModEntities.register();
    ModItems.register();
    ModSounds.register();
    ModNetworking.register();
    ModCriteria.register();
    HardwiredConfig.SPEC.register();
    recountPowerOnEverySettingChange();
    CommandRegistrationCallback.EVENT.register(
        (dispatcher, registries, environment) -> HardwiredCommand.register(dispatcher));
    UseBlockCallback.EVENT.register(WireSealing::use);
    UseBlockCallback.EVENT.register(PoleActions::onUseBlock);
    ServerTickEvents.END_WORLD_TICK.register(world -> WireEngine.of(world).tick());
    ServerTickEvents.END_WORLD_TICK.register(SpanCare::tick);
    ServerTickEvents.END_WORLD_TICK.register(Switchboard::tickWorld);
    ServerTickEvents.END_SERVER_TICK.register(WireView::tick);
    ServerTickEvents.END_SERVER_TICK.register(SpanSync::tick);
    ServerTickEvents.END_SERVER_TICK.register(PoleActions::tick);
    ServerTickEvents.END_SERVER_TICK.register(HumView::tick);
    ServerChunkEvents.CHUNK_LOAD.register(
        (world, chunk) -> WireEngine.of(world).onChunkLoaded(chunk.getPos()));
    ServerChunkEvents.CHUNK_LOAD.register(
        (world, chunk) -> Switchboard.of(world).chunkLoaded(chunk.getPos()));
    ServerLifecycleEvents.SERVER_STOPPED.register(
        server -> {
          CallVoice.clear();
          SpanSync.clear();
          PoleActions.clear();
        });
    ServerPlayConnectionEvents.DISCONNECT.register(
        (handler, server) -> {
          WireView.forget(handler.getPlayer());
          SpanSync.forget(handler.getPlayer());
          PoleActions.forget(handler.getPlayer());
          HumView.forget(handler.getPlayer());
          CircuitActions.forget(handler.getPlayer());
          MainPanelActions.forget(handler.getPlayer());
          ControllerActions.forget(handler.getPlayer());
          IntercomActions.forget(handler.getPlayer());
          PhoneActions.forget(handler.getPlayer());
          LiftActions.forget(handler.getPlayer());
          DeskActions.forget(handler.getPlayer());
          RadioActions.forget(handler.getPlayer());
        });
    LOGGER.info("Hardwired initialised");
  }

  private static void recountPowerOnEverySettingChange() {
    HardwiredConfig.SPEC
        .worldSettings()
        .forEach(
            setting ->
                WorldSettings.onChange(
                    setting,
                    (server, value) ->
                        server
                            .getWorlds()
                            .forEach(world -> WireEngine.of(world).power().recountAll())));
  }
}
