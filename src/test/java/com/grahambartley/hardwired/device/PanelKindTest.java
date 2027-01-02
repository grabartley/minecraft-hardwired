package com.grahambartley.hardwired.device;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class PanelKindTest {

  @ParameterizedTest
  @EnumSource(PanelKind.class)
  void indexesRoundTrip(PanelKind kind) {
    assertEquals(kind, PanelKind.byIndex(kind.ordinal()));
  }
}
