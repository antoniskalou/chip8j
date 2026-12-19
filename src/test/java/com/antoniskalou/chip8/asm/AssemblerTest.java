package com.antoniskalou.chip8.asm;

import com.antoniskalou.chip8.Bytes;
import com.antoniskalou.chip8.vm.cpu.Instruction;
import com.antoniskalou.chip8.vm.cpu.Operation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static com.antoniskalou.chip8.asm.AssemblerUtil.assemble;
import static com.antoniskalou.chip8.asm.AssemblerUtil.writeSourceFile;
import static org.junit.jupiter.api.Assertions.*;

class AssemblerTest {
    @TempDir
    Path tempDir;

    private static void assertHexEquals(int expected, int actual, String message) {
        assertEquals(
                expected,
                actual,
                () -> "%s (expected=0x%04X, actual=0x%04X)"
                        .formatted(message, expected, actual)
        );
    }

    @Test
    void allOpcodes() throws IOException {
        for (var test : Opcodes.CASES) {
            var bytes = assemble(tempDir, test.assembly());
            int opcode = Bytes.pack(bytes);
            assertHexEquals(test.opcode(), opcode, test.toString());
        }
    }

    @Test
    void hexForVRegister() throws IOException {
        var bytes = assemble(tempDir, "ld vf 1");
        int opcode = Bytes.pack(bytes);
        assertHexEquals(
                Instruction.xnn(Operation.SET, 15, 1).opcode(),
                opcode,
                "ld vf 1"
        );

        // invalid format
        assertThrows(AssemblyException.class, () -> assemble(tempDir, "ld vff 1"));
    }

    @Test
    void vRegisterParsesDecimalFirst() throws IOException {
        var bytes = assemble(tempDir, "ld v15 1");
        int opcode = Bytes.pack(bytes);
        assertHexEquals(
                Instruction.xnn(Operation.SET, 15, 1).opcode(),
                opcode,
                "ld v15 1"
        );
    }

    @Test
    void simpleProgram() {
        String program = """
                .define N_ROWS 5
                .define POS_X 10
                .define POS_Y 10
                
                main:
                    cls ; clear screen
                    ld v0 POS_X
                    ld v1 POS_Y
                    ld i sprite
                
                    jp start
                
                ; demonstrate "jumping over" a data block
                sprite:
                    .bytes 0xF0 0x90 0x90 0x90 0xF0
                
                start:
                    draw v0 v1 N_ROWS
                    ; infinite loop
                    jp start
                """;

        assertDoesNotThrow(() -> {
            assemble(tempDir, program);
        });
    }

    @Test
    void inlineLabels() throws IOException {
        var program = assemble(tempDir, "loop: jp loop");
        // 0x200 is the starting address
        assertArrayEquals(new byte[]{0x12, 0x00}, program);
    }

    @Test
    void indentedLabels() throws IOException {
        var program = assemble(tempDir, """
                loop:
                    jp loop""");
        assertArrayEquals(new byte[]{0x12, 0x00}, program);
    }

    @Test
    void bytesDirectiveWithMultipleValues() throws IOException {
        var program = assemble(tempDir, ".bytes 0x1f 0x2F 1");
        assertArrayEquals(new byte[]{0x1F, 0x2F, 1}, program);
    }

    @Test
    void bytesDirectiveWithSingleValue() throws IOException {
        var program = assemble(tempDir, ".bytes 0x1f");
        assertArrayEquals(new byte[]{0x1F}, program);
    }

    @Test
    void bytesDirectiveWithLabel() throws IOException {
        var program = assemble(tempDir, """
                sprite:
                    .bytes 0x1f 0x2F
                    .bytes 1""");
        assertArrayEquals(new byte[]{0x1F, 0x2F, 1}, program);
    }

    @Test
    void bytesDirectiveWithMissingBytes() {
        var e = assertThrows(AssemblyException.class, () -> assemble(tempDir, ".bytes"));
        assertEquals(1, e.lineNumber());
        assertEquals(".bytes", e.sourceLine());
        assertTrue(e.getMessage().contains(".bytes requires at least one value"));
    }

