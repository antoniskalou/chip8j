package com.antoniskalou.chip8.asm.resolver;

import java.util.Map;

public record SymbolTable(
        Map<String, Integer> constants,
        Map<String, Integer> labels
) {

}
