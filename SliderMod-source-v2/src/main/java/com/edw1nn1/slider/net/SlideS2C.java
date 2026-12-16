package com.edw1nn1.slider.net;

import com.edw1nn1.slider.SliderMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Сервер → остальные игроки: «вот этот игрок начал слайд / отпустил кнопку». */
public record SlideS2C(int entityId, byte action, float yaw) implements CustomPacketPayload {
    public static final Type<SlideS2C> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(SliderMod.MOD_ID, "slide_s2c"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SlideS2C> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SlideS2C::entityId,
            ByteBufCodecs.BYTE, SlideS2C::action,
            ByteBufCodecs.FLOAT, SlideS2C::yaw,
            SlideS2C::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
