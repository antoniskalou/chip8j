package com.antoniskalou.chip8.asm.resolver;

import com.antoniskalou.chip8.InvalidInstructionException;

import java.util.Map;

/**
 * A table containing all valid symbol references within a program. Each
 * table is a reference from some kind of string to a raw ROM address.
 *
 * @param constants the constant values of the program.
 * @param labels    the labels of the program.
 */
public record SymbolTable(
        Map<String, Integer> constants,
        Map<String, Integer> labels
) {
    /**
     * Attempt a lookup of the given name in the constants and labels tables.
     *
     * @param name the name of the symbol.
     * @return the value the symbol points to.
     * @throws InvalidInstructionException if the symbol does not exist.
     */
    int lookup(String name) {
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
