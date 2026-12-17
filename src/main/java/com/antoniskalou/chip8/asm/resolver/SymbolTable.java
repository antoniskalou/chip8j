package com.antoniskalou.chip8.asm.resolver;

import com.antoniskalou.chip8.InvalidInstructionException;

import java.util.Map;

public record SymbolTable(
        Map<String, Integer> constants,
        Map<String, Integer> labels
) {
    int lookup(String name) throws InvalidInstructionException {
        var constant = constants.get(name);

        if (constant != null) {
            return constant;
        }

        var label = labels.get(name);

        if (label != null) {
            return label;
        }

        throw new InvalidInstructionException("Unknown symbol: " + name);
    }
}
