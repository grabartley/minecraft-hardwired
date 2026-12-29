package com.grahambartley.hardwired.block;

import com.grahambartley.hardwired.advancement.DeviceCriterion;
import com.grahambartley.hardwired.advancement.ModCriteria;
import com.grahambartley.hardwired.config.HardwiredConfig;
import com.grahambartley.hardwired.config.PowerSettings;
import com.grahambartley.hardwired.device.DeviceStops;
import com.grahambartley.hardwired.device.PanelAction;
import com.grahambartley.hardwired.device.PanelDevice;
import com.grahambartley.hardwired.device.PanelKind;
import com.grahambartley.hardwired.device.PanelRow;
import com.grahambartley.hardwired.device.WireDevice;
import com.grahambartley.hardwired.wire.Hue;
import com.grahambartley.hardwired.wire.LampLook;
import com.grahambartley.hardwired.wire.WireEngine;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.DyeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public abstract class AbstractLampBlock extends Block
    implements BlockEntityProvider, WireDevice, PanelDevice {

  public static final IntProperty LEVEL = IntProperty.of("level", 0, LampLook.MAX_BRIGHTNESS);
  public static final BooleanProperty LIT = Properties.LIT;
  public static final IntProperty AGE = CopperCare.AGE;
  public static final BooleanProperty WAXED = CopperCare.WAXED;
  public static final int MAX_AGE = CopperCare.MAX_AGE;
  private static final int DIM_DIVISOR = 4;
  private static final int MIN_TICKS_BETWEEN_CHANGES = 7;

  protected AbstractLampBlock(Settings settings) {
    super(settings);
    setDefaultState(
        getStateManager()
            .getDefaultState()
            .with(LEVEL, 0)
            .with(LIT, false)
            .with(AGE, 0)
            .with(WAXED, false));
  }

  @Override
  protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
    builder.add(LEVEL, LIT, AGE, WAXED);
  }

  @Override
  public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
    return new LampBlockEntity(pos, state);
  }

  public static boolean isGlowing(BlockState state, BlockView world, BlockPos pos) {
    return state.get(LIT);
  }

  public static int lightLevel(BlockState state) {
    return state.get(LEVEL);
  }

  public int load(ServerWorld world, BlockPos pos, BlockState state) {
    WireEngine engine = WireEngine.of(world);
    return cells(pos, state).stream().anyMatch(engine::isOn)
        ? ratedLoad(HardwiredConfig.current().power())
        : 0;
  }

  @Override
  public int ratedLoad(PowerSettings settings) {
    return settings.loads().lampLoad();
  }

  @Override
  public boolean needsWireOn() {
    return true;
  }

  public BlockPos lampPos(BlockPos pos, BlockState state) {
    return pos;
  }

  public BlockPos lightPos(BlockPos lampPos) {
    return lampPos;
  }

  protected void update(World world, BlockPos pos, BlockState state) {
    world.setBlockState(pos, state, NOTIFY_ALL);
  }

  @Override
  public void onWireChange(ServerWorld world, BlockPos pos, BlockState state) {
    BlockPos lampPos = lampPos(pos, state);
    if (!(world.getBlockEntity(lampPos) instanceof LampBlockEntity lamp)) {
      return;
    }
    long wait = ticksUntilAllowed(lamp.lastChangeTick(), world.getTime());
    if (wait > 0) {
      world.scheduleBlockTick(pos, this, (int) wait);
      return;
    }
    WireEngine engine = WireEngine.of(world);
    List<BlockPos> parts = cells(pos, state);
    BlockPos lookPart =
        parts.stream().filter(part -> engine.lookAt(part) != null).findFirst().orElse(pos);
    LampLook look = lamp.lookOver(engine.lookAt(lookPart), engine.lookStampAt(lookPart));
    Hue color = look == null ? lamp.color() : look.color();
    int brightness = look == null ? LampLook.MAX_BRIGHTNESS : look.brightness();
    boolean changed = lamp.setLook(color, brightness);
    int wanted = parts.stream().anyMatch(engine::isLive) ? brightness : 0;
    boolean darkened = wanted == 0 && parts.stream().anyMatch(engine::isOn);
    int level = nextLevel(state.get(LEVEL), wanted, darkened);
    if (state.get(LEVEL) != level) {
      update(world, pos, state.with(LEVEL, level).with(LIT, level > 0));
      changed = true;
      String event = litEvent(world);
      if (state.get(LEVEL) == 0
          && (!event.equals(ModCriteria.LAMP_LIT) || hasSwitch(world, engine, parts))) {
        ModCriteria.DEVICE.triggerNear(world, pos, event);
      }
    }
    if (level != wanted) {
      world.scheduleBlockTick(pos, this, MIN_TICKS_BETWEEN_CHANGES);
    }
    if (changed) {
      lamp.markChanged(world.getTime());
    }
  }

  private static boolean hasSwitch(ServerWorld world, WireEngine engine, List<BlockPos> parts) {
    return parts.stream()
        .flatMap(part -> engine.loadedOnNetwork(part).stream())
        .anyMatch(
            touched ->
                world.getBlockState(touched).getBlock() instanceof WireDevice device
                    && device.isSwitch());
  }

  @Override
  public BlockPos anchor(BlockPos pos, BlockState state) {
    return lampPos(pos, state);
  }

  @Override
  public PanelRow read(ServerWorld world, BlockPos pos, BlockState state) {
    LampLook look =
        world.getBlockEntity(lampPos(pos, state)) instanceof LampBlockEntity lamp
            ? new LampLook(lamp.color(), lamp.brightness())
            : LampLook.DEFAULT;
    return new PanelRow(
        pos,
        PanelKind.LAMP,
        state.get(LIT),
        look.color(),
        look.brightness(),
        LampLook.MAX_BRIGHTNESS,
        false);
  }

  @Override
  public boolean work(
      ServerWorld world, BlockPos pos, BlockState state, PanelAction action, LampLook look) {
    if (action != PanelAction.SET_LOOK
        || !(world.getBlockEntity(lampPos(pos, state)) instanceof LampBlockEntity lamp)) {
      return false;
    }
    lamp.setOwnLook(look, WireEngine.of(world).nextLookStamp());
    onWireChange(world, pos, state);
    return true;
  }

  protected String litEvent(World world) {
    return ModCriteria.LAMP_LIT;
  }

  @Override
  protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
    onWireChange(world, pos, state);
  }

  @Override
  protected boolean hasRandomTicks(BlockState state) {
    return CopperCare.canAge(state);
  }

  @Override
  protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
    if (random.nextFloat()
        < CopperCare.ageChance(HardwiredConfig.current().lamp().ageRateMultiplierPercent())) {
      int age = state.get(AGE) + 1;
      update(world, pos, state.with(AGE, age));
      if (age == MAX_AGE) {
        ModCriteria.DEVICE.triggerNear(world, pos, ModCriteria.LAMP_AGED);
      }
    }
  }

  @Override
  protected ItemActionResult onUseWithItem(
      ItemStack stack,
      BlockState state,
      World world,
      BlockPos pos,
      PlayerEntity player,
      Hand hand,
      BlockHitResult hit) {
    if (stack.getItem() instanceof DyeItem dye) {
      return applyDye(stack, dye, world, lampPos(pos, state), player);
    }
    return CopperCare.use(stack, state, world, pos, player, hand, next -> update(world, pos, next));
  }

  @Override
  protected ActionResult onUse(
      BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
    if (world instanceof ServerWorld server) {
      DeviceStops.tell(server, pos, player);
    }
    return ActionResult.PASS;
  }

  private ItemActionResult applyDye(
      ItemStack stack, DyeItem dye, World world, BlockPos pos, PlayerEntity player) {
    if (world.isClient) {
      return ItemActionResult.SUCCESS;
    }
    Hue hue = Hue.ofDye(dye.getColor());
    if (world.getBlockEntity(pos) instanceof LampBlockEntity lamp
        && lamp.setLook(hue, lamp.brightness())) {
      lamp.setOwnLook(
          new LampLook(hue, lamp.brightness()), WireEngine.of((ServerWorld) world).nextLookStamp());
      stack.decrementUnlessCreative(1, player);
      ModCriteria.DEVICE.trigger((ServerPlayerEntity) player, DeviceCriterion.colorEvent(hue));
      world.playSound(null, pos, SoundEvents.ITEM_DYE_USE, SoundCategory.BLOCKS, 1F, 1F);
    }
    return ItemActionResult.SUCCESS;
  }

  static int nextLevel(int current, int wanted, boolean darkened) {
    int dimmed = wanted + (current - wanted) / DIM_DIVISOR;
    return darkened && wanted == 0 && dimmed > 0 && current > DIM_DIVISOR ? dimmed : wanted;
  }

  static long ticksUntilAllowed(long lastChangeTick, long now) {
    return Math.max(0, lastChangeTick + MIN_TICKS_BETWEEN_CHANGES - now);
  }
}
