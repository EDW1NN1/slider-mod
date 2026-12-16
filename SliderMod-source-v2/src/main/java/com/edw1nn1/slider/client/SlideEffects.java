package com.edw1nn1.slider.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Пыль из-под колен и звук трения — одинаково для своего и чужих слайдов. */
public final class SlideEffects {
    private SlideEffects() {}

    public static BlockState groundState(Entity e) {
        BlockState s = e.level().getBlockState(e.getOnPos());
        return s.isAir() ? null : s;
    }

    public static void dropSound(ClientLevel level, Entity e) {
        BlockState ground = groundState(e);
        if (ground == null) return;
        SoundType st = ground.getSoundType();
        level.playLocalSound(e.getX(), e.getY(), e.getZ(), st.getFallSound(),
                SoundSource.PLAYERS, st.getVolume() * 0.9f, st.getPitch() * 0.8f, false);
    }

    /**
     * @param dir   направление слайда (единичный вектор)
     * @param speed скорость в блоках за тик
     * @param tick  номер тика слайда (для ритма звука)
     */
    public static void slideTick(ClientLevel level, Entity e, Vec3 dir, double speed, int tick) {
        if (!e.onGround() || speed < 0.02) return;
        BlockState ground = groundState(e);
        if (ground == null) return;
        RandomSource rnd = e.getRandom();

        double kx = e.getX() - dir.x * 0.25;
        double kz = e.getZ() - dir.z * 0.25;
        double y = e.getY() + 0.05;
        double sideX = -dir.z, sideZ = dir.x;

        if (ground.getRenderShape() != RenderShape.INVISIBLE) {
            BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, ground);
            int count = 2 + (int) (speed * 10);
            for (int i = 0; i < count; i++) {
                double s = (rnd.nextDouble() - 0.5) * 0.6;
                level.addParticle(dust,
                        kx + sideX * s, y, kz + sideZ * s,
                        -dir.x * speed * 0.6 + (rnd.nextDouble() - 0.5) * 0.08,
                        0.06 + rnd.nextDouble() * 0.12,
                        -dir.z * speed * 0.6 + (rnd.nextDouble() - 0.5) * 0.08);
            }
        }
        if (speed > 0.2 && tick % 2 == 0) {
            level.addParticle(ParticleTypes.POOF, kx, y + 0.05, kz, -dir.x * 0.03, 0.01, -dir.z * 0.03);
        }
        if (tick % 3 == 0) {
            SoundType st = ground.getSoundType();
            float vol = (float) (0.25 + speed * 0.9) * st.getVolume();
            level.playLocalSound(e.getX(), e.getY(), e.getZ(), st.getStepSound(),
                    SoundSource.PLAYERS, vol, st.getPitch() * 0.75f, false);
        }
    }
}
