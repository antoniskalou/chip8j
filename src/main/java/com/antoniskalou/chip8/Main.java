package com.antoniskalou.chip8;

import java.io.IOException;
import java.nio.file.Path;

public final class Main {
    static void main(String[] args) {
        if (args.length < 1) {
            usage();
        }

        final var path = Path.of(args[0]);
        System.out.println("Loading ROM from " + path + "...");

        final byte[] rom;
        try {
            rom = Rom.load(path);
        } catch (IOException e) {
            error(e);
            return;
        }

        final var memory = new Memory();
        memory.load(Fonts.FONTSET, Fonts.BASE_ADDRESS);
        memory.load(rom, Rom.BASE_ADDRESS);
        System.out.println(memory);

        final var screen = new Screen();
        screen.draw(memory, 1, 0, 0, 1);

        final var cpu = new Cpu(memory, screen);

        clearConsole();
        while (true) {
            cpu.tick();
            renderScreen(screen);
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

    private static void renderScreen(Screen screen) {
        System.out.print("\033[H"); // move cursor to top-left
        System.out.println(screen);
        System.out.flush();
    }

    private static void clearConsole() {
        System.out.println("\033[H\033[2J");
        System.out.flush();
    }

    private static void error(final Throwable error) {
        error.printStackTrace(System.err);
        System.exit(2);
    }

    private static void usage() {
        System.err.print("Usage: chip8.jar <rom path>");
        System.exit(1);
    }
}
