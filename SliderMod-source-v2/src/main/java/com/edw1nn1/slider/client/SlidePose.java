package com.edw1nn1.slider.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.edw1nn1.slider.Easing;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;

/**
 * Поза во время слайда. Всё тело наклоняется назад вокруг таза (через PoseStack),
 * ноги лежат на земле позади, руки раскинуты.
 */
public final class SlidePose {
    private SlidePose() {}

    private static final float PI = (float) Math.PI;
    private static final float LEAN_DEG = 24f;
    private static final float DROP = 0.62f;
    private static final float HIP_Y = 0.75f;

    private static float riseProgress(SlideTimeline tl, float t) {
        float start = tl.riseStart();
        return Easing.clamp01((t - start) / (tl.riseEnd() - start));
    }

    public static float kneel(SlideTimeline tl, float t) {
        if (t < SlideTimeline.DROP_END) return Easing.outCubic(t / SlideTimeline.DROP_END);
        if (t < tl.riseStart()) return 1f;
        return 1f - Easing.inOutCubic(riseProgress(tl, t));
    }

    public static float leanDeg(SlideTimeline tl, float t) {
        if (t < SlideTimeline.DROP_END) return LEAN_DEG * Easing.outBack(t / SlideTimeline.DROP_END);
        if (t < tl.riseStart()) return LEAN_DEG + 2.5f * Mth.sin(t * 1.4f);
        float r = riseProgress(tl, t);
        return LEAN_DEG * (1f - Easing.inOutCubic(r)) - 20f * Mth.sin(PI * r);
    }

    /** Конец AvatarRenderer.setupRotations — двигаем всю модель. */
    public static void applyBody(AvatarRenderState state, PoseStack pose) {
        RemoteSlides.Active a = RemoteSlides.find(state.id);
        if (a == null) return;
        float t = a.time();
        float s = state.scale;
        float hip = HIP_Y * s;
        pose.translate(0f, -DROP * kneel(a.timeline(), t) * s, 0f);
        pose.translate(0f, hip, 0f);
        pose.rotateDegrees(Axis.XP, leanDeg(a.timeline(), t));
        pose.translate(0f, -hip, 0f);
    }

    /** Конец PlayerModel.setupAnim — руки, ноги, голова. */
    public static void applyModel(PlayerModel model, AvatarRenderState state) {
        RemoteSlides.Active a = RemoteSlides.find(state.id);
        if (a == null) return;
        SlideTimeline tl = a.timeline();
        float t = a.time();
        float k = kneel(tl, t);
        float r = riseProgress(tl, t);
        float lean = leanDeg(tl, t) * Mth.DEG_TO_RAD;
        float kneelLegAngle = PI / 2f + lean;

        // ноги: правая встаёт первой, как будто встаёт с одного колена
        boolean rising = t >= tl.riseStart();
        float rightW = !rising ? k : 1f - Easing.inOutCubic(Easing.clamp01(r * 1.5f));
        float leftW = !rising ? k : 1f - Easing.inOutCubic(Easing.clamp01(r * 1.5f - 0.5f));
        float stepForward = -0.55f * Mth.sin(PI * Easing.clamp01(r * 1.4f));

        model.rightLeg.xRot = Mth.lerp(rightW, model.rightLeg.xRot, kneelLegAngle) + stepForward;
        model.rightLeg.yRot = Mth.lerp(rightW, model.rightLeg.yRot, -0.16f);
        model.rightLeg.zRot = Mth.lerp(rightW, model.rightLeg.zRot, 0f);
        model.leftLeg.xRot = Mth.lerp(leftW, model.leftLeg.xRot, kneelLegAngle);
        model.leftLeg.yRot = Mth.lerp(leftW, model.leftLeg.yRot, 0.16f);
        model.leftLeg.zRot = Mth.lerp(leftW, model.leftLeg.zRot, 0f);

        // руки: левая вперёд кулаком, правая назад-в сторону
        float armW = t < SlideTimeline.DROP_END ? Easing.outBack(t / SlideTimeline.DROP_END) : k;
        float flutter = Mth.sin(t * 0.9f);
        model.leftArm.xRot = Mth.lerp(armW, model.leftArm.xRot, -1.45f + 0.08f * flutter);
        model.leftArm.yRot = Mth.lerp(armW, model.leftArm.yRot, 0.15f);
        model.leftArm.zRot = Mth.lerp(armW, model.leftArm.zRot, -0.25f);
        model.rightArm.xRot = Mth.lerp(armW, model.rightArm.xRot, 0.75f);
        model.rightArm.yRot = Mth.lerp(armW, model.rightArm.yRot, -0.2f);
        model.rightArm.zRot = Mth.lerp(armW, model.rightArm.zRot, 0.85f - 0.06f * flutter);

        // голова компенсирует наклон, чуть смотрит вверх и мотается
        model.head.xRot = Mth.lerp(k, model.head.xRot, lean * 0.75f - 0.2f);
        model.head.yRot = Mth.lerp(k, model.head.yRot, 0.12f * Mth.sin(t * 0.7f));
        model.head.zRot = Mth.lerp(k, model.head.zRot, -0.08f * flutter);
    }
}
