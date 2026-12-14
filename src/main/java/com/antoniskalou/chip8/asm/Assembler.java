package com.antoniskalou.chip8.asm;

import com.antoniskalou.chip8.cpu.Instruction;
import com.antoniskalou.chip8.cpu.Operation;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.regex.Pattern;

import static com.antoniskalou.chip8.cpu.Operation.*;

public class Assembler {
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

        return switch (parts[0].toLowerCase()) {
            case "cls" -> Instruction.of(CLEAR);
            case "ret" -> Instruction.of(RETURN);
            case "jp" -> Instruction.nnn(JUMP, immediate(parts[1]));
            case "call" -> Instruction.nnn(CALL, immediate(parts[1]));
            case "se" -> pickInstruction(parts, SKIP_IF_VX_VY_EQ, SKIP_IF_EQ);
            case "sne" -> pickInstruction(parts, SKIP_IF_VX_VY_NE, SKIP_IF_NE);
            case "ld" -> pickInstruction(parts, SET_VX_TO_VY, SET);
            case "add" -> pickInstruction(parts, ADD_VX_TO_VY, ADD);
            case "sub" -> xyInstruction(parts, SUBTRACT_VY_FROM_VX);
            case "subn" -> xyInstruction(parts, SUBTRACT_VX_FROM_VY);
            case "or" -> xyInstruction(parts, BINARY_OR);
            case "and" -> xyInstruction(parts, BINARY_AND);
            case "xor" -> xyInstruction(parts, BINARY_XOR);
            case "shr" -> Instruction.x(SHIFT_RIGHT, register(parts[1]));
            case "shl" -> Instruction.x(SHIFT_LEFT, register(parts[1]));
            default -> throw unknownOpcode(line);
        };
    }

    private static Instruction pickInstruction(String[] parts, Operation xyOp, Operation nnOp) {
        int x = register(parts[1]);
        if (parts[2].startsWith("v[")) {
            int y = register(parts[2]);
            return Instruction.xy(xyOp, x, y);
        }

        int nn = immediate(parts[2]);
        return Instruction.xnn(nnOp, x, nn);
    }

    private static Instruction xyInstruction(String[] parts, Operation op) {
        return Instruction.xy(op, register(parts[1]), register(parts[2]));
    }

    private static int register(String part) {
        var matcher = Pattern.compile("v\\[(.+)]").matcher(part);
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
