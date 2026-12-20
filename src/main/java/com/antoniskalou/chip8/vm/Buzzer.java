package com.antoniskalou.chip8.vm;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import java.util.concurrent.locks.LockSupport;

/**
 * A CHIP-8 buzzer, used for playing "beep" sounds at the user's discretion.
 * <p>
 * The buzzer holds on to resources, so it must be closed when it is no longer needed. It will start
 * a daemon thread to play sounds on so as not to block the main thread.
 */
final class Buzzer implements AutoCloseable {
    private static final float SAMPLE_RATE = 44100;

    private final SourceDataLine line;

    private final Thread audioThread;

    private volatile boolean playing = false;
    private volatile boolean running = true;

    /**
     * Create a new {@link Buzzer}.
     *
     * @throws LineUnavailableException if the audio line can not be created.
     */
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

    /**
     * Start playing the buzzer, will beep continuously until stopped.
     *
     * @see #pause()
     */
    public void start() {
        playing = true;
        LockSupport.unpark(audioThread);
    }

    /**
     * Pause buzzer playback, will stop all sounds until started again.
     * <p>
     * Can be restarted safely with {@link #start()}.
     */
    public void pause() {
        playing = false;
    }

    /**
     * Release the audio line and the background thread.
     * <p>
     * Will join on the audio thread, so may block.
     */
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
