package com.antoniskalou.chip8.asm.resolver;

import com.antoniskalou.chip8.Rom;
import com.antoniskalou.chip8.asm.AssemblyException;
import com.antoniskalou.chip8.asm.InvalidInstructionException;
import com.antoniskalou.chip8.asm.SourceLine;
import com.antoniskalou.chip8.asm.parser.ParsedProgram;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Resolver {
    private Resolver() {
    }

    public static ResolvedProgram resolve(ParsedProgram program) {
        throw new IllegalStateException("unimplemented");
    }

    // replace references with their addresses
    public static String resolveLabels(String line, Map<String, Integer> labels) {
        var parts = line.split("\\s+");

        for (int i = 0; i < parts.length; i++) {
            var address = labels.get(parts[i].toLowerCase(Locale.ROOT));
            if (address != null) {
                parts[i] = "0x" + Integer.toHexString(address);
            }
        }

        return String.join(" ", parts);
    }

    // find all references in the source
    public static ParsedLines collectLabels(List<SourceLine> lines) {
        var labels = new HashMap<String, Integer>();
        var instructions = new ArrayList<SourceLine>();

        int address = Rom.BASE_ADDRESS;
        for (SourceLine line : lines) {
            var content = line.content().strip();
            if (content.isBlank()) {
                continue;
            }

            // extract label if present
            if (content.contains(":")) {
                var parts = content.split(":", 2);
                var label = parts[0].strip().toLowerCase(Locale.ROOT);

                if (labels.putIfAbsent(label, address) != null) {
                    throw new AssemblyException(
                            line,
                            new InvalidInstructionException("Duplicate label: " + label)
                    );
                }

                content = parts[1].strip();
            }

            if (content.isBlank()) {
                continue;
            }

            instructions.add(new SourceLine(
                    line.number(),
                    line.original(),
                    content
            ));

            address += 2;
        }

        return new ParsedLines(instructions, labels);
    }

    public static String resolveConstants(String line, Map<String, Integer> consts) {
        final var pattern = Pattern.compile("\\b[A-Za-z_][A-Za-z0-9_]*\\b");

        var matcher = pattern.matcher(line);
        var result = new StringBuilder();

        while (matcher.find()) {
            var replacement = consts.get(matcher.group());

            matcher.appendReplacement(
                    result,
                    replacement == null
                            ? Matcher.quoteReplacement(matcher.group())
                            : Matcher.quoteReplacement(replacement.toString())
            );
        }

        matcher.appendTail(result);
        return result.toString();
    }

    public static ParsedLines collectConstants(List<SourceLine> lines) {
        var consts = new HashMap<String, Integer>();
        var instructions = new ArrayList<SourceLine>();

        for (var line : lines) {
            var content = line.content().strip();

            if (!content.startsWith(".define")) {
                instructions.add(line);
                continue;
            }

            var parts = content.substring(".define".length())
                    .strip()
                    .split("\\s+", 2);

            if (parts.length != 2) {
                throw new AssemblyException(
                        line,
                        new InvalidInstructionException("Invalid constant definition")
                );
            }

            var name = parts[0].toLowerCase(Locale.ROOT);
            int value;
            try {
                value = Integer.decode(parts[1]);
            } catch (NumberFormatException e) {
                throw new AssemblyException(
                        line,
                        new InvalidInstructionException("Non-numeric constant value: " + parts[1])
                );
            }

            if (consts.putIfAbsent(name, value) != null) {
                throw new AssemblyException(
                        line,
                        new InvalidInstructionException("Duplicate constant: " + name)
                );
            }
        }
        return new ParsedLines(instructions, consts);
    }

    public record ParsedLines(
            List<SourceLine> lines,
            Map<String, Integer> references
    ) {
    }
}
