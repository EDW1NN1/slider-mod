package com.edw1nn1.slider.client;

import com.edw1nn1.slider.mixin.AvatarAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/**
 * Синхронизация слайда без мода на сервере: бит 0x80 в байте настроек скина
 * (в ванилле этот бит ни для чего не используется, обычные клиенты его игнорируют).
 */
public final class SlideSync {
    private SlideSync() {}

    public static final int SLIDE_BIT = 0x80;

    /** Ставим бит, пока едем (до отпускания кнопки). */
    public static boolean isBroadcasting() {
        return SlideController.isMoving();
    }

    /** Отправить серверу обновлённые настройки (с битом или без). */
    public static void broadcast(Minecraft mc) {
        try {
            if (mc.player != null && mc.getConnection() != null) mc.options.broadcastOptions();
        } catch (RuntimeException ignored) {
        }
    }

    /** Слайдит ли этот (чужой) игрок — по биту в его данных. */
    public static boolean isSliding(Player player) {
        try {
            byte b = player.getEntityData().get(AvatarAccessor.slider$customisation());
            return (b & SLIDE_BIT) != 0;
        } catch (RuntimeException e) {
            return false;
        }
    }
}
