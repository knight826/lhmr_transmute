package com.lhmr.transmute.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * 通用「贴图粒子」：贴图由引擎通过 {@link #pickSprite(SpriteSet)} 注入（注册时走
 * {@code registerSprite}，引擎会按我们 particles/*.json 建好 SpriteSet 再回调），
 * 上浮 + 渐隐。
 */
@OnlyIn(Dist.CLIENT)
public class SpriteParticle extends TextureSheetParticle {

    private final float baseScale;

    protected SpriteParticle(ClientLevel level, double x, double y, double z,
                             double vx, double vy, double vz,
                             float scale, float r, float g, float b) {
        super(level, x, y, z, 0.0D, 0.0D, 0.0D);
        this.baseScale = scale;
        this.f_107215_ = vx;
        this.f_107216_ = vy;
        this.f_107217_ = vz;
        this.f_107226_ = -0.015F;
        this.f_107225_ = 16 + this.f_107223_.m_188503_(10);
        this.m_107250_(scale, scale);
        this.m_107253_(r, g, b);
    }

    /** 引擎建好 SpriteSet 后会调这里，随机挑一帧。 */
    @Override
    public void m_108335_(SpriteSet set) {
        this.m_108337_(set.m_213979_(this.f_107223_));
    }

    @Override
    public void m_5989_() {
        if (this.f_108321_ == null) {
            this.m_107274_();
            return;
        }
        super.m_5989_();
        float t = (float) this.f_107224_ / (float) Math.max(1, this.f_107225_);
        this.m_107271_(Math.max(0.0F, 1.0F - t * t));
        float s = this.baseScale * (1.0F + t * 0.35F);
        this.m_107250_(s, s);
    }

    @Override
    public ParticleRenderType m_7556_() {
        return ParticleRenderType.f_107431_;
    }

    @OnlyIn(Dist.CLIENT)
    public static class Provider implements ParticleProvider.Sprite<SimpleParticleType> {

        private final float scale;
        private final float r;
        private final float g;
        private final float b;

        public Provider(float scale, float r, float g, float b) {
            this.scale = scale;
            this.r = r;
            this.g = g;
            this.b = b;
        }

        @Override
        public TextureSheetParticle m_272232_(SimpleParticleType type, ClientLevel level,
                                                             double x, double y, double z,
                                                             double vx, double vy, double vz) {
            return new SpriteParticle(level, x, y, z,
                    vx * 0.25D, 0.02D + level.f_46441_.m_188501_() * 0.02D, vz * 0.25D,
                    this.scale, this.r, this.g, this.b);
        }
    }
}
