package com.edw1nn1.slider.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.edw1nn1.slider.SliderConfig;
import com.edw1nn1.slider.SliderMod;
import com.edw1nn1.slider.net.SlideS2C;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class SliderClient implements ClientModInitializer {
    private static KeyMapping slideKey;
    private static KeyMapping orbitKey;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(SliderMod.MOD_ID, "main"));
        slideKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.slidermod.slide", InputConstants.Type.KEYBOARD, InputConstants.KEY_G, category));

        orbitKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.slidermod.orbit", InputConstants.Type.KEYBOARD, InputConstants.KEY_H, category));

        ClientPlayNetworking.registerGlobalReceiver(SlideS2C.TYPE,
                (payload, context) -> RemoteSlides.onPacket(payload, context.client()));

        ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            while (slideKey.consumeClick()) {
                SlideController.tryStart(mc);
            }
            while (orbitKey.consumeClick()) {
                SliderConfig cfg = SliderConfig.get();
                cfg.cameraAutoRotate = !cfg.cameraAutoRotate;
                cfg.save();
                if (mc.player != null) {
                    mc.player.sendOverlayMessage(Component.translatable(cfg.cameraAutoRotate
                            ? "message.slidermod.orbit_on" : "message.slidermod.orbit_off"));
                }
            }
            SlideController.onClientTick(mc, slideKey.isDown());
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            SlideController.onClientTickEnd(mc);
            RemoteSlides.tick(mc);
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> {
            RemoteSlides.clear();
            SlideController.reset(mc);
        });
    }
}
