package com.antoniskalou.chip8;

import java.util.OptionalInt;

public final class KeyWait {
    private State state = State.IDLE;
    private int key = -1;

    public void start() {
        state = State.WAITING_FOR_PRESS;
    }

    public boolean isWaiting() {
        return state != State.IDLE;
    }

    public OptionalInt onKeyEvent(int key, boolean pressed) {
        if (state == State.WAITING_FOR_PRESS && pressed) {
            this.key = key;
            state = State.WAITING_FOR_RELEASE;
            return OptionalInt.of(key);
        }

        if (state == State.WAITING_FOR_RELEASE && this.key == key && !pressed) {
            this.key = -1;
            state = State.IDLE;
        }

        return OptionalInt.empty();
    }

    private enum State {
        IDLE,
        WAITING_FOR_PRESS,
        WAITING_FOR_RELEASE,
    }
}
