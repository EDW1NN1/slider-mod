package com.edw1nn1.slider.client;

/**
 * Фазы одного слайда. Используется и для своего слайда, и для чужих (по сети),
 * поэтому анимация у всех одинаковая.
 */
public final class SlideTimeline {
    /** Падение на колени. */
    public static final float DROP_END = 5f;
    /** Минимальная длина слайда, даже если кнопку просто тапнули. */
    public static final int MIN_TICKS = 8;
    /** Торможение после отпускания кнопки. */
    public static final int BRAKE_TICKS = 8;
    public static final float RISE_TICKS = 12f;
    public static final float CAM_OUT_TICKS = 15f;
    private static final float NEVER = 1.0e9f;

    /** Тик, когда отпустили кнопку; -1 — пока держат. */
    private int releaseTick = -1;

    public void release(int tick) {
        if (releaseTick < 0) releaseTick = Math.max(tick, MIN_TICKS);
    }

    public boolean released() {
        return releaseTick >= 0;
    }

    public int releaseTick() {
        return releaseTick;
    }

    public float brakeEnd() {
        return released() ? releaseTick + BRAKE_TICKS : NEVER;
    }

    public float riseStart() {
        return released() ? brakeEnd() + 2f : NEVER;
    }

    public float riseEnd() {
        return released() ? riseStart() + RISE_TICKS : NEVER;
    }

    public float camOutStart() {
        return released() ? riseEnd() - 4f : NEVER;
    }

    public float camOutEnd() {
        return released() ? camOutStart() + CAM_OUT_TICKS : NEVER;
    }
}
