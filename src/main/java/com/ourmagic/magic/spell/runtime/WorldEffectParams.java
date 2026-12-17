package com.ourmagic.magic.spell.runtime;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Validated environmental execution parameters; duration is in seconds. */
public record WorldEffectParams(int radius, int duration) {
    public static final WorldEffectParams DEFAULT = new WorldEffectParams(4, 6);
    public WorldEffectParams {
        if (radius < 2 || radius > 32 || duration < 1 || duration > 60)
            throw new IllegalArgumentException("World Effect: radius 2-32, duration 1-60 seconds");
    }
    public String token() { return "world_effect{radius=" + radius + ",duration=" + duration + "}"; }
    public static WorldEffectParams parse(String token) {
        token = token.trim().toLowerCase(Locale.ROOT);
        if (token.equals("world_effect")) return DEFAULT;
        if (!token.startsWith("world_effect{") || !token.endsWith("}")) return null;
        int radius = DEFAULT.radius(), duration = DEFAULT.duration();
        Set<String> seen = new HashSet<>();
        String body = token.substring(13, token.length() - 1);
        if (body.isBlank()) return DEFAULT;
        try {
            for (String entry : body.split(",", -1)) {
                String[] pair = entry.split("=", -1);
                if (pair.length != 2) return null;
                String key = pair[0].trim();
                if (key.equals("duragion")) key = "duration";
                if (!seen.add(key)) return null;
                int value = Integer.parseInt(pair[1].trim());
                switch (key) {
                    case "radius" -> radius = value;
                    case "duration" -> duration = value;
                    default -> { return null; }
                }
            }
            return new WorldEffectParams(radius, duration);
        } catch (IllegalArgumentException ex) { return null; }
    }
}
