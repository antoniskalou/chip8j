package com.antoniskalou.chip8.asm.parser;

import java.util.List;
import java.util.Map;

/**
 * A CHIP-8 assembly program that has been parsed with the {@link Parser}.
 *
 * @param lines     the parsed lines contained in the program.
 * @param constants a mapping of constant values parsed from the source file.
 */
public record ParsedProgram(
        List<ParsedLine> lines,
        Map<String, Integer> constants
) {
}
