package com.antoniskalou.chip8.asm;

import com.antoniskalou.chip8.cpu.Instruction;
import com.antoniskalou.chip8.cpu.Operation;

import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

import static com.antoniskalou.chip8.cpu.Operation.*;

public class Assembler {
    private static final Pattern REGISTER_PATTERN = Pattern.compile("v\\[\\s*(.+)]\\s*");

    private Assembler() {
    }

    public static byte[] assemble(String source) {
        var bytes = new ByteArrayOutputStream();

        for (var line : parseLines(source)) {
            var parts = line.split("\\s+");
            if (line.isBlank() || parts.length == 0) {
                continue;
            }

            int opcode = parseInstruction(line).opcode();
            // preserve endianness
            bytes.write((opcode >>> 8) & 0xFF);
            bytes.write(opcode & 0xFF);
        }

        return bytes.toByteArray();
    }

    private static Instruction parseInstruction(String line) {
        var parts = line.split("\\s+");

        if (parts.length == 0) {
            throw invalidFormat(line);
        }

        var operands = Arrays.copyOfRange(parts, 1, parts.length);
        return switch (parts[0].toLowerCase()) {
            case "cls" -> Instruction.of(CLEAR);
            case "ret" -> Instruction.of(RETURN);
            case "jp" -> parseJp(operands);
            case "call" -> Instruction.nnn(CALL, immediate(operands[0]));
            case "se" -> parseSe(operands[0], operands[1]);
            case "sne" -> parseSne(operands[0], operands[1]);
            case "ld" -> parseLd(operands[0], operands[1]);
            case "add" -> parseAdd(operands[0], operands[1]);
            case "sub" -> parseRegisterPair(parts, SUBTRACT_VY_FROM_VX);
            case "subn" -> parseRegisterPair(parts, SUBTRACT_VX_FROM_VY);
            case "or" -> parseRegisterPair(parts, BINARY_OR);
            case "and" -> parseRegisterPair(parts, BINARY_AND);
            case "xor" -> parseRegisterPair(parts, BINARY_XOR);
            case "shr" -> Instruction.x(SHIFT_RIGHT, register(operands[0]));
            case "shl" -> Instruction.x(SHIFT_LEFT, register(operands[0]));
            case "skp" -> Instruction.x(SKIP_IF_PRESSED, register(operands[0]));
            case "sknp" -> Instruction.x(SKIP_IF_NOT_PRESSED, register(operands[0]));
            case "rand" -> Instruction.xnn(RANDOM, register(operands[0]), immediate(operands[1]));
            case "font" -> Instruction.x(SET_FONT, register(operands[0]));
            case "bcd" -> Instruction.x(BCD, register(operands[0]));
            case "draw" -> Instruction.xyn(DRAW,
                    register(operands[0]),
                    register(operands[1]),
                    immediate(operands[2])
            );
            default -> throw unknownOpcode(line);
        };
    }

    private static Instruction parseJp(String[] parts) {
        if (parts.length == 1) {
            return Instruction.nnn(JUMP, immediate(parts[0]));
        }

        var dest = parts[0];
        var src = parts[1];

        if (isRegister(dest)) {
            if (register(dest) != 0) {
                throw invalidFormat(dest);
            }
            
            return Instruction.nnn(JUMP_V0, immediate(src));
        }

        throw invalidFormat(dest + " " + src);
    }

    private static Instruction parseSe(String x, String y) {
        int vx = register(x);

        if (isRegister(y)) {
            return Instruction.xy(SKIP_IF_VX_VY_EQ, vx, register(y));
        }

        return Instruction.xnn(SKIP_IF_EQ, vx, immediate(y));
    }

    private static Instruction parseSne(String x, String y) {
        int vx = register(x);

        if (isRegister(y)) {
            return Instruction.xy(SKIP_IF_VX_VY_NE, vx, register(y));
        }

        return Instruction.xnn(SKIP_IF_NE, vx, immediate(y));
    }

    private static Instruction parseAdd(String dest, String src) {
        if (isIndex(dest) && isRegister(src)) {
            return Instruction.x(ADD_TO_INDEX, register(src));
        }

        if (isRegister(dest)) {
            int x = register(dest);
            if (isRegister(src)) {
                return Instruction.xy(ADD_VX_TO_VY, x, register(src));
            } else {
                return Instruction.xnn(ADD, x, immediate(src));
            }
        }

        throw invalidFormat(dest + " " + src);
    }

    private static Instruction parseLd(String dest, String src) {
        if (isIndex(dest)) {
            return Instruction.nnn(SET_INDEX, immediate(src));
        }

        if (isIndirectIndex(dest)) {
            return Instruction.x(STORE, register(src));
        }

        if (isIndirectIndex(src)) {
            return Instruction.x(LOAD, register(dest));
        }

        if (isDelay(src)) {
            return Instruction.x(READ_DELAY, register(dest));
        }

        if (isDelay(dest)) {
            return Instruction.x(SET_DELAY, register(src));
        }

        if (isKey(src)) {
            return Instruction.x(WAIT_UNTIL_PRESSED, register(dest));
        }

        if (isSound(dest)) {
            return Instruction.x(SET_SOUND, register(src));
        }

        if (isRegister(dest) && isRegister(src)) {
            return Instruction.xy(SET_VX_TO_VY, register(dest), register(src));
        }

        if (isRegister(dest)) {
            return Instruction.xnn(SET, register(dest), immediate(src));
        }

        throw invalidFormat(dest + " " + src);
    }

    private static Instruction parseRegisterPair(String[] parts, Operation op) {
        return Instruction.xy(op, register(parts[1]), register(parts[2]));
    }

    private static int register(String part) {
        var matcher = REGISTER_PATTERN.matcher(part);
        if (!matcher.matches()) {
            throw invalidFormat(part);
        }

        var intPart = matcher.group(1);
        try {
            return Integer.decode(intPart);
        } catch (NumberFormatException e) {
            throw invalidFormat(part, e);
        }
    }

    private static int immediate(String part) {
        try {
            return Integer.decode(part);
        } catch (NumberFormatException e) {
            throw invalidFormat(part, e);
        }
    }

    private static boolean isRegister(String s) {
        return REGISTER_PATTERN.matcher(s).matches();
    }

    private static boolean isIndex(String s) {
        return s.equalsIgnoreCase("i");
    }

    private static boolean isIndirectIndex(String s) {
        return s.matches("\\[\\s*[iI]\\s*]");
    }

    private static boolean isDelay(String s) {
        return s.equalsIgnoreCase("delay");
    }

    private static boolean isSound(String s) {
        return s.equalsIgnoreCase("sound");
    }

    private static boolean isKey(String s) {
        return s.equalsIgnoreCase("key");
    }

    // todo: use stream
    private static List<String> parseLines(String s) {
        return s.lines()
                .map(line -> line.replaceAll("//.*$", "").trim())
                .toList();
    }

    private static IllegalArgumentException invalidFormat(String s) {
        return new IllegalArgumentException("Invalid format: " + s);
    }

    private static IllegalArgumentException invalidFormat(String s, Throwable e) {
        return new IllegalArgumentException("Invalid format: " + s, e);
    }

    private static IllegalArgumentException unknownOpcode(String line) {
        return new IllegalArgumentException("Unknown opcode: " + line);
    }
}
