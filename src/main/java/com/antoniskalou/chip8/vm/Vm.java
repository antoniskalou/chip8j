package com.antoniskalou.chip8.vm;

import com.antoniskalou.chip8.InvalidInstructionException;
import com.antoniskalou.chip8.vm.cpu.Cpu;

import javax.sound.sampled.LineUnavailableException;
import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * The CHIP-8 virtual machine.
 */
public final class Vm {
    private static final int TARGET_FPS = 60;
    private static final int TARGET_HZ = 700;

    private static final int CYCLES_PER_REFRESH = TARGET_HZ / TARGET_FPS;
    private static final float REFRESH_PER_SECOND = 1.f / TARGET_FPS;
    private static final long REFRESH_PER_NANO =
            (long) (REFRESH_PER_SECOND * TimeUnit.SECONDS.toNanos(1));

    private Vm() {
    }

    /**
     * Run the virtual machine until exit. Will block the thread.
     *
     * @param options configuration options for the VM.
     * @throws IOException if the requested ROM could not be loaded.
     * @throws VmException if VM execution fails.
     */
    public static void run(Options options) throws IOException {
        final byte[] rom = Rom.load(options.pathOrUrl);

        final var memory = new Memory();
        memory.load(Fonts.FONTSET, Fonts.BASE_ADDRESS);
        memory.load(rom, Rom.BASE_ADDRESS);

        final var screen = new Screen();
        final var cpu = new Cpu(memory, screen);

        try (final var console = new Console(options.asciiOnly);
             final var buzzer = new Buzzer()) {
            console.clear();

            boolean shouldExit = false;
            while (!shouldExit) {
                shouldExit = handleInput(console, cpu);

                cpu.displayRefresh();
                cpu.tickTimers();
                var elapsed = timed(() -> {
                    for (int i = 0; i < CYCLES_PER_REFRESH; i++) {
                        cpu.tick();
                    }
                });

                if (cpu.isSoundPlaying()) {
                    buzzer.start();
                } else {
                    buzzer.pause();
                }

                console.render(screen);
                waitForNextTick(elapsed);
            }
        } catch (LineUnavailableException e) {
            throw new IOException(e);
        } catch (InvalidInstructionException e) {
            throw new VmException(cpu.state(), e);
        }
    }

    private static boolean handleInput(Console console, Cpu cpu) throws IOException {
        for (var event : console.readKeys()) {
            int scancode = event.keyCode();
            if (scancode == 27 || scancode == 'Q') {
                return true;
            }

            final int key = switch (scancode) {
                case '1' -> 0x1;
                case '2' -> 0x2;
                case '3' -> 0x3;
                case '4' -> 0xC;
                case 'q' -> 0x4;
                case 'w' -> 0x5;
                case 'e' -> 0x6;
                case 'r' -> 0xD;
                case 'a' -> 0x7;
                case 's' -> 0x8;
                case 'd' -> 0x9;
                case 'f' -> 0xE;
                case 'z' -> 0xA;
                case 'x' -> 0x0;
                case 'c' -> 0xB;
                case 'v' -> 0xF;
                default -> -1;
            };

            if (key >= 0) {
                cpu.pressKey(key, event.isPressed());
            }
        }

        return false;
    }

    private static void waitForNextTick(long elapsed) {
        final long remaining = REFRESH_PER_NANO - elapsed;
        if (remaining < 0) {
            // sometimes if the process pauses for too long, remaining becomes
            // negative. In this case, it's safe to skip.
            return;
        }

        try {
            Thread.sleep(TimeUnit.NANOSECONDS.toMillis(remaining));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
    }

    private static long timed(Runnable f) {
        long start = System.nanoTime();
        f.run();
        return System.nanoTime() - start;
    }

    /**
     * Configuration parameters for {@link Vm}
     *
     * @param pathOrUrl a path or a URL to a ROM file.
     * @param asciiOnly if the rendering should use plain ASCII.
     */
    public record Options(
            String pathOrUrl,
            boolean asciiOnly
    ) {
    }
}
