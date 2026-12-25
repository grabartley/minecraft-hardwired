package com.grahambartley.hardwired.phone;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.hardwired.device.DeviceStatus;
import com.grahambartley.hardwired.wire.Hue;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PhoneDirectoryTest {

  private static Set<Hue> hues(String list) {
    return list.isEmpty()
        ? Set.of()
        : Arrays.stream(list.split(" ")).map(Hue::valueOf).collect(Collectors.toSet());
  }

  private static Optional<Hue> hue(String name) {
    return name.isEmpty() ? Optional.empty() : Optional.of(Hue.valueOf(name));
  }

  @ParameterizedTest(name = "home {0} partners [{1}] gives {2}")
  @CsvSource({
    "'','',''",
    "'','RED',RED",
    "'','RED WHITE',WHITE",
    "RED,'RED WHITE',RED",
    "RED,'WHITE BLUE',WHITE",
    "RED,'',''",
    "BLUE,'PLAIN BLUE',BLUE"
  })
  void aDeviceStaysOnItsFirstNetworkWhileThatStillHoldsAPartner(
      String current, String partners, String expected) {
    assertEquals(hue(expected), PhoneDirectory.chooseHome(hue(current), hues(partners)));
  }

  @ParameterizedTest(name = "listed {0} exchange {1} system {2} numbered {3} allowed {4}")
  @CsvSource({
    "false,false,false,false,false,NO_EXCHANGE",
    "false,true,true,true,true,NO_EXCHANGE",
    "true,false,false,false,true,NO_EXCHANGE",
    "true,true,false,false,true,NO_TELEPHONE",
    "true,false,true,true,false,READY",
    "true,true,true,true,true,READY",
    "true,false,true,false,true,NETWORK_FULL",
    "true,true,true,false,true,NETWORK_FULL",
    "true,false,true,false,false,SEALED_OUT"
  })
  void aDeviceSaysWhyItHasNoLine(
      boolean listed,
      boolean exchange,
      boolean onSystem,
      boolean numbered,
      boolean allowed,
      DeviceStatus expected) {
    assertEquals(expected, PhoneDirectory.statusFor(listed, exchange, onSystem, numbered, allowed));
  }
}
