package com.edw1nn1.slider.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.edw1nn1.slider.client.SlidePose;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Опускаем и наклоняем всю модель игрока. */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {

    @Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
            at = @At("TAIL"))
    private void slider$body(AvatarRenderState state, PoseStack pose, float bodyRot, float scale, CallbackInfo ci) {
        SlidePose.applyBody(state, pose);
    }
}
