package com.edw1nn1.slider.client;

import com.edw1nn1.slider.Easing;
import com.edw1nn1.slider.SliderConfig;
import com.edw1nn1.slider.net.SlideC2S;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Свой слайд: движение, повороты на A/D, фрилук-камера.
 * Время в тиках (20 в секунду) + partialTick для плавности.
 */
public final class SlideController {
    private SlideController() {}

    /** Камера прилетает к персонажу. */
    public static final float CAM_IN_END = 12f;

    // ---------- Скорость ----------
    // Своей скорости у слайда нет: мод держит за игрока «вперёд + бег»,
    // и персонаж едет по обычной физике бега (~5.6 блоков/сек).
    // Поэтому скорость, голод и всё, что видит сервер, — как при обычном беге.
    /** Бег в ванилле невозможен при еде ≤ 3 окорочков — слайд тоже. */
    private static final int MIN_FOOD = 6;

    // ---------- Повороты ----------
    private static final float MAX_TURN_PER_TICK = 4.5f; // 90°/сек
    private static final float TURN_SMOOTHING = 0.2f;

    // ---------- Камера ----------
    private static final float CAM_YAW_OFFSET = 145f;
    private static final float CAM_PITCH = 14f;
    private static final float CAM_DRIFT_PER_TICK = 0.9f;
    private static final float CAM_DISTANCE = 3.3f;

    private static boolean active;
    private static int tick;
    private static SlideTimeline timeline = new SlideTimeline();

    private static float slideYaw, prevSlideYaw;
    private static float turnRate;
    private static boolean steerLeft, steerRight;
    /** Накопленный облёт камеры (только если включена функция облёта). */
    private static float drift, prevDrift;

    private static CameraType previousCamera = CameraType.FIRST_PERSON;
    private static float mouseYaw;
    private static float mousePitch;

    public static boolean isActive() {
        return active;
    }

    public static SlideTimeline timeline() {
        return timeline;
    }

    public static boolean isSliderEntity(Entity e) {
        return active && e == Minecraft.getInstance().player;
    }

    /** Пока кнопка зажата — персонаж «бежит» вперёд; после отпускания — тормозит по ванильному трению. */
    public static boolean isMoving() {
        return active && !timeline.released();
    }

    /** Из KeyboardInput: какие клавиши A/D зажаты. */
    public static void setSteer(boolean left, boolean right) {
        steerLeft = left;
        steerRight = right;
    }

    private static void send(byte action) {
        try {
            if (ClientPlayNetworking.canSend(SlideC2S.TYPE)) {
                ClientPlayNetworking.send(new SlideC2S(action, slideYaw));
            }
        } catch (RuntimeException ignored) {
            // нет соединения — просто не отправляем
        }
    }

    // ---------- Старт ----------
    public static void tryStart(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || active || mc.level == null) return;
        if (!p.onGround() || p.isPassenger() || p.isInWater() || p.isSwimming()
                || p.getAbilities().flying || p.isSpectator() || p.isFallFlying()) return;

        if (!p.getAbilities().mayfly && p.getFoodData().getFoodLevel() <= MIN_FOOD) return;

