package com.grahambartley.hardwired.block;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.hardwired.circuit.PortMode;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CircuitPortTest {

  @ParameterizedTest(name = "a side set to {0} shows {1}")
  @CsvSource({"UNUSED,UNUSED", "INPUT,INPUT", "OUTPUT,OUTPUT"})
  void aPortShowsTheModeOfItsSide(PortMode mode, CircuitPort port) {
    assertEquals(port, CircuitPort.of(mode));
  }
}
