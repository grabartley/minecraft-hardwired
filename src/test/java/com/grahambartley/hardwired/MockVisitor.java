package com.grahambartley.hardwired;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.grahambartley.hardwired.advancement.DeviceCriterion;
import com.grahambartley.hardwired.advancement.ModCriteria;
import com.grahambartley.hardwired.power.PowerGrids;
import com.grahambartley.hardwired.wire.WireEngine;
import com.grahambartley.hardwired.wire.WireGrid;
import com.grahambartley.hardwired.wire.WiredWorld;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.advancement.PlayerAdvancementTracker;
import net.minecraft.advancement.criterion.Criterion;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.common.CustomPayloadS2CPacket;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.ReloadableRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.mockito.ArgumentCaptor;

public final class MockVisitor {

  public enum Bar {
    OUT_OF_REACH,
    SPECTATOR,
    PROTECTED_GROUND,
    CANNOT_BUILD
  }

  private static long nextId = 1;

  public final ServerPlayerEntity player = mock(ServerPlayerEntity.class);
  public final ServerWorld world = mock(ServerWorld.class);
  public final WireEngine engine = mock(WireEngine.class);
  public final PowerGrids power = mock(PowerGrids.class);
  public final WireGrid grid = new WireGrid();
  private final MinecraftServer server = mock(MinecraftServer.class);
  private final PlayerAdvancementTracker advancements = mock(PlayerAdvancementTracker.class);

  public MockVisitor() {
    player.networkHandler = mock(ServerPlayNetworkHandler.class);
    when(player.getUuid()).thenReturn(new UUID(0, nextId++));
    when(player.getServerWorld()).thenReturn(world);
    when(player.getServer()).thenReturn(server);
    when(player.canModifyBlocks()).thenReturn(true);
    when(player.canInteractWithBlockAt(any(), anyDouble())).thenReturn(true);
    when(player.getAdvancementTracker()).thenReturn(advancements);
    when(player.getPos()).thenReturn(Vec3d.ZERO);
    when(world.getServer()).thenReturn(server);
    when(world.getRandom()).thenReturn(Random.create(0));
    when(server.getReloadableRegistries())
        .thenReturn(new ReloadableRegistries.Lookup(DynamicRegistryManager.EMPTY));
    when(world.canPlayerModifyAt(any(), any())).thenReturn(true);
    when(world.getBlockState(any())).thenReturn(Blocks.AIR.getDefaultState());
    when(((WiredWorld) world).hardwired$wires()).thenReturn(engine);
    when(engine.grid()).thenReturn(grid);
    when(engine.power()).thenReturn(power);
    when(engine.isLoaded(any())).thenReturn(true);
    when(power.hasPower(any())).thenReturn(true);
  }

  public MockVisitor barred(Bar bar) {
    switch (bar) {
      case OUT_OF_REACH ->
          when(player.canInteractWithBlockAt(any(), anyDouble())).thenReturn(false);
      case SPECTATOR -> when(player.isSpectator()).thenReturn(true);
      case PROTECTED_GROUND -> when(world.canPlayerModifyAt(any(), any())).thenReturn(false);
      case CANNOT_BUILD -> when(player.canModifyBlocks()).thenReturn(false);
    }
    return this;
  }

  public MockVisitor atTick(int tick) {
    when(server.getTicks()).thenReturn(tick);
    when(world.getTime()).thenReturn((long) tick);
    return this;
  }

  public void place(BlockPos pos, BlockState state, BlockEntity entity) {
    when(world.getBlockState(pos)).thenReturn(state);
    when(world.getBlockEntity(pos)).thenReturn(entity);
  }

  public MockVisitor watchFor(String event) {
    ModCriteria.DEVICE.beginTrackingCondition(
        advancements,
        new Criterion.ConditionsContainer<>(
            new DeviceCriterion.Conditions(Optional.empty(), event),
            mock(AdvancementEntry.class),
            event));
    return this;
  }

  public boolean earned(String event) {
    ArgumentCaptor<String> events = ArgumentCaptor.captor();
    verify(advancements, atLeast(0)).grantCriterion(any(), events.capture());
    return events.getAllValues().contains(event);
  }

  public <T extends CustomPayload> List<T> received(Class<T> type) {
    ArgumentCaptor<Packet<?>> packets = ArgumentCaptor.captor();
    verify(player.networkHandler, atLeast(0)).sendPacket(packets.capture());
    return packets.getAllValues().stream()
        .filter(CustomPayloadS2CPacket.class::isInstance)
        .map(packet -> ((CustomPayloadS2CPacket) packet).payload())
        .filter(type::isInstance)
        .map(type::cast)
        .toList();
  }
}
