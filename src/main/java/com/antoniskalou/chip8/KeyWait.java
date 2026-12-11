package com.antoniskalou.chip8;

import java.util.function.IntConsumer;

public final class KeyWait {
    private State state = State.IDLE;
    private int key = -1;

    private IntConsumer onKeyCaptured;

    public void start(IntConsumer onKeyCaptured) {
        this.onKeyCaptured = onKeyCaptured;
        state = State.WAITING_FOR_PRESS;
    }

    public boolean isWaiting() {
        return state != State.IDLE;
    }

    public void onKeyEvent(int key, boolean pressed) {
        if (state == State.WAITING_FOR_PRESS && pressed) {
            this.key = key;
            state = State.WAITING_FOR_RELEASE;
            onKeyCaptured.accept(key);
            return;
        }

        if (state == State.WAITING_FOR_RELEASE && this.key == key && !pressed) {
            state = State.IDLE;
            this.key = -1;
            this.onKeyCaptured = null;
        }
    }

    private enum State {
        IDLE,
        WAITING_FOR_PRESS,
        WAITING_FOR_RELEASE,
    }
}
