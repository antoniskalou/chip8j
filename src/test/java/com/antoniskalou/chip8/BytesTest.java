package com.antoniskalou.chip8;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BytesTest {
    @Test
    void pack4Bytes() {
        int packed = Bytes.pack(0xDE, 0xAD, 0xBE, 0xEF);
        assertEquals(0xDEADBEEF, packed);
    }

    @Test
    void packTooManyBytes() {
        assertThrows(IllegalArgumentException.class, () ->
                Bytes.pack(0xAA, 0xBB, 0xCC, 0xDD, 0xEE));
    }

    @Test
    void packNoBytes() {
        assertThrows(IllegalArgumentException.class, Bytes::pack);
    }

    @Test
    void requireUnsignedValidValues() {
        int[][] tests = {
                {0, 1},
                {1, 1},
                {15, 4},
                {255, 8},
                {4095, 12},
                {65535, 16},
        };

        for (var test : tests) {
            assertDoesNotThrow(
                    () -> Bytes.requireUnsigned(test[0], test[1]),
                    () -> "%d (%d bits)".formatted(test[0], test[1])
            );
        }
    }

    @Test
    void requireUnsignedInvalidValues() {
        int[][] tests = {
                {2, 1},
                {16, 4},
                {256, 8},
                {4096, 12},
                {65536, 16},
                {-1, 32},
                {1, 0},
        };

        for (var test : tests) {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> Bytes.requireUnsigned(test[0], test[1]),
                    () -> "%d (%d bits)".formatted(test[0], test[1])
            );
        }
    }
}