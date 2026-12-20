package com.antoniskalou.chip8.asm.resolver;

import java.util.List;

/**
 * A CHIP-8 assembly program that has been resolved with the {@link Resolver}.
 * All references have been resolved into the symbol table.
 *
 * @param lines   the resolved lines contained in the program.
 * @param symbols a table of all symbols in the program.
 */
public record ResolvedProgram(
        List<ResolvedLine> lines,
        SymbolTable symbols
) {
}
