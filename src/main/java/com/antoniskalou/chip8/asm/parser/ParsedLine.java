package com.antoniskalou.chip8.asm.parser;

import com.antoniskalou.chip8.asm.SourceLine;
import com.antoniskalou.chip8.asm.Statement;

public record ParsedLine(
        SourceLine source,
        String label, // nullable
        Statement statement
) {
}
