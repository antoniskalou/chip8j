package com.antoniskalou.chip8.asm.parser;

import com.antoniskalou.chip8.InvalidInstructionException;
import com.antoniskalou.chip8.asm.AssemblyException;
import com.antoniskalou.chip8.asm.Operand;
import com.antoniskalou.chip8.asm.SourceLine;
import com.antoniskalou.chip8.asm.Statement;

import java.util.*;
import java.util.regex.Pattern;

/**
 * Parses source lines provided by the {@link com.antoniskalou.chip8.asm.preprocessor.Preprocessor}.
 */
public final class Parser {
    private static final Pattern IDENTIFIER_PATTERN =
            Pattern.compile("\\b[A-Za-z_][A-Za-z0-9_]*\\b");

    private Parser() {
    }

    /**
     * Parse a list of source lines, returning a {@link ParsedProgram}.
     *
     * @param sources a list of lines to parse.
     * @return a parsed program.
     * @throws AssemblyException if there are assembly errors in the program.
     */
    public static ParsedProgram parse(List<SourceLine> sources) {
        var parsedLines = new ArrayList<ParsedLine>();
        var constants = new HashMap<String, Integer>();

        for (var sourceLine : sources) {
            var content = sourceLine.content();
            if (content.isBlank()) {
                continue;
            }

            if (content.startsWith(".define")) {
                parseDefine(sourceLine, constants);
                continue;
            }

            String label = null;
            if (content.contains(":")) {
                var parts = content.split(":", 2);
                label = parts[0].strip().toLowerCase(Locale.ROOT);

                if (!IDENTIFIER_PATTERN.matcher(label).matches()) {
                    throw error(sourceLine, "Duplicate label: " + label);
                }

                content = parts[1].strip();
            }

            Statement statement = content.isBlank()
                    ? null
                    : parseStatement(sourceLine, content);

            if (label != null || statement != null) {
                parsedLines.add(new ParsedLine(
                        sourceLine,
                        label,
                        statement
                ));
            }
        }

        return new ParsedProgram(parsedLines, constants);
    }

    private static void parseDefine(SourceLine source, Map<String, Integer> constants) {
        var definition = source.content()
                .substring(".define".length())
                .strip()
                .split("\\s+");

        if (definition.length != 2) {
            throw error(source, "Invalid constant definition");
        }

        var name = definition[0].toLowerCase(Locale.ROOT);
        if (!IDENTIFIER_PATTERN.matcher(name).matches()) {
            throw error(source, "Invalid constant name: " + name);
        }

        final int value;
        try {
            value = Integer.decode(definition[1]);
        } catch (NumberFormatException ex) {
            throw error(source, "Non-numeric constant value: " + definition[1]);
        }

        if (constants.putIfAbsent(name, value) != null) {
            throw error(source, "Duplicate constant name: " + name);
        }
    }

    private static Statement parseStatement(SourceLine source, String content) {
        var parts = content.split("\\s+");
        var mnemonic = parts[0].toLowerCase(Locale.ROOT);

        var operands = Arrays.stream(parts)
                .skip(1)
                .filter(token -> !token.isBlank())
                .map(token -> {
                    try {
                        return Operand.parse(token);
                    } catch (InvalidInstructionException e) {
                        throw new AssemblyException(source, e);
                    }
                })
                .toList();

        if (mnemonic.equals(".bytes")) {
            if (operands.isEmpty()) {
                throw error(source, ".bytes requires at least one value");
            }

            return new Statement.Bytes(operands);
        }

        return new Statement.Instruction(mnemonic, operands);
    }

    private static AssemblyException error(SourceLine source, String message) {
        return new AssemblyException(source, new InvalidInstructionException(message));
    }
}
