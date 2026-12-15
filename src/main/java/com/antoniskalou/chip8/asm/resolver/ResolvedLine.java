package com.antoniskalou.chip8.asm.resolver;

import com.antoniskalou.chip8.asm.SourceLine;
import com.antoniskalou.chip8.asm.Statement;

public record ResolvedLine(
        SourceLine source,
        int address,
        Statement statement
) {
}
