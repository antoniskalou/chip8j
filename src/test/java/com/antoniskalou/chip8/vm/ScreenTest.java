package com.antoniskalou.chip8.vm;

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

    @Test
    void drawReturnsTrueWhenAnyPixelCollides() {
        memory.writeU8(0, 0b1100_0000);

        screen.draw(memory, 0, 0, 0, 1);

        memory.writeU8(1, 0b0100_0000);

        assertTrue(screen.draw(memory, 1, 0, 0, 1));
        assertTrue(screen.pixelAt(0, 0));
        assertFalse(screen.pixelAt(1, 0));
    }

    @Test
    void drawReturnsFalseWhenNoPixelsCollide() {
        memory.writeU8(0, 0b1000_0000);
        memory.writeU8(1, 0b0100_0000);

        screen.draw(memory, 0, 0, 0, 1);
        assertFalse(screen.draw(memory, 1, 1, 0, 1));
    }

    @Test
    void drawDoesNotDrawPixelsOutsideRightBoundary() {
        memory.writeU8(0, 0b1111_1111);
        screen.draw(memory, 0, Screen.WIDTH - 4, 0, 1);
        for (int x = Screen.WIDTH - 4; x < Screen.WIDTH; x++) {
            assertTrue(screen.pixelAt(x, 0));
        }
    }

    @Test
    void drawDoesNotDrawPixelsOutsideBottomBoundary() {
        memory.writeU8(0, 0b1111_1111);
        memory.writeU8(1, 0b1111_1111);

        screen.draw(memory, 0, 0, Screen.HEIGHT - 1, 2);

        for (int x = 0; x < 8; x++) {
            assertTrue(screen.pixelAt(x, Screen.HEIGHT - 1));
        }
    }

    @Test
    void drawWrapsInitialXCoordinate() {
        memory.writeU8(0, 0b1000_0000);
        screen.draw(memory, 0, Screen.WIDTH, 0, 1);
        assertTrue(screen.pixelAt(0, 0));
    }

    @Test
    void drawWrapsInitialYCoordinate() {
        memory.writeU8(0, 0b1000_0000);
        screen.draw(memory, 0, 0, Screen.HEIGHT, 1);
        assertTrue(screen.pixelAt(0, 0));
    }

    @Test
    void drawMultipleSpriteRows() {
        memory.writeU8(0, 0b1000_0000);
        memory.writeU8(1, 0b0100_0000);
        memory.writeU8(2, 0b0010_0000);

        assertFalse(screen.draw(memory, 0, 0, 0, 3));

        assertTrue(screen.pixelAt(0, 0));
        assertTrue(screen.pixelAt(1, 1));
        assertTrue(screen.pixelAt(2, 2));
    }
}