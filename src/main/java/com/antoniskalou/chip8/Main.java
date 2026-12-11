package com.antoniskalou.chip8;

import java.io.IOException;
import java.nio.file.Path;

public final class Main {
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
        final var console = new ConsoleRenderer(System.out, opts.isClassicMode);

        final var cpu = new Cpu(memory, screen);
        console.clear();
        while (true) {
            cpu.tick();
            console.render(screen);
            waitForNextTick();
        }
    }

    private static void waitForNextTick() {
        try {
            Thread.sleep(20);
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
