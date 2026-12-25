package com.grahambartley.hardwired.screen;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.gui.DrawContext;

public final class BrassDial {

  private static final int FACE_COLOR = 0xFF1C1A22;
  private static final int NEEDLE_COLOR = 0xFFFFFFFF;
  private static final double SWEEP_START = Math.toRadians(135);
  private static final double SWEEP = Math.toRadians(270);
  private static final int RING_SAMPLES = 48;

  record Pixel(int x, int y) {}

  private BrassDial() {}

  public static void draw(DrawContext context, int x, int y, int radius, int value, int max) {
    context.fill(x - radius + 2, y - radius + 2, x + radius - 1, y + radius - 1, FACE_COLOR);
    for (Pixel pixel : ring(radius)) {
      context.fill(
          x + pixel.x(), y + pixel.y(), x + pixel.x() + 1, y + pixel.y() + 1, SlatePlate.BRASS);
    }
    for (Pixel pixel : needle(value, max, radius)) {
      context.fill(
          x + pixel.x(), y + pixel.y(), x + pixel.x() + 1, y + pixel.y() + 1, NEEDLE_COLOR);
    }
  }

  static List<Pixel> ring(int radius) {
    Set<Pixel> pixels = new LinkedHashSet<>();
    for (int sample = 0; sample < RING_SAMPLES; sample++) {
      pixels.add(onCircle(2 * Math.PI * sample / RING_SAMPLES, radius));
    }
    return new ArrayList<>(pixels);
  }

  static List<Pixel> needle(int value, int max, int radius) {
    double fraction = max <= 0 ? 0 : Math.clamp(value / (double) max, 0, 1);
    double angle = SWEEP_START + fraction * SWEEP;
    Set<Pixel> pixels = new LinkedHashSet<>();
    for (int length = 0; length < radius; length++) {
      pixels.add(onCircle(angle, length));
    }
    return new ArrayList<>(pixels);
  }

  static Pixel onCircle(double angle, int radius) {
    return new Pixel(
        (int) Math.round(Math.cos(angle) * radius), (int) Math.round(Math.sin(angle) * radius));
  }
}