        active = true;
        tick = 0;
        timeline = new SlideTimeline();
        slideYaw = prevSlideYaw = p.getYRot();
        turnRate = 0;
        steerLeft = steerRight = false;
        drift = prevDrift = 0;
        mouseYaw = 0;
        mousePitch = 0;
        previousCamera = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        SlideEffects.dropSound(mc.level, p);
        send(SlideC2S.START);
        SlideSync.broadcast(mc);
    }

    private static Vec3 direction() {
        float rad = slideYaw * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(rad), 0, Mth.cos(rad));
    }

    // ---------- Каждый тик (до тика игрока) ----------
    public static void onClientTick(Minecraft mc, boolean keyHeld) {
        if (!active) return;
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            stop(mc);
            return;
        }
        // отпустили кнопку, упёрлись в стену или попали в воду — тормозим
        if (!timeline.released() && tick >= SlideTimeline.MIN_TICKS
                && (!keyHeld || p.horizontalCollision || p.isInWater())) {
            timeline.release(tick);
            send(SlideC2S.RELEASE);
            SlideSync.broadcast(mc);
        }

        // ---- плавные повороты на A/D (пока едем)
        prevSlideYaw = slideYaw;
        float steer = (steerRight ? 1f : 0f) - (steerLeft ? 1f : 0f);
        if (tick >= timeline.brakeEnd()) steer = 0f;
        turnRate += (steer * MAX_TURN_PER_TICK - turnRate) * TURN_SMOOTHING;
        slideYaw += turnRate;

        // ---- облёт камеры — отдельная функция
        prevDrift = drift;
        if (SliderConfig.get().cameraAutoRotate) drift += CAM_DRIFT_PER_TICK;

        // ---- бег вместо ходьбы, пока едем (сам ввод подменяется в KeyboardInputMixin)
        if (isMoving()) {
            if (!p.isSprinting()) p.setSprinting(true);
        } else if (p.isSprinting()) {
            p.setSprinting(false);
        }

        // ---- пыль и звук по реальной скорости
        Vec3 dm = p.getDeltaMovement();
        double speed = Math.sqrt(dm.x * dm.x + dm.z * dm.z);
        SlideEffects.slideTick(mc.level, p, direction(), speed, tick);

        tick++;
        if (tick >= timeline.camOutEnd()) stop(mc);
    }

    /**
     * После тика игрока поворачиваем его в сторону слайда.
     * Делаем это в конце тика, чтобы поворот модели плавно интерполировался между кадрами.
     */
    public static void onClientTickEnd(Minecraft mc) {
        if (!active || mc.player == null) return;
        mc.player.setYRot(slideYaw);
        mc.player.yHeadRot = slideYaw;
    }

    /** Сброс при выходе из мира. */
    public static void reset(Minecraft mc) {
        if (active) stop(mc);
    }

    private static void stop(Minecraft mc) {
        boolean wasMoving = isMoving();
        if (wasMoving) send(SlideC2S.RELEASE);
        active = false;
        tick = 0;
        if (wasMoving) SlideSync.broadcast(mc);
        if (mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK) {
            mc.options.setCameraType(previousCamera);
        }
    }

    // ---------- Время для рендера ----------
    public static float time() {
        return Math.min(tick + RemoteSlides.partial(), timeline.camOutEnd());
    }

    // ---------- Фрилук ----------
    public static void addMouse(double dx, double dy) {
        mouseYaw += (float) dx * 0.15f;
        mousePitch = Mth.clamp(mousePitch + (float) dy * 0.15f, -60f, 60f);
    }

    public static float cameraBlend(float t) {
        if (t < CAM_IN_END) return Easing.inOutCubic(t / CAM_IN_END);
        if (t < timeline.camOutStart()) return 1f;
        return 1f - Easing.inOutCubic(Math.min(1f, (t - timeline.camOutStart()) / SlideTimeline.CAM_OUT_TICKS));
    }

    public static float cameraYaw(float vanillaYaw) {
        float partial = RemoteSlides.partial();
        float k = cameraBlend(time());
        float base = Mth.rotLerp(partial, prevSlideYaw, slideYaw);
        float target = base + CAM_YAW_OFFSET + Mth.lerp(partial, prevDrift, drift) + mouseYaw;
        return vanillaYaw + Mth.wrapDegrees(target - vanillaYaw) * k;
    }

    public static float cameraPitch(float vanillaPitch) {
        float k = cameraBlend(time());
        float target = Mth.clamp(CAM_PITCH + mousePitch, -80f, 80f);
        return Mth.lerp(k, vanillaPitch, target);
    }

    public static float cameraDistance(float vanillaDistance) {
        float k = cameraBlend(time());
        float rest = previousCamera.isFirstPerson() ? 0.15f : vanillaDistance;
        return Mth.lerp(k, rest, CAM_DISTANCE);
    }
}
