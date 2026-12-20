package com.antoniskalou.chip8.vm.cpu;

import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * Encapsulates the logic for the Chip8 drawing "quick".
 */
final class DisplayWait {
    private boolean drawPermit;
    private @Nullable Instruction pendingDraw;

    /**
     * Called once per display refresh.
     */
    public void displayRefresh() {
        drawPermit = true;
    }


    /**
     * Attempts to acquire permission to draw.
     *
     * @return true if drawing may proceed immediately.
     */
    public boolean tryAcquire() {
        if (!drawPermit) {
            return false;
        }
        drawPermit = false;
        return true;
    }

    public void waitFor(Instruction inst) {
        pendingDraw = inst;
    }

    /**
     * Attempt to resume drawing, returning Optional.empty if no draw is pending
     * or not permitted.
     */
    public Optional<Instruction> resume() {
        if (pendingDraw == null || !tryAcquire()) {
            return Optional.empty();
        }

        var inst = pendingDraw;
        pendingDraw = null;
        return Optional.of(inst);
    }

    /**
     * Returns true if there is a pending draw.
     */
    public boolean isWaiting() {
        return pendingDraw != null;
    }
}
