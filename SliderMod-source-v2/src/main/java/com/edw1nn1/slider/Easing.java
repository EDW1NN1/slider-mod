package com.edw1nn1.slider;

public final class Easing {
    private Easing() {}

    public static float clamp01(float x) {
        return x < 0 ? 0 : (x > 1 ? 1 : x);
    }

    public static float inOutCubic(float x) {
        x = clamp01(x);
        return x < 0.5f ? 4 * x * x * x : 1 - (float) Math.pow(-2 * x + 2, 3) / 2;
    }

    public static float outCubic(float x) {
        x = clamp01(x);
        return 1 - (float) Math.pow(1 - x, 3);
    }

    /** С небольшим «перелётом» — даёт пружинистость. */
    public static float outBack(float x) {
        x = clamp01(x);
        float c1 = 1.70158f, c3 = c1 + 1;
        return 1 + c3 * (float) Math.pow(x - 1, 3) + c1 * (float) Math.pow(x - 1, 2);
    }
}
