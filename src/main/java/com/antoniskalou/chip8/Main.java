package com.antoniskalou.chip8;

import com.antoniskalou.chip8.asm.Assembler;
import com.antoniskalou.chip8.asm.Disassembler;
import com.antoniskalou.chip8.cpu.Cpu;
import joptsimple.OptionParser;

import javax.sound.sampled.LineUnavailableException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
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

        if (opts.assemble) {
            assemble(opts);
        } else if (opts.disassemble) {
            disassemble(opts);
        } else {
            run(opts);
        }
    }

    private static void assemble(Options opts) {
        var inputPath = Path.of(opts.pathOrUrl);
        var outputPath = Path.of(opts.outputPath);
        try {
            var source = Files.readString(inputPath);
            var bytes = Assembler.assemble(source);
            Files.write(outputPath, bytes);
        } catch (IOException e) {
            error(e);
        }
    }

    private static void disassemble(Options opts) {
        var inputPath = Path.of(opts.pathOrUrl); // fixme: may be a URL
        var outputPath = Path.of(opts.outputPath);
        try {
            var bytes = Files.readAllBytes(inputPath);
            var source = Disassembler.disassemble(bytes);
            Files.writeString(outputPath, source);
        } catch (IOException e) {
            error(e);
        }
    }

    private static void run(Options opts) {
        final byte[] rom;
        try {
            rom = Rom.load(opts.pathOrUrl);
        } catch (IOException e) {
            error(e);
            return;
        }

        final var memory = new Memory();
        memory.load(Fonts.FONTSET, Fonts.BASE_ADDRESS);
        memory.load(rom, Rom.BASE_ADDRESS);

        final var screen = new Screen();
        final var cpu = new Cpu(memory, screen);

        try (final var console = new Console(opts.asciiOnly);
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
                    buzzer.stop();
                }

                console.render(screen);
                waitForNextTick(elapsed);
            }
        } catch (IOException | LineUnavailableException e) {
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
        if (remaining < 0) {
            // sometimes if the process pauses for too long, remaining becomes
            // negative. In this case, it's safe to skip.
            return;
        }

        try {
            Thread.sleep(TimeUnit.NANOSECONDS.toMillis(remaining));
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    private static Options parseOptions(String[] args) {
        var parser = new OptionParser();
        parser.accepts("ascii", "Only use ASCII characters for the sprites");
        parser.acceptsAll(Arrays.asList("s", "assemble"), "Assemble a source file into a ROM (requires the -o flag)");
        parser.acceptsAll(Arrays.asList("d", "disassemble"), "Disassemble ROM file (requires the -o flag)");
        parser.acceptsAll(Arrays.asList("h", "help"), "Show this help page");

        var outputOpt = parser
                .acceptsAll(Arrays.asList("o", "output"), "The output location of the assembler/disassembler")
                .withOptionalArg()
                .ofType(String.class);

        var pathOrUrlArg = parser
                .nonOptions("path-or-url")
                .describedAs("A file path or a URL to a Chip8 ROM")
                .ofType(String.class);

        var options = parser.parse(args);
        if (options.nonOptionArguments().size() != 1) {
            usage(parser);
        }
        if (options.has("help")) {
            usage(parser);
        }

        boolean assemble = options.has("assemble");
        boolean disassemble = options.has("disassemble");
        String output = options.valueOf(outputOpt);

        if ((assemble || disassemble) && output == null) {
            usage(parser, "--[dis]assemble requires the --output option");
        }

        return new Options(
                options.valueOf(pathOrUrlArg),
                options.has("ascii"),
                assemble,
                disassemble,
                output
        );
    }

    private static void error(final Throwable error) {
        error.printStackTrace(System.err);
        System.exit(2);
    }

    private static void usage(OptionParser parser, String msg) {
        System.err.println(msg);
        System.err.println();
        usage(parser);
    }

    private static void usage(OptionParser parser) {
        try {
            parser.printHelpOn(System.err);
            System.exit(1);
        } catch (IOException e) {
            error(e);
        }
    }

    private record Options(
            String pathOrUrl,
            boolean asciiOnly,
            boolean assemble,
            boolean disassemble,
            // nullable
            String outputPath
    ) {
    }
}
