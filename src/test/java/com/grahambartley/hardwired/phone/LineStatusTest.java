package com.grahambartley.hardwired.phone;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class LineStatusTest {

  @ParameterizedTest(name = "{0} on a call: {1}")
  @CsvSource({
    "DIAL_TONE,false",
    "RINGING_OUT,true",
    "CONNECTED,true",
    "BUSY,false",
    "HUNG_UP,false",
    "TOO_FAST,false"
  })
  void aCallIsUpOnlyWhileItRingsOrConnects(LineStatus status, boolean onCall) {
    assertEquals(onCall, status.isOnCall());
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(LineStatus.class)
  void everyStatusSurvivesItsIndex(LineStatus status) {
    assertEquals(status, LineStatus.byIndex(status.ordinal()));
  }
}
