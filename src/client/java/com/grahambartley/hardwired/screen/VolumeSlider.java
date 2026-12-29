package com.grahambartley.hardwired.screen;

import com.grahambartley.hardwired.radio.ReceptionMix;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

public final class VolumeSlider extends SliderWidget {

  private final IntConsumer sink;

  public VolumeSlider(final int width, final int height, final int volume, final IntConsumer sink) {
    super(0, 0, width, height, Text.empty(), (double) volume / ReceptionMix.MAX_VOLUME);
    this.sink = sink;
    updateMessage();
  }

  @Override
  protected void updateMessage() {
    setMessage(
        Text.translatable("screen.hardwired.radio.volume")
            .append(Text.literal(": " + volume() + "%")));
  }

  @Override
  protected void applyValue() {
    sink.accept(volume());
  }

  private int volume() {
    return (int) Math.round(value * ReceptionMix.MAX_VOLUME);
  }
}
