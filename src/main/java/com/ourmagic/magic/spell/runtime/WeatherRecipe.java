package com.ourmagic.magic.spell.runtime;

import com.ourmagic.registry.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
import java.util.List;
import java.util.Set;

/** Shared recipe grammar for the registry, runtime and client preview. */
public final class WeatherRecipe {
    private static final Set<String> ELEMENTS = Set.of("frost", "fire", "fireball", "lightning", "sand", "water", "gravity");
    private WeatherRecipe() {}
    public static boolean valid(List<String> parts) {
        if (parts.size() < 2 || parts.size() > 3 || !parts.contains("world_effect") || Set.copyOf(parts).size() != parts.size()) return false;
        long elements = parts.stream().filter(ELEMENTS::contains).count();
        return (elements == 1 && (parts.size() == 2 || parts.contains("push")))
                || (elements == 0 && parts.size() == 2 && parts.contains("push"));
    }
    public static boolean partial(List<String> parts) {
        if (parts.isEmpty() || parts.size() >= 3 || Set.copyOf(parts).size() != parts.size()) return false;
        return parts.stream().allMatch(p -> ELEMENTS.contains(p) || p.equals("push") || p.equals("world_effect"))
                && parts.stream().filter(ELEMENTS::contains).count() <= 1;
    }
    public enum Type {
        FROST, FIRE, LIGHTNING, SAND, WATER, GRAVITY, WIND;
        public ParticleOptions particle() {
            return switch (this) {
                case FROST -> ModParticles.FROST_SHARD.get();
                case FIRE -> ModParticles.FIRE_EMBER.get();
                case LIGHTNING -> ModParticles.STORM_ARC.get();
                case SAND, GRAVITY -> ModParticles.EARTH_MOTE.get();
                case WATER -> ModParticles.WATER_GLINT.get();
                case WIND -> ModParticles.WIND_WISP.get();
            };
        }
    }
    public static Type type(List<String> parts) {
        if (parts.contains("frost")) return Type.FROST;
        if (parts.contains("fire") || parts.contains("fireball")) return Type.FIRE;
        if (parts.contains("lightning")) return Type.LIGHTNING;
        if (parts.contains("sand")) return Type.SAND;
        if (parts.contains("water")) return Type.WATER;
        if (parts.contains("gravity")) return Type.GRAVITY;
        return Type.WIND;
    }
    public static String name(List<String> parts) {
        boolean gust = parts.contains("push");
        return switch (type(parts)) {
            case FROST -> gust ? "Violent Blizzard" : "Blizzard";
            case FIRE -> gust ? "Firestorm" : "Heatwave";
            case LIGHTNING -> gust ? "Tempest" : "Thunderstorm";
            case SAND -> gust ? "Sandstorm" : "Dust Storm";
            case WATER -> gust ? "Hurricane" : "Rainstorm";
            case GRAVITY -> "Gravitational Storm";
            case WIND -> "Windstorm";
        };
    }
    public static String description(List<String> parts) {
        return switch (type(parts)) {
            case FROST -> "Freezing, snow drifts, temporary ice and powder snow";
            case FIRE -> "Heat damage, burning, melting snow and ice";
            case LIGHTNING -> "Electrical strikes and damage";
            case SAND -> "Dust blindness, abrasion and sand drifts";
            case WATER -> "Rain, extinguishing flames and gusts";
            case GRAVITY -> "Pulls entities inward and deals pressure damage";
            case WIND -> "Wind gusts and impact damage";
        };
    }
}
