package com.antoniskalou.chip8;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScreenTest {
    private Screen screen;
    private Memory memory;

    @BeforeEach
    void setUp() {
        screen = new Screen();
        memory = new Memory();
    }

    @Test
    void initializedWithZeroedBuffer() {
        for (int i = 0; i < screen.size(); i++) {
            assertFalse(screen.pixelAt(i));
        }
    }

    @Test
    void clearZeroesBuffer() {
        var buf = new byte[Memory.RAM_SIZE];
        Arrays.fill(buf, (byte) 0xFF);
        memory.load(buf, 0);

        var fflag = screen.draw(memory, 0, 0, 0, 1);
        assertFalse(fflag);

        assertTrue(screen.pixelAt(0));
        screen.clear();
        assertFalse(screen.pixelAt(0));
    }

    @Test
    void drawPixelWhenSpriteBitIsSet() {
        memory.writeU8(0, 0b1000_0000);
        boolean collision = screen.draw(memory, 0, 0, 0, 1);
        assertFalse(collision);
        assertTrue(screen.pixelAt(0));
    }

    @Test
    void drawPixelWhenSpriteBitNotSet() {
        memory.writeU8(0, 0b0000_0000);
        boolean collision = screen.draw(memory, 0, 0, 0, 1);
        assertFalse(collision);
        assertFalse(screen.pixelAt(0));
    }

    @Test
    void drawPixelsFromLeftToRight() {
        memory.writeU8(0, 0b1010_0101);

        screen.draw(memory, 0, 0, 0, 1);

        assertTrue(screen.pixelAt(0, 0));
        assertFalse(screen.pixelAt(1, 0));
        assertTrue(screen.pixelAt(2, 0));
        assertFalse(screen.pixelAt(3, 0));
        assertFalse(screen.pixelAt(4, 0));
        assertTrue(screen.pixelAt(5, 0));
        assertFalse(screen.pixelAt(6, 0));
        assertTrue(screen.pixelAt(7, 0));
    }

    @Test
    void drawXorsPixelsWhenDrawingSameSpriteTwice() {
        memory.writeU8(0, 0b1111_0000);

        screen.draw(memory, 0, 0, 0, 1);

        boolean collision = screen.draw(memory, 0, 0, 0, 1);
        assertTrue(collision);

        for (int x = 0; x < 4; x++) {
            assertFalse(screen.pixelAt(x, 0));
        }
    }
}