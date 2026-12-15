package com.antoniskalou.chip8.asm.parser;

import java.util.List;
import java.util.Map;

public record ParsedProgram(
        List<ParsedLine> lines,
        Map<String, Integer> constants
) {
}
