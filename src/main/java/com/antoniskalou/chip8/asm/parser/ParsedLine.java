package com.antoniskalou.chip8.asm.parser;

import com.antoniskalou.chip8.asm.SourceLine;
import com.antoniskalou.chip8.asm.Statement;
import org.jspecify.annotations.Nullable;

public record ParsedLine(
        SourceLine source,
        @Nullable String label,
        @Nullable Statement statement
) {
}