    @Test
    void bytesDirectiveWithInvalidValueFormat() {
        var tests = new String[]{
                // too large
                "0x100",
                "0x1000",
                "256",
                // invalid format
                "-10",
                "0b1000",
                "0xLOL",
                "\"a string\"",
                "bareword",
        };

        for (var input : tests) {
            var line = ".bytes " + input;
            var e = assertThrows(AssemblyException.class, () -> assemble(tempDir, line), input);
            assertEquals(1, e.lineNumber());
            assertEquals(line, e.sourceLine());
        }
    }

    @Test
    void constants() throws IOException {
        var program = assemble(tempDir, """
                .define N 10
                .bytes N""");
        assertArrayEquals(new byte[]{10}, program);
    }

    @Test
    void nonNumericConstant() {
        var tests = new String[]{
                "label",
                ".bytes 0x00",
                "\"a string\"",
        };

        for (var input : tests) {
            assertThrows(
                    AssemblyException.class,
                    () -> assemble(tempDir, ".define " + input),
                    input
            );
        }
    }

    @Test
    void includeDirectiveIncludesFile() throws IOException {
        var includePath =
                AssemblerUtil.writeSourceFile(tempDir, "include-", ".define CONSTANT 10");

        var program = assemble(tempDir, """
                .include %s
                .bytes CONSTANT"""
                .formatted(includePath)
        );

        assertArrayEquals(new byte[]{10}, program);
    }

    @Test
    void includeDirectiveFailsIfFileMissing() throws IOException {
        var mainPath = writeSourceFile(tempDir, "main-", ".include doesnt-exist.txt");
        var e = assertThrows(AssemblyException.class, () -> Assembler.assemble(mainPath));
        assertEquals(1, e.lineNumber());
        assertEquals(".include doesnt-exist.txt", e.sourceLine());
        assertEquals(mainPath, e.sourcePath());
    }

    @Test
    void includeDirectiveErrorInInclude() throws IOException {
        var includePath = writeSourceFile(tempDir, "include-", ".bytes 0xFFFFFF");
        var e = assertThrows(AssemblyException.class, () ->
                assemble(tempDir, ".include " + includePath));

        assertEquals(1, e.lineNumber());
        assertEquals(".bytes 0xFFFFFF", e.sourceLine());
        assertEquals(includePath, e.sourcePath());
    }

    @Test
    void includeDirectiveWithInvalidFormat() throws IOException {
        var mainPath = writeSourceFile(tempDir, "main-", ".include");
        var e = assertThrows(AssemblyException.class, () -> Assembler.assemble(mainPath));

        assertEquals(1, e.lineNumber());
        assertEquals(".include", e.sourceLine());
        assertEquals(mainPath, e.sourcePath());
    }

    @Test
    void includeDirectiveWithIncludeDirs() throws IOException {
        var includeDir = tempDir.resolve("include");
        Files.createDirectory(includeDir);

        var includePath = writeSourceFile(
                includeDir,
                "include-",
                ".define N 10"
        );

        // use the plain filename, should work as the dir is included
        var mainPath = writeSourceFile(tempDir, "main-", """
                .include %s
                .bytes N""".formatted(includePath.getFileName()));

        var program = Assembler.assemble(mainPath, List.of(includeDir));
        assertArrayEquals(new byte[]{10}, program);
    }

    @Test
    void includeDirectiveWithIncludeDirsIgnoresCurrentDir() throws IOException {
        var includeDir = tempDir.resolve("include");
        Files.createDirectory(includeDir);

        // note how the source file is in the current dir, not in the include dir
        var includeFile = writeSourceFile(tempDir, "include-", ".define N 10");
        var mainPath = writeSourceFile(
                tempDir,
                "main-",
                ".include " + includeFile.getFileName()
        );

        // can't find it, . is not in the search as we gave explicit search dirs
        var e = assertThrows(AssemblyException.class, () ->
                Assembler.assemble(mainPath, List.of(includeDir)));
        assertInstanceOf(IOException.class, e.getCause());
    }
}