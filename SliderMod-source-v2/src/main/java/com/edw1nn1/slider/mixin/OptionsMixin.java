package com.edw1nn1.slider.mixin;

import com.edw1nn1.slider.client.SlideSync;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Пока игрок слайдит, в «настройках скина», которые игра шлёт серверу,
 * ставится неиспользуемый бит 0x80. Сервер (даже без мода) пересылает его всем игрокам,
 * и клиенты с модом запускают анимацию.
 */
@Mixin(Options.class)
public abstract class OptionsMixin {

    @ModifyArg(method = "buildPlayerInformation",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ClientInformation;<init>(Ljava/lang/String;ILnet/minecraft/world/entity/player/ChatVisiblity;ZILnet/minecraft/world/entity/HumanoidArm;ZZLnet/minecraft/server/level/ParticleStatus;)V"),
            index = 4)
    private int slider$flag(int modelCustomisation) {
        return SlideSync.isBroadcasting() ? (modelCustomisation | SlideSync.SLIDE_BIT) : (modelCustomisation & ~SlideSync.SLIDE_BIT);
    }
}
