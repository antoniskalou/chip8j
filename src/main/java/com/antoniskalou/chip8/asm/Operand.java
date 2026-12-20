package com.antoniskalou.chip8.asm;

import com.antoniskalou.chip8.Bytes;
import com.antoniskalou.chip8.InvalidInstructionException;

import java.util.Locale;
import java.util.regex.Pattern;

import static com.antoniskalou.chip8.Bytes.requireUnsigned;
import static java.util.Objects.requireNonNull;

/**
 * The operand part of an assembly instruction.
 * <p>
 * Operands represent the arguments supplied to an instruction, such as the
 * registers, immediate values or symbols in:
 *
 * <pre>{@code
 * ld v0, 0xFF
 * }</pre>
 */
public sealed interface Operand {
    Pattern REGISTER_PATTERN = Pattern.compile("v\\s*(.+)\\s*");
    Pattern INDIRECT_INDEX_PATTERN = Pattern.compile("\\[\\s*[iI]\\s*]");
    Pattern IDENTIFIER_PATTERN =
            Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");

    /**
     * Attempt to parse an operand given a plain string token.
     *
     * @param token the token to parse.
     * @return the parsed operand.
     * @throws InvalidInstructionException if the token does not represent a valid operand.
     */
    static Operand parse(String token) {
        try {
            return parseOperand(token);
        } catch (IllegalArgumentException e) {
            throw new InvalidInstructionException("Invalid operand: " + token, e);
        }
    }

    private static Operand parseOperand(String token) {
        var matcher = REGISTER_PATTERN.matcher(token);
        if (matcher.matches()) {
            return new Register(decodeRegister(matcher.group(1)));
        }

        if (INDIRECT_INDEX_PATTERN.matcher(token).matches()) {
            return new IndirectIndex();
        }

        var special = switch (token.toLowerCase()) {
            case "i" -> new Index();
            case "delay" -> new Delay();
            case "sound" -> new Sound();
            case "key" -> new Key();
            default -> null;
        };
        if (special != null) {
            return special;
        }

        try {
            return new Immediate(Integer.decode(token));
        } catch (NumberFormatException e) {
            // assume it's a label then
            if (IDENTIFIER_PATTERN.matcher(token).matches()) {
                return new SymbolReference(token.toLowerCase(Locale.ROOT));
            }

            throw new InvalidInstructionException("Invalid operand format: " + token, e);
        }
    }

    // there's an edge-case for register: it shouldn't allow the 0xFF format, it should
    // either allow a plain decimal (v15) or a plain hex value (vf/VF).
    private static int decodeRegister(String token) {
        try {
            return Integer.parseUnsignedInt(token, 10);
        } catch (NumberFormatException _) {
            // try hex instead...
        }

        try {
            return Integer.parseUnsignedInt(token, 16);
        } catch (NumberFormatException e) {
            throw new InvalidInstructionException("Invalid register format: " + token, e);
        }
    }

    /**
     * Fetch the operand's register value.
     *
     * @param operand the operand to get the value from.
     * @return the register value.
     * @throws InvalidInstructionException if the operand is not a register.
     */
    static int register(Operand operand) {
        if (operand instanceof Register(int index)) {
            return index;
        }

        throw new InvalidInstructionException("Invalid register operand: " + operand);
    }

    /**
     * Fetch an immediate 12-bit value.
     *
     * @param operand the operand to get the value from.
     * @return the immediate value.
     * @throws InvalidInstructionException if the operand is not an immediate value.
     */
    static int immediate(Operand operand) {
        if (operand instanceof Immediate(int value)) {
            return value;
        }

        throw new InvalidInstructionException("Invalid immediate operand: " + operand);
    }

    /**
     * Fetch an immediate 8-bit value.
     *
     * @param operand the operand to get the value from.
     * @return the immediate value.
     * @throws InvalidInstructionException if the operand is not an immediate value,
     *                                     or if it is larger than 8-bits.
     */
    static byte immediate8(Operand operand) {
        int value = immediate(operand);
        if (!Bytes.isUnsigned(value, 8)) {
            throw new InvalidInstructionException(
                    "Immediate operand is larger than 8-bits: " + value
            );
        }
        return (byte) value;
    }

    /**
     * A register operand, e.g. {@code v1} or {@code vf}.
     *
     * @param index an index reference to a register.
     */
    record Register(int index) implements Operand {
        public Register {
            requireUnsigned(index, 4);
        }
    }

    /**
     * An immediate value, e.g. {@code 0xFF} or {@code 1917}.
     *
     * @param value the value contained in the immediate operand.
     */
    record Immediate(int value) implements Operand {
        public Immediate {
            requireUnsigned(value, 12);
        }
    }

    /**
     * The index register {@code I}.
     */
    record Index() implements Operand {
    }

    /**
     * An indirect reference to the index register, commonly known as {@code [I]}.
     */
    record IndirectIndex() implements Operand {
    }

    /**
     * The delay register, commonly known as {@code dt}.
     */
    record Delay() implements Operand {
    }

    /**
     * The sound register, commonly known as {@code st}.
     */
    record Sound() implements Operand {
    }

    /**
     * An operand used by key-related instructions, e.g. {@code ld v2 key}.
     */
    record Key() implements Operand {
    }

    /**
     * A reference to a symbol somewhere else in the program.
     *
     * @param name the name of the reference.
     */
    record SymbolReference(String name) implements Operand {
        public SymbolReference {
            requireNonNull(name);
            if (name.isBlank()) {
                throw new IllegalArgumentException("Blank symbol reference name not allowed");
            }
        }
    }
}
