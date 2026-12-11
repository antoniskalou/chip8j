package com.antoniskalou.chip8;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

public class Buzzer implements AutoCloseable {
    private static final float SAMPLE_RATE = 44100;
    private final SourceDataLine line;

    public Buzzer() throws LineUnavailableException {
        var format = new AudioFormat(SAMPLE_RATE, 8, 1, true, false);
        line = AudioSystem.getSourceDataLine(format);
        line.open(format);
    }

    public void start() {
        line.start();
        byte[] buffer = new byte[1024];
        for (int i = 0; i < buffer.length; i++) {
            buffer[i] = (byte) ((i % 100 < 50) ? 100 : -100);
        }
        line.write(buffer, 0, buffer.length);
    }

    public void stop() {
        line.stop();
    }

    @Override
    public void close() {
        line.stop();
        line.close();
    }
}
