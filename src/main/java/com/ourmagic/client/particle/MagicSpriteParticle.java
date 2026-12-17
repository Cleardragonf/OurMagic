package com.ourmagic.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

public class MagicSpriteParticle extends TextureSheetParticle {
    private final SpriteSet sprites;
    private final Preset preset;
    private final float initialAlpha;
    private final float initialQuadSize;
    private final float rotationSpeed;

    private MagicSpriteParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd,
                                SpriteSet sprites, Preset preset) {
        super(level, x, y, z, xd, yd, zd);
        this.sprites = sprites;
        this.preset = preset;
        this.friction = preset.friction;
        this.gravity = preset.gravity;
        this.hasPhysics = false;
        this.xd = xd * preset.velocityScale;
        this.yd = yd * preset.velocityScale + preset.upwardBias;
        this.zd = zd * preset.velocityScale;
        this.rCol = preset.red;
        this.gCol = preset.green;
        this.bCol = preset.blue;
        this.alpha = preset.alpha;
        this.initialAlpha = this.alpha;
        this.alpha = 0.35F * this.initialAlpha;
        this.quadSize = preset.size * (0.85F + this.random.nextFloat() * 0.35F);
        this.initialQuadSize = this.quadSize;
        this.lifetime = preset.minLifetime + this.random.nextInt(Math.max(1, preset.lifetimeVariance));
        this.rotationSpeed = (this.random.nextFloat() - 0.5F) * preset.rotationSpeed;
        this.roll = this.random.nextFloat() * ((float) Math.PI * 2.0F);
        this.setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.removed) {
            return;
        }

        this.setSpriteFromAge(this.sprites);
        float progress = (float) this.age / (float) this.lifetime;
        float fadeIn = Math.min(1.0F, 0.35F + progress / 0.12F);
        float fadeOut = progress < 0.7F ? 1.0F : Math.max(0.0F, (1.0F - progress) / 0.30F);
        this.alpha = this.initialAlpha * fadeIn * fadeOut;
        this.quadSize = this.initialQuadSize * (0.90F + preset.growFactor * progress);
        this.oRoll = this.roll;
        this.roll += this.rotationSpeed;
        if (preset.shimmer && this.random.nextFloat() < 0.18F) {
            float shimmer = 0.92F + this.random.nextFloat() * 0.16F;
            this.setColor(clamp(preset.red * shimmer), clamp(preset.green * shimmer), clamp(preset.blue * shimmer));
        }
    }

    private static float clamp(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    @Override
    protected int getLightColor(float partialTick) {
        return switch (preset) {
            case EARTH, DARK, BLOOD -> super.getLightColor(partialTick);
            default -> 0x00F000F0;
        };
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public enum Preset {
        ARCANE(0.67F, 0.30F, 1.00F, 0.92F, 0.26F, 12, 8, 0.0F, 0.94F, 0.45F, 0.10F, true),
        RUNE(0.85F, 0.70F, 1.00F, 0.98F, 0.34F, 16, 10, 0.0F, 0.96F, 0.15F, 0.02F, true),
        FIRE(1.00F, 0.48F, 0.08F, 0.95F, 0.24F, 12, 8, -0.01F, 0.92F, 0.35F, 0.01F, true),
        WATER(0.40F, 0.82F, 1.00F, 0.85F, 0.22F, 16, 10, -0.002F, 0.93F, 0.28F, 0.015F, true),
        WIND(0.95F, 0.98F, 1.00F, 0.72F, 0.24F, 14, 10, -0.012F, 0.95F, 0.32F, 0.0F, false),
        EARTH(0.66F, 0.53F, 0.35F, 0.88F, 0.28F, 18, 12, 0.02F, 0.89F, 0.20F, -0.01F, false),
        STORM(0.76F, 0.91F, 1.00F, 0.95F, 0.28F, 10, 7, 0.0F, 0.90F, 0.38F, 0.02F, true),
        LIFE(0.42F, 0.92F, 0.52F, 0.90F, 0.28F, 18, 12, -0.006F, 0.94F, 0.36F, 0.02F, true),
        HOLY(1.00F, 0.96F, 0.70F, 0.96F, 0.30F, 20, 12, -0.008F, 0.95F, 0.40F, 0.02F, true),
        DARK(0.34F, 0.12F, 0.44F, 0.82F, 0.30F, 22, 12, -0.004F, 0.97F, 0.18F, -0.005F, true),
        FROST(0.82F, 0.96F, 1.00F, 0.92F, 0.26F, 18, 10, 0.006F, 0.95F, 0.18F, 0.0F, true),
        BLOOD(0.76F, 0.09F, 0.18F, 0.88F, 0.24F, 16, 10, 0.03F, 0.88F, 0.16F, -0.02F, false);

        final float red;
        final float green;
        final float blue;
        final float alpha;
        final float size;
        final int minLifetime;
        final int lifetimeVariance;
        final float gravity;
        final float friction;
        final float growFactor;
        final float upwardBias;
        final boolean shimmer;
        final float velocityScale;
        final float rotationSpeed;

        Preset(float red, float green, float blue, float alpha, float size, int minLifetime, int lifetimeVariance,
               float gravity, float friction, float growFactor, float upwardBias, boolean shimmer) {
            this.red = red;
            this.green = green;
            this.blue = blue;
            this.alpha = alpha;
            this.size = size;
            this.minLifetime = minLifetime;
            this.lifetimeVariance = lifetimeVariance;
            this.gravity = gravity;
            this.friction = friction;
            this.growFactor = growFactor;
            this.upwardBias = upwardBias;
            this.shimmer = shimmer;
            this.velocityScale = 0.35F;
            this.rotationSpeed = 0.12F;
        }
    }

    public record Provider(SpriteSet sprites, Preset preset) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
            return new MagicSpriteParticle(level, x, y, z, xd, yd, zd, sprites, preset);
        }
    }
}
