package com.grahambartley.hardwired.power;

final class FakeChargeStore implements ChargeStore {

  private final int capacity;
  private int charge;

  FakeChargeStore(int charge, int capacity) {
    this.charge = charge;
    this.capacity = capacity;
  }

  @Override
  public int charge() {
    return charge;
  }

  @Override
  public int capacity() {
    return capacity;
  }

  @Override
  public void setCharge(int charge) {
    this.charge = charge;
  }
}
