package com.antoniskalou.chip8.asm;

import com.antoniskalou.chip8.cpu.Instruction;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static com.antoniskalou.chip8.cpu.Operation.*;

public class Assembler {
    private Assembler() {
    }

    public static byte[] assemble(String source) {
        var bytes = new ByteArrayOutputStream();

        for (var line : parseLines(source)) {
            var parts = opcodeParts(line);
            if (parts.length == 0) {
                continue;
            }

            // TODO: allow use of labels for JUMP and such
            var inst = switch (parts[0].toUpperCase()) {
                case "CLS" -> new Instruction(CLEAR);
                case "RET" -> new Instruction(RETURN);
                case "JP" -> new Instruction(JUMP, nnnOperand(parts[1]));
                case "JPV0" -> new Instruction(JUMP_V0, nnnOperand(parts[1]));
                case "CALL" -> new Instruction(CALL, nnnOperand(parts[1]));
                case "SETI" -> new Instruction(SET_INDEX, nnnOperand(parts[1]));
                default -> throw new IllegalArgumentException("Unknown opcode: " + line);
            };

            var opcode = inst.operation.toOpcode() | inst.n;
            // preserve endianness
            bytes.write((opcode >>> 8) & 0xFF);
            bytes.write(opcode & 0xFF);
        }

        return bytes.toByteArray();
    }

    public static byte[] assemble(Path path) throws IOException {
        return assemble(Files.readString(path));
    }

    private static int nnnOperand(String s) {
        return Integer.decode(s);
    }

    private static String[] opcodeParts(String s) {
        var parts = s.split("\\s+");
        if (parts.length > 2) {
            throw new IllegalArgumentException("Invalid opcode format: " + s);
        }
        return parts;
    }

    private static List<String> parseLines(String s) {
        return s.lines()
                .map(line -> line.replaceAll("//.*$", "").trim())
                .toList();
    }
}
