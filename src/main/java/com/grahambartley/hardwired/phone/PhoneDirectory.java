package com.grahambartley.hardwired.phone;

import com.grahambartley.hardwired.device.DeviceStatus;
import com.grahambartley.hardwired.power.PowerGrids;
import com.grahambartley.hardwired.wire.Hue;
import com.grahambartley.hardwired.wire.WireEngine;
import com.grahambartley.hardwired.wire.WireGrid;
import com.grahambartley.hardwired.wire.WireNetwork;
import com.grahambartley.hardwired.wire.WireOverrides;
import com.grahambartley.hardwired.wire.WireViewer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class PhoneDirectory {

  private static final int REFRESH_TICKS = 20;

  public record Listing(int number, String name) {}

  private final ServerWorld world;
  private final PhoneBook book;
  private final WireGrid grid;

  private PhoneDirectory(ServerWorld world) {
    this.world = world;
    this.book = PhoneBook.of(world);
    this.grid = WireEngine.of(world).grid();
  }

  public static PhoneDirectory of(ServerWorld world) {
    return new PhoneDirectory(world);
  }

  public static DeviceStatus readiness(ServerWorld world, BlockPos pos) {
    PowerGrids power = WireEngine.of(world).power();
    if (!power.hasPower(pos)) {
      return power.stopReason(pos);
    }
    return of(world).status(pos.asLong());
  }

  public void markStale() {
    book.markStale();
  }

  void tick() {
    if (world.getTime() % REFRESH_TICKS == 0 || book.takeStale()) {
      refresh();
    }
  }

  public void refresh() {
    Map<Long, Long> anchors = anchorsByCell();
    Map<WireNetwork, List<Long>> systems = new IdentityHashMap<>();
    for (Map.Entry<Long, PhoneEntry> device : List.copyOf(book.entries().entrySet())) {
      long pos = device.getKey();
      PhoneEntry entry = device.getValue();
      Map<Hue, WireNetwork> touching = touching(entry);
      Set<Hue> withPartner =
          touching.entrySet().stream()
              .filter(network -> holdsPartner(network.getValue(), pos, entry, anchors))
              .map(Map.Entry::getKey)
              .collect(Collectors.toSet());
      Optional<Hue> home = chooseHome(entry.home(), withPartner);
      book.put(pos, entry.homedOn(home));
      home.ifPresent(
          hue -> systems.computeIfAbsent(touching.get(hue), key -> new ArrayList<>()).add(pos));
    }
    Map<Long, PhoneNumbering.Assignment> assigned = new HashMap<>();
    Map<Long, Integer> digits = new HashMap<>();
    systems.forEach(
        (network, members) -> {
          PhoneNumbering.Result result = numberSystem(network, members);
          assigned.putAll(result.phones());
          digits.putAll(result.digits());
        });
    for (Map.Entry<Long, PhoneEntry> device : List.copyOf(book.entries().entrySet())) {
      long pos = device.getKey();
      PhoneEntry entry = device.getValue();
      if (entry.exchange()) {
        book.put(pos, entry.numbered(digits.getOrDefault(pos, PhoneNumbering.NONE), pos));
      } else {
        PhoneNumbering.Assignment assignment =
            assigned.getOrDefault(pos, PhoneNumbering.Assignment.UNNUMBERED);
        book.put(pos, entry.numbered(assignment.number(), assignment.exchange()));
      }
    }
  }

  public void add(long pos, List<Long> cells, boolean exchange) {
    if (book.at(pos).isEmpty()) {
      book.put(pos, PhoneEntry.added(exchange, cells, book.nextOrder()));
      markStale();
    }
  }

  public void placedBy(long pos, String name, UUID placer) {
    book.at(pos).ifPresent(entry -> book.put(pos, entry.placedBy(name, placer)));
    markStale();
  }

  public void remove(long pos) {
    book.remove(pos);
    markStale();
  }

  public void renumber(long phone, int number, long exchange) {
    book.at(phone).ifPresent(entry -> book.put(phone, entry.numbered(number, exchange)));
  }

  public Optional<PhoneEntry> entry(long pos) {
    return book.at(pos);
  }

  public Optional<WireNetwork> systemOf(long pos) {
    return book.at(pos).flatMap(entry -> entry.home().map(hue -> touching(entry).get(hue)));
  }

  public List<Long> phonesNumbered(long caller, int number) {
    return membersOf(caller).stream()
        .filter(pos -> book.at(pos).filter(e -> !e.exchange() && e.number() == number).isPresent())
        .toList();
  }

  public List<Listing> listings(long caller) {
    return membersOf(caller).stream()
        .map(pos -> book.at(pos).orElseThrow())
        .filter(entry -> !entry.exchange() && entry.hasNumber())
        .map(entry -> new Listing(entry.number(), entry.name()))
        .distinct()
        .sorted(Comparator.comparingInt(Listing::number).thenComparing(Listing::name))
        .toList();
  }

  public List<Long> membersOf(long pos) {
    Optional<WireNetwork> system = systemOf(pos);
    if (system.isEmpty()) {
      return List.of();
    }
    return book.entries().keySet().stream()
        .filter(other -> systemOf(other).filter(found -> found == system.get()).isPresent())
        .toList();
  }

  public Map<Long, Integer> linesOf(long exchange) {
    Map<Long, Integer> lines = new HashMap<>();
    for (long phone : membersOf(exchange)) {
      book.at(phone)
          .filter(entry -> !entry.exchange() && entry.hasNumber() && entry.numberedBy() == exchange)
          .ifPresent(entry -> lines.put(phone, entry.number()));
    }
    return lines;
  }

  public DeviceStatus status(long pos) {
    Optional<PhoneEntry> entry = book.at(pos);
    Optional<WireNetwork> system = entry.flatMap(found -> systemOf(pos));
    return statusFor(
        entry.isPresent(),
        entry.map(PhoneEntry::exchange).orElse(false),
        system.isPresent(),
        entry.map(PhoneEntry::hasNumber).orElse(false),
        entry.isPresent() && system.isPresent() && mayNumber(entry.get(), system.get()));
  }

  private boolean mayNumber(PhoneEntry entry, WireNetwork network) {
    return entry.trusted() || allowed(entry, network);
  }

  private boolean allowed(PhoneEntry entry, WireNetwork network) {
    ServerPlayerEntity placer = world.getServer().getPlayerManager().getPlayer(entry.placer());
    boolean override = placer != null && WireOverrides.isActive(placer);
    return new WireViewer(entry.placer(), override).canSee(network);
  }

  private PhoneNumbering.Result numberSystem(WireNetwork network, List<Long> members) {
    List<PhoneNumbering.Exchange> exchanges = new ArrayList<>();
    List<PhoneNumbering.Phone> phones = new ArrayList<>();
    for (long pos : members) {
      PhoneEntry entry = book.at(pos).orElseThrow();
      boolean allowed = mayNumber(entry, network);
      if (entry.exchange()) {
        exchanges.add(new PhoneNumbering.Exchange(pos, entry.order(), entry.number(), allowed));
      } else {
        phones.add(
            new PhoneNumbering.Phone(
                pos, entry.order(), entry.number(), entry.numberedBy(), allowed));
      }
    }
    return PhoneNumbering.assign(exchanges, phones);
  }

  private Map<Hue, WireNetwork> touching(PhoneEntry entry) {
    Map<Hue, WireNetwork> touching = new EnumMap<>(Hue.class);
    for (long cell : entry.cells()) {
      for (WireNetwork network : grid.networksTouching(cell)) {
        touching.putIfAbsent(network.color(), network);
      }
    }
    return touching;
  }

  private boolean holdsPartner(
      WireNetwork network, long self, PhoneEntry entry, Map<Long, Long> anchors) {
    return network
        .touchedPositions()
        .longStream()
        .mapToObj(anchors::get)
        .filter(anchor -> anchor != null && anchor.longValue() != self)
        .anyMatch(anchor -> entry.exchange() || book.at(anchor).orElseThrow().exchange());
  }

  private Map<Long, Long> anchorsByCell() {
    Map<Long, Long> anchors = new HashMap<>();
    book.entries().forEach((pos, entry) -> entry.cells().forEach(cell -> anchors.put(cell, pos)));
    return anchors;
  }

  static Optional<Hue> chooseHome(Optional<Hue> current, Set<Hue> withPartner) {
    if (current.isPresent() && withPartner.contains(current.get())) {
      return current;
    }
    return withPartner.stream().min(Enum::compareTo);
  }

  static DeviceStatus statusFor(
      boolean listed, boolean exchange, boolean onSystem, boolean numbered, boolean allowed) {
    if (!listed) {
      return DeviceStatus.NO_EXCHANGE;
    }
    if (!onSystem) {
      return exchange ? DeviceStatus.NO_TELEPHONE : DeviceStatus.NO_EXCHANGE;
    }
    if (numbered) {
      return DeviceStatus.READY;
    }
    return allowed ? DeviceStatus.NETWORK_FULL : DeviceStatus.SEALED_OUT;
  }
}
