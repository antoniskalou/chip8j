package com.antoniskalou.chip8;

import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

public final class Main {
    private static final int TARGET_FPS = 60;
    private static final int TARGET_HZ = 700;

    private static final int CYCLES_PER_REFRESH = TARGET_HZ / TARGET_FPS;
    private static final float REFRESH_PER_SECOND = 1.f / TARGET_FPS;
    private static final long REFRESH_PER_NANO =
            (long) (REFRESH_PER_SECOND * TimeUnit.SECONDS.toNanos(1));

    private static long timed(Runnable f) {
        long start = System.nanoTime();
        f.run();
        return System.nanoTime() - start;
    }

    static void main(String[] args) {
        var opts = parseOptions(args);

        System.out.println("Loading ROM from " + opts.path + "...");
        final byte[] rom;
        try {
            rom = Rom.load(opts.path);
        } catch (IOException e) {
            error(e);
            return;
        }

        final var memory = new Memory();
        memory.load(Fonts.FONTSET, Fonts.BASE_ADDRESS);
        memory.load(rom, Rom.BASE_ADDRESS);
        System.out.println(memory);

        final var screen = new Screen();
        final Console console;
        try {
            // fixme: use try-with-resources
            console = new Console(opts.isClassicMode);
        } catch (IOException e) {
            error(e);
            return;
        }

        final var cpu = new Cpu(memory, screen);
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

            console.render(screen);
            waitForNextTick(elapsed);
        }

        try {
            console.close();
        } catch (IOException e) {
            error(e);
        }
    }

    private static boolean handleInput(Console console, Cpu cpu) {
        try {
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
        } catch (IOException e) {
            error(e);
        }

        return false;
    }

    private static void waitForNextTick(long elapsed) {
        final long remaining = REFRESH_PER_NANO - elapsed;
        try {
            Thread.sleep(TimeUnit.NANOSECONDS.toMillis(remaining));
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    private static Options parseOptions(String[] args) {
        if (args.length < 1) {
            usage();
        }

        boolean isClassicMode = false;
        String path = null;

        for (var arg : args) {
            switch (arg) {
                case "--classic-mode" -> isClassicMode = true;
                default -> {
                    if (arg.startsWith("-")) {
                        usage("Unknown option: " + arg);
                    }

                    if (path != null) {
                        usage("Unexpected argument: " + arg);
                    }

                    path = arg;
                }
            }
        }

        if (path == null) {
            usage();
        }

        return new Options(Path.of(path), isClassicMode);
    }

    private static void error(final Throwable error) {
        error.printStackTrace(System.err);
        System.exit(2);
    }

    private static void usage(String msg) {
        System.err.println(msg);
        System.err.println();
        usage();
    }

    private static void usage() {
        System.err.println("Usage: chip8.jar [options] <rom path>\n");
        System.err.println("Options:");
        System.err.println("  --classic-mode: enable the \"classic\" sprite sheet (for incompatible terminals)");
        System.exit(1);
    }

    private record Options(Path path, boolean isClassicMode) {
    }
}
