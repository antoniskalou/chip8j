package com.antoniskalou.chip8.asm.resolver;

import com.antoniskalou.chip8.asm.InvalidOperandException;

import java.util.Map;

public record SymbolTable(
        Map<String, Integer> constants,
        Map<String, Integer> labels
) {
    int lookup(String name) {
        var constant = constants.get(name);

        if (constant != null) {
            return constant;
        }

        var label = labels.get(name);

        if (label != null) {
            return label;
        }

        // todo: use a better error
        throw new InvalidOperandException("Unknown symbol: " + name);
    }
}
