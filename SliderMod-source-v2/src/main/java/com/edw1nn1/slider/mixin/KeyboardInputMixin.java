package com.edw1nn1.slider.mixin;

import com.edw1nn1.slider.client.SlideController;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Во время слайда WASD не двигают персонажа: A/D превращаются в плавный поворот,
 * а сам слайд — это ванильный бег вперёд.
 * Клавиши не «залипают» — после слайда можно сразу идти, не перезажимая W.
 */
@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends ClientInput {

    @Inject(method = "tick", at = @At("TAIL"))
    private void slider$steer(CallbackInfo ci) {
        if (!SlideController.isActive()) return;
        SlideController.setSteer(this.keyPresses.left(), this.keyPresses.right());
        if (SlideController.isMoving()) {
            // «вперёд + бег»: едем ровно со скоростью ванильного бега
            this.keyPresses = new Input(true, false, false, false, false, false, true);
            this.moveVector = new Vec2(0f, 1f);
        } else {
            this.keyPresses = Input.EMPTY;
            this.moveVector = Vec2.ZERO;
        }
    }
}
