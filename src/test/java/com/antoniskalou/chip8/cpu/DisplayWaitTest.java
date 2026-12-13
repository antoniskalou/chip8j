package com.antoniskalou.chip8.cpu;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DisplayWaitTest {
    private DisplayWait displayWait;

    @BeforeEach
    void setUp() {
        displayWait = new DisplayWait();
    }

    @Test
    void defaultsToNotWaiting() {
        assertFalse(displayWait.isWaiting());
    }

    @Test
    void defaultsToNotBeingAcquirable() {
        assertFalse(displayWait.tryAcquire());
    }

    @Test
    void defaultsToNotBeingResumed() {
        assertTrue(displayWait.resume().isEmpty());
    }

    @Test
    void displayRefreshAllowsAcquiring() {
        displayWait.displayRefresh();
        assertTrue(displayWait.tryAcquire());
    }

    @Test
    void displayRefreshAloneDoesntResume() {
        displayWait.displayRefresh();
        assertFalse(displayWait.resume().isPresent());
    }

    @Test
    void tryAcquireWithNoRefresh() {
        assertFalse(displayWait.tryAcquire());
    }

    @Test
    void tryAcquireTwiceFails() {
        displayWait.displayRefresh();
        assertTrue(displayWait.tryAcquire());
        assertFalse(displayWait.tryAcquire());
    }

    @Test
    void waitForStartsWaiting() {
        displayWait.waitFor(new Instruction(0));
        assertTrue(displayWait.isWaiting());
    }

    @Test
    void resumeReturnsInstructionWhenWaitingAndDrawPending() {
        var inst = new Instruction(0);
        displayWait.displayRefresh();
        displayWait.waitFor(inst);

        var resumedInst = displayWait.resume();
        assertTrue(resumedInst.isPresent());
        assertSame(inst, resumedInst.get());
    }

    @Test
    void resumeReturnsEmptyWhenWaitingButNoDrawPending() {
        displayWait.waitFor(new Instruction(0));
        assertTrue(displayWait.resume().isEmpty());
    }
}