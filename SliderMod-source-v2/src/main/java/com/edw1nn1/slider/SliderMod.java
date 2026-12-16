package com.edw1nn1.slider;

import com.edw1nn1.slider.net.SlideC2S;
import com.edw1nn1.slider.net.SlideS2C;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

/**
 * Общая часть (работает и на сервере): регистрирует пакеты
 * и пересылает «начал/отпустил слайд» всем игрокам, которые видят слайдера.
 */
public class SliderMod implements ModInitializer {
    public static final String MOD_ID = "slidermod";

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(SlideC2S.TYPE, SlideC2S.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SlideS2C.TYPE, SlideS2C.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(SlideC2S.TYPE, (payload, context) -> {
            ServerPlayer slider = context.player();
            byte action = payload.action();
            if (action != SlideC2S.START && action != SlideC2S.RELEASE) return;
            float yaw = Float.isFinite(payload.yaw()) ? payload.yaw() : slider.getYRot();

            SlideS2C out = new SlideS2C(slider.getId(), action, yaw);
            for (ServerPlayer other : PlayerLookup.tracking(slider)) {
                if (other != slider && ServerPlayNetworking.canSend(other, SlideS2C.TYPE)) {
                    ServerPlayNetworking.send(other, out);
                }
            }
        });
    }
}
