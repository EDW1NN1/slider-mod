package com.edw1nn1.slider.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.edw1nn1.slider.client.SlideController;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Фрилук: камера крутится отдельно от персонажа и подлетает ближе. */
@Mixin(Camera.class)
public abstract class CameraMixin {

    @WrapOperation(method = "alignWithEntity",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewYRot(F)F"))
    private float slider$yaw(Entity entity, float partial, Operation<Float> original) {
        float v = original.call(entity, partial);
        return SlideController.isSliderEntity(entity) ? SlideController.cameraYaw(v) : v;
    }

    @WrapOperation(method = "alignWithEntity",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewXRot(F)F"))
    private float slider$pitch(Entity entity, float partial, Operation<Float> original) {
        float v = original.call(entity, partial);
        return SlideController.isSliderEntity(entity) ? SlideController.cameraPitch(v) : v;
    }

    @ModifyArg(method = "alignWithEntity",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"))
    private float slider$distance(float distance) {
        return SlideController.isActive() ? SlideController.cameraDistance(distance) : distance;
    }
}
