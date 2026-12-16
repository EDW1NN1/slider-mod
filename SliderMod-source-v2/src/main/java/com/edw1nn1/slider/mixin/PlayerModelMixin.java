package com.edw1nn1.slider.mixin;

import com.edw1nn1.slider.client.SlidePose;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Руки, ноги и голова во время слайда. */
@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V",
            at = @At("TAIL"))
    private void slider$pose(AvatarRenderState state, CallbackInfo ci) {
        SlidePose.applyModel((PlayerModel) (Object) this, state);
    }
}
