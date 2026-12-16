package com.antoniskalou.chip8.vm;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import java.util.concurrent.locks.LockSupport;

public final class Buzzer implements AutoCloseable {
    private static final float SAMPLE_RATE = 44100;

    private final SourceDataLine line;

    private final Thread audioThread;

    private volatile boolean playing = false;
    private volatile boolean running = true;

    public Buzzer() throws LineUnavailableException {
        var format = new AudioFormat(SAMPLE_RATE, 8, 1, true, false);

        line = AudioSystem.getSourceDataLine(format);
        line.open(format, 1024);

        // line belongs to audioThread from here on
        audioThread = new Thread(this::play);
        audioThread.setName("buzzer-audio");
        audioThread.setDaemon(true);
        audioThread.start();
    }

    private void play() {
        line.start();

        byte[] buffer = new byte[512];
        while (running) {
            // park thread if we're not outputting anything
            while (!playing && running) {
                line.flush();
                LockSupport.park();
            }

            for (int i = 0; i < buffer.length; i++) {
                buffer[i] = (byte) ((i % 100 < 50) ? 100 : -100);
            }

            line.write(buffer, 0, buffer.length);
        }

        line.stop();
        line.close();
    }

    public void start() {
        playing = true;
        LockSupport.unpark(audioThread);
    }

    public void stop() {
        playing = false;
    }

    @Override
    public void close() {
        running = false;
        LockSupport.unpark(audioThread);

        try {
            audioThread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
