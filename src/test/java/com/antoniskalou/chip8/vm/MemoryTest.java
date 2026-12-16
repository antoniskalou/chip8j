package com.antoniskalou.chip8.vm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class MemoryTest {
    private Memory memory;

    @BeforeEach
    void setUp() {
        memory = new Memory();
    }

    @Test
    void testInitializedWithZeroedMemory() {
        for (int i = 0; i < memory.size(); i++) {
            assertEquals(0, memory.readU8(i));
        }
    }

    @Nested
    class Load {
        @Test
        void testFillMemory() {
            var buf = new byte[memory.size()];
            Arrays.fill(buf, (byte) 0xFF);
            memory.load(buf, 0);

            for (int i = 0; i < memory.size(); i++) {
                assertEquals(0xFF, memory.readU8(i));
            }
        }

        @Test
        void testTooLargeArray() {
            var buf = new byte[1];
            assertThrows(IllegalArgumentException.class, () -> {
                memory.load(buf, memory.size());
            });
        }

        @Test
        void testPastValidMemory() {
            final int halfRam = memory.size() / 2;

            var buf = new byte[halfRam];
            assertDoesNotThrow(() -> memory.load(buf, halfRam));
            assertThrows(IllegalArgumentException.class, () -> {
                memory.load(buf, halfRam + 1);
            });
        }

        @Test
        void testNegativePos() {
            var buf = new byte[1];
            assertThrows(IllegalArgumentException.class, () -> {
                memory.load(buf, -1);
            });
        }
    }

    @Nested
    class ReadWriteU8 {
        @Test
        void testRoundTrip() {
            memory.writeU8(0, 0xFF);
            assertEquals(0xFF, memory.readU8(0));
        }

        @Test
        void testWriteDoesntTouchNearbyMemory() {
            memory.writeU8(0, 0xFF);
            assertEquals(0, memory.readU8(1));
        }

        @Test
        void testWritePastValidMemory() {
            assertThrows(IllegalArgumentException.class, () -> {
                memory.writeU8(memory.size(), 0xFF);
            });
        }

        @Test
        void testWriteValueLargerThan8Bits() {
            assertThrows(IllegalArgumentException.class, () -> {
                memory.writeU8(0, 0xFF + 1);
            });
        }

        @Test
        void testReadPastValidMemory() {
            assertThrows(IllegalArgumentException.class, () -> {
                memory.readU8(memory.size());
            });
        }
    }

    @Nested
    class ReadWriteU16 {
        @Test
        void testRoundTrip() {
            memory.writeU16(0, 0xDEAD);
            assertEquals(0xDEAD, memory.readU16(0));
        }

        @Test
        void testBigEndian() {
            memory.writeU16(0, 0xDEAD);
            assertEquals(0xDE, memory.readU8(0));
            assertEquals(0xAD, memory.readU8(1));
        }

        @Test
        void testWriteDoesntTouchNearbyMemory() {
            memory.writeU16(0, 0xDEAD);
            assertEquals(0, memory.readU16(2));
        }

        @Test
        void testWritePastValidMemory() {
            assertThrows(IllegalArgumentException.class, () -> {
                memory.writeU16(memory.size() - 1, 0xDEAD);
            });
        }

        @Test
        void testWriteValueLargerThan16Bits() {
            assertThrows(IllegalArgumentException.class, () -> {
                memory.writeU16(0, 0xFFFF + 1);
            });
        }

        @Test
        void testReadPastValidMemory() {
            assertThrows(IllegalArgumentException.class, () -> {
                memory.readU16(memory.size());
            });
        }
    }
}