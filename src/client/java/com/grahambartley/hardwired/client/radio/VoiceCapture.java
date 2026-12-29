package com.grahambartley.hardwired.client.radio;

import com.grahambartley.hardwired.config.SoundSettings;
import com.grahambartley.hardwired.radio.AdpcmCodec;
import com.grahambartley.hardwired.radio.VoiceFormat;
import com.grahambartley.shared.config.client.api.ClientSettings;
import java.util.function.Consumer;

public final class VoiceCapture {

  static final class MicHealth {
    private static final int DEAD_FRAMES = 10;
    private int deadFrames;

    boolean refused(short[] frame) {
      deadFrames = isDead(frame) ? deadFrames + 1 : 0;
      return deadFrames >= DEAD_FRAMES;
    }

    private static boolean isDead(short[] frame) {
      for (short sample : frame) {
        if (sample != 0) {
          return false;
        }
      }
      return true;
    }
  }

  interface Source {
    void open() throws MicFailure;

    void read(short[] frame) throws MicFailure;

    void close();
  }

  private final Source source;
  private final Consumer<byte[]> frames;
  private final Consumer<MicProblem> problems;
  private volatile boolean running = true;

  private VoiceCapture(Source source, Consumer<byte[]> frames, Consumer<MicProblem> problems) {
    this.source = source;
    this.frames = frames;
    this.problems = problems;
  }

  public static VoiceCapture start(Consumer<byte[]> frames, Consumer<MicProblem> problems) {
    return start(
        new MicrophoneSource(ClientSettings.value(SoundSettings.MICROPHONE)), frames, problems);
  }

  static VoiceCapture start(Source source, Consumer<byte[]> frames, Consumer<MicProblem> problems) {
    VoiceCapture capture = new VoiceCapture(source, frames, problems);
    Thread thread = new Thread(capture::run, "Hardwired Microphone");
    thread.setDaemon(true);
    thread.start();
    return capture;
  }

  public void stop() {
    running = false;
    source.close();
  }

  private void run() {
    try {
      source.open();
      AdpcmCodec encoder = new AdpcmCodec();
      MicHealth health = new MicHealth();
      short[] frame = new short[VoiceFormat.FRAME_SAMPLES];
      while (running) {
        source.read(frame);
        if (!running) {
          return;
        }
        if (health.refused(frame)) {
          problems.accept(MicProblem.REFUSED);
          return;
        }
        frames.accept(encoder.encode(frame));
      }
    } catch (MicFailure failure) {
      if (running) {
        problems.accept(failure.problem());
      }
    } finally {
      source.close();
    }
  }
}
