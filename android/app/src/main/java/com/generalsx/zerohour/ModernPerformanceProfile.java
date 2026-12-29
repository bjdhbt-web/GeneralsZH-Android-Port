package com.generalsx.zerohour;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Opt-in render-only graphics preset. The engine's simulation rate, networking,
 * renderer selection, user-data paths and game assets are deliberately untouched.
 */
final class ModernPerformanceProfile {
    static final int SMOOTH = 720;
    static final int QUALITY = 900;

    private ModernPerformanceProfile() {}

    static Map<String, String> settings(int width, int height, int requestedHeight,
                                        Map<String, String> previous) {
        if (width <= 0 || height <= 0
                || (requestedHeight != SMOOTH && requestedHeight != QUALITY)) {
            throw new IllegalArgumentException("Invalid display or performance preset");
        }
        int longSide = Math.max(width, height);
        int shortSide = Math.min(width, height);
        int target = Math.min(requestedHeight, shortSide) & ~1;
        if (target < 2) throw new IllegalArgumentException("Invalid display height");
        int scaledWidth = Math.max(2, Math.round((float) target * longSide / shortSide) & ~1);
        Map<String, String> result = new LinkedHashMap<>();
        result.put("Resolution", scaledWidth + " " + target);
        // OptionPreferences and GameLODManager read these exact keys for Custom.
        result.put("StaticGameLOD", "Custom");
        result.put("DynamicLOD", "yes");
        result.put("FPSLimit", "yes");
        result.put("HeatEffects", "no");
        result.put("UseShadowVolumes", "no");
        result.put("ShowSoftWaterEdge", "no");
        result.put("AntiAliasing", "1");
        // Preserve texture quality, lights, trees, UI, account and all unrelated keys.
        // Never increase a user's manually lowered particle budget.
        int particles = 1800;
        try {
            int existing = Integer.parseInt(previous.get("MaxParticleCount"));
            particles = Math.max(100, Math.min(existing, particles));
        } catch (NumberFormatException ignored) {}
        result.put("MaxParticleCount", Integer.toString(particles));
        return result;
    }

    static Map<String, String> snapshot(Map<String, String> current,
                                        Map<String, String> applied) {
        Map<String, String> before = new LinkedHashMap<>();
        for (String key : applied.keySet()) before.put(key, current.get(key));
        return before;
    }

    static Map<String, String> restore(Map<String, String> current,
                                       Map<String, String> before,
                                       Map<String, String> applied) {
        Map<String, String> updated = new LinkedHashMap<>(current);
        for (Map.Entry<String, String> item : applied.entrySet()) {
            String key = item.getKey();
            // The user may have changed a setting from the game since enabling
            // the preset. Restore only values that are still ours.
            if (!Objects.equals(updated.get(key), item.getValue())) continue;
            String value = before.get(key);
            if (value == null) updated.remove(key);
            else updated.put(key, value);
        }
        return updated;
    }
}
