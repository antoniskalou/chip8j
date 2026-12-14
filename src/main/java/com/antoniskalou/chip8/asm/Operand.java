package com.antoniskalou.chip8.asm;

import java.util.regex.Pattern;

sealed interface Operand {
    Pattern REGISTER_PATTERN = Pattern.compile("v\\[\\s*(.+)]\\s*");
    Pattern INDIRECT_INDEX_PATTERN = Pattern.compile("\\[\\s*[iI]\\s*]");

    static Operand parse(String token) {
        var matcher = REGISTER_PATTERN.matcher(token);
        if (matcher.matches()) {
            return new Register(
                    Integer.decode(matcher.group(1))
            );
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
            throw invalidOperand(token, e);
        }
    }

    static int register(Operand operand) {
        if (operand instanceof Register(int index)) {
            return index;
        }

        throw invalidOperand(operand.toString());
    }

    static int immediate(Operand operand) {
        if (operand instanceof Immediate(int value)) {
            return value;
        }

        throw invalidOperand(operand.toString());
    }

    private static IllegalArgumentException invalidOperand(String s) {
        return invalidOperand(s, null);
    }

    private static IllegalArgumentException invalidOperand(String s, Throwable e) {
        return new IllegalArgumentException("Invalid operand: " + s, e);
    }

    record Register(int index) implements Operand {
    }

    record Immediate(int value) implements Operand {
    }

    record Index() implements Operand {
    }

    record Delay() implements Operand {
    }

    record Sound() implements Operand {
    }

    record Key() implements Operand {
    }

    record IndirectIndex() implements Operand {
    }
}
