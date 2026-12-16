package com.antoniskalou.chip8.vm.cpu;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class KeyWaitTest {
    private KeyWait keyWait;

    @BeforeEach
    void setUp() {
        keyWait = new KeyWait();
    }

    @Test
    void notWaitingByDefault() {
        assertFalse(keyWait.isWaiting());
    }

    @Test
    void startsWaitingOnStart() {
        keyWait.start((_) -> {
        });

        assertTrue(keyWait.isWaiting());
    }

    @Test
    void noEventReceivedOnStart() {
        var eventReceived = new AtomicBoolean(false);
        keyWait.start((_) -> eventReceived.set(true));
        assertFalse(eventReceived.get());
    }

    @Test
    void onKeyEventTriggersEventWhenPressed() {
        var keyReceived = new AtomicInteger(-1);
        keyWait.start(keyReceived::set);

        keyWait.onKeyEvent(1, true);
        assertEquals(1, keyReceived.get());
        assertTrue(keyWait.isWaiting());
    }

    @Test
    void onKeyEventIgnoresEventWhenNotPressed() {
        var eventReceived = new AtomicBoolean(false);
        keyWait.start(_ -> eventReceived.set(true));

        keyWait.onKeyEvent(1, false);
        assertFalse(eventReceived.get());
    }

    @Test
    void stopsWaitingWhenKeyPressIsReleased() {
        keyWait.start(_ -> {
        });
        keyWait.onKeyEvent(1, true);
        assertTrue(keyWait.isWaiting());
        keyWait.onKeyEvent(1, false);
        assertFalse(keyWait.isWaiting());
    }

    @Test
    void keyPressNotCapturedIfAlreadyReleased() {
        var eventReceived = new AtomicBoolean(false);
        keyWait.start(_ -> eventReceived.set(true));
        keyWait.onKeyEvent(1, true);

        // trigger full cycle, causing it to go back to not waiting
        keyWait.onKeyEvent(1, false);
        assertTrue(eventReceived.getAndSet(false));

        // should not trigger unless start is called
        keyWait.onKeyEvent(2, true);
        assertFalse(eventReceived.get());
        assertFalse(keyWait.isWaiting());

        keyWait.start(_ -> eventReceived.set(true));
        keyWait.onKeyEvent(2, true);
        assertTrue(eventReceived.get());
    }
}