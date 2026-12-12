package com.antoniskalou.chip8;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;

class ScreenTest {
    @Test
    public void testInitializedWithZeroedBuffer() {
        var screen = new Screen();
        for (int i = 0; i < screen.size(); i++) {
            assertFalse(screen.pixelAt(i));
        }
    }
}