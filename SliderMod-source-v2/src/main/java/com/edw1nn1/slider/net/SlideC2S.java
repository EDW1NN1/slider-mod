package com.edw1nn1.slider.net;

import com.edw1nn1.slider.SliderMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Игрок → сервер: «я начал слайд» / «я отпустил кнопку». */
public record SlideC2S(byte action, float yaw) implements CustomPacketPayload {
    public static final byte START = 0;
    public static final byte RELEASE = 1;

    public static final Type<SlideC2S> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(SliderMod.MOD_ID, "slide_c2s"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SlideC2S> CODEC = StreamCodec.composite(
            ByteBufCodecs.BYTE, SlideC2S::action,
            ByteBufCodecs.FLOAT, SlideC2S::yaw,
            SlideC2S::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
