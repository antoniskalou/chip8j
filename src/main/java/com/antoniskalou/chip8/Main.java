package com.antoniskalou.chip8;

import com.antoniskalou.chip8.asm.Assembler;
import com.antoniskalou.chip8.asm.Disassembler;
import com.antoniskalou.chip8.vm.Vm;
import joptsimple.OptionParser;
import org.jspecify.annotations.NullUnmarked;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import static java.util.Objects.requireNonNull;

public final class Main {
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

    private static void assemble(Options options) {
        var inputPath = Path.of(options.pathOrUrl);
        var outputPath = Path.of(requireNonNull(options.outputPath,
                "missing output path for assemble"));
        var includeDirectories = options.includeDirectories.stream()
                .distinct()
                .map(Path::of)
                .toList();
        try {
            var bytes = Assembler.assemble(inputPath, includeDirectories);
            Files.write(outputPath, bytes);
        } catch (IOException e) {
            error(e);
        }
    }

    private static void disassemble(Options options) {
        var inputPath = Path.of(options.pathOrUrl); // fixme: may be a URL
        var outputPath = Path.of(requireNonNull(options.outputPath,
                "missing output path for disassemble"));
        try {
            var bytes = Files.readAllBytes(inputPath);
            var source = Disassembler.disassemble(bytes);
            Files.writeString(outputPath, source);
        } catch (IOException e) {
            error(e);
        }
    }

    private static void run(Options options) {
        try {
            Vm.run(new Vm.Options(
                    options.pathOrUrl,
                    options.asciiOnly
            ));
        } catch (IOException e) {
            error(e);
        }
    }

    // jopt.simple is a bit weird with nullability, same method, different
    // nullability contract depending on if the option is required or optional.
    @NullUnmarked
    private static Options parseOptions(String[] args) {
        var parser = new OptionParser();
        parser.accepts("ascii", "Only use ASCII characters for the sprites");
        parser.acceptsAll(Arrays.asList("s", "assemble"), "Assemble a source file into a ROM (requires the -o flag)");
        parser.acceptsAll(Arrays.asList("d", "disassemble"), "Disassemble ROM file (requires the -o flag)");
        parser.acceptsAll(Arrays.asList("h", "help"), "Show this help page");

        var outputOpt = parser
                .acceptsAll(List.of("o", "output"), "The output location of the assembler/disassembler")
                .withOptionalArg()
                .ofType(String.class);
        var includeOpt = parser
                .acceptsAll(List.of("I", "include-directory"))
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
                output,
                options.valuesOf(includeOpt)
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
            @Nullable String outputPath,
            List<String> includeDirectories
    ) {
    }
}
