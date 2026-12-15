package com.antoniskalou.chip8.asm.resolver;

import java.util.List;

public record ResolvedProgram(
        List<ResolvedLine> lines,
        SymbolTable symbols
) {
}
