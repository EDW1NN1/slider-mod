package com.edw1nn1.slider.client;

import com.edw1nn1.slider.net.SlideC2S;
import com.edw1nn1.slider.net.SlideS2C;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Iterator;

/** Слайды других игроков, о которых сообщил сервер. */
public final class RemoteSlides {
    private RemoteSlides() {}

    /** Защита: если пакет «отпустил» потерялся, всё равно встаём через минуту. */
    private static final int MAX_HOLD_TICKS = 20 * 60;

    private static final class Remote {
        final SlideTimeline timeline = new SlideTimeline();
        Vec3 dir;
        int tick;

        Remote(float yaw) {
            float rad = yaw * Mth.DEG_TO_RAD;
            dir = new Vec3(-Mth.sin(rad), 0, Mth.cos(rad));
        }
    }

    private static final Int2ObjectOpenHashMap<Remote> SLIDES = new Int2ObjectOpenHashMap<>();

    /** Активная анимация для отрисовки: чья-то фаза и время. */
    public record Active(SlideTimeline timeline, float time) {}

    public static float partial() {
        Minecraft mc = Minecraft.getInstance();
        return mc.isPaused() ? 0f : mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
    }

    public static void onPacket(SlideS2C packet, Minecraft mc) {
        if (mc.player != null && packet.entityId() == mc.player.getId()) return;
        if (packet.action() == SlideC2S.START) {
            Entity e = mc.level != null ? mc.level.getEntity(packet.entityId()) : null;
            start(mc, packet.entityId(), packet.yaw(), e);
        } else if (packet.action() == SlideC2S.RELEASE) {
            Remote r = SLIDES.get(packet.entityId());
            if (r != null) r.timeline.release(r.tick);
        }
    }

    /** Начать чужой слайд (если он ещё не идёт). */
    private static void start(Minecraft mc, int id, float yaw, Entity e) {
        Remote existing = SLIDES.get(id);
        if (existing != null && !existing.timeline.released()) return;
        SLIDES.put(id, new Remote(yaw));
        if (e != null && mc.level != null) SlideEffects.dropSound(mc.level, e);
    }

    public static void tick(Minecraft mc) {
        if (mc.level == null) {
            SLIDES.clear();
            return;
        }
        // работает даже без мода на сервере: смотрим бит слайда у всех игроков рядом
        for (Player other : mc.level.players()) {
            if (other == mc.player) continue;
            boolean sliding = SlideSync.isSliding(other);
            Remote r = SLIDES.get(other.getId());
            if (sliding && (r == null || r.timeline.released())) {
                if (r == null || r.tick > r.timeline.riseStart()) start(mc, other.getId(), other.getYRot(), other);
            } else if (!sliding && r != null && !r.timeline.released()) {
                r.timeline.release(r.tick);
            }
        }
        if (SLIDES.isEmpty()) return;
        Iterator<Int2ObjectOpenHashMap.Entry<Remote>> it = SLIDES.int2ObjectEntrySet().fastIterator();
        while (it.hasNext()) {
            var entry = it.next();
            Remote r = entry.getValue();
            Entity e = mc.level.getEntity(entry.getIntKey());
            if (!(e instanceof Player)) {
                it.remove();
                continue;
            }
            if (!r.timeline.released() && r.tick >= MAX_HOLD_TICKS) r.timeline.release(r.tick);

            if (r.tick < r.timeline.brakeEnd()) {
                double dx = e.getX() - e.xo, dz = e.getZ() - e.zo;
                double speed = Math.sqrt(dx * dx + dz * dz);
                // направление берём из реального движения — друг может поворачивать на A/D
                if (speed > 0.02) r.dir = new Vec3(dx / speed, 0, dz / speed);
                SlideEffects.slideTick(mc.level, e, r.dir, speed, r.tick);
            }

            r.tick++;
            if (r.tick > r.timeline.riseEnd() + 1) it.remove();
        }
    }

    public static void clear() {
        SLIDES.clear();
    }

    /** Найти анимацию для игрока с этим id (свой или чужой). */
    public static Active find(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && entityId == mc.player.getId()) {
            return SlideController.isActive()
                    ? new Active(SlideController.timeline(), SlideController.time()) : null;
        }
        Remote r = SLIDES.get(entityId);
        if (r == null) return null;
        return new Active(r.timeline, Math.min(r.tick + partial(), r.timeline.riseEnd()));
    }
}
