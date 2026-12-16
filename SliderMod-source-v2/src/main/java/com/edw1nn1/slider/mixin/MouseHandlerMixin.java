package com.edw1nn1.slider.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.edw1nn1.slider.client.SlideController;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Во время слайда мышка крутит камеру, а персонаж смотрит прямо. */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {

    @WrapOperation(method = "turnPlayer",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void slider$turn(LocalPlayer player, double dx, double dy, Operation<Void> original) {
        if (SlideController.isActive()) {
            SlideController.addMouse(dx, dy);
        } else {
            original.call(player, dx, dy);
        }
    }
}
