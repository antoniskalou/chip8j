package com.antoniskalou.chip8.vm.cpu;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DisplayWaitTest {
    private static final Instruction instruction = Instruction.of(Operation.CLEAR);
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
        assertNull(displayWait.resume());
    }

    @Test
    void displayRefreshAllowsAcquiring() {
        displayWait.displayRefresh();
        assertTrue(displayWait.tryAcquire());
    }

    @Test
    void displayRefreshAloneDoesntResume() {
        displayWait.displayRefresh();
        assertNull(displayWait.resume());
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
        displayWait.waitFor(instruction);
        assertTrue(displayWait.isWaiting());
    }

    @Test
    void resumeReturnsInstructionWhenWaitingAndDrawPending() {
        displayWait.displayRefresh();
        displayWait.waitFor(instruction);

        var resumedInst = displayWait.resume();
        assertSame(instruction, resumedInst);
    }

    @Test
    void resumeReturnsEmptyWhenWaitingButNoDrawPending() {
        displayWait.waitFor(instruction);
        assertNull(displayWait.resume());
    }
}