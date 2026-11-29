package rw.lag;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The list of settings shown in the menu pages. Each one is a checkbox or a slider. */
final class Settings {
    /** toggle = checkbox ON/OFF, otherwise a slider from min to max. */
    record S(String name, String path, boolean toggle, double def, double min, double max, double step) {
    }

    private static S t(String name, String path, boolean def) {
        return new S(name, path, true, def ? 1 : 0, 0, 1, 0);
    }

    private static S n(String name, String path, double def, double min, double max, double step) {
        return new S(name, path, false, def, min, max, step);
    }

    static final Map<String, List<S>> PAGES = new LinkedHashMap<>();
    static final Map<String, String> TITLES = new LinkedHashMap<>();

    static {
        TITLES.put("perf", "Performance");
        TITLES.put("mobs", "Mobs");
        TITLES.put("items", "Items and Clear");
        TITLES.put("net", "Network and Crowd");
        TITLES.put("pickup", "Auto Pickup");
        PAGES.put("perf", List.of(
                t("AI Optimizer (sleep far mobs)", "ai-optimizer.enabled", true),
                n("AI Wake Distance (blocks)", "ai-optimizer.aware-distance", 40, 16, 128, 4),
                t("Redstone Limiter", "redstone-limiter.enabled", true),
                n("Redstone Max / second", "redstone-limiter.max-updates-per-chunk-per-second", 1500, 200, 10000, 100),
                t("Hopper Limiter", "hopper-limiter.enabled", true),
                n("Hoppers per Chunk", "hopper-limiter.max-per-chunk", 40, 5, 200, 5),
                t("Item Merge", "item-merge.enabled", true),
                t("Auto Lag Mode", "lag-mode.enabled", true),
                n("Lag Mode at MSPT", "lag-mode.enable-mspt", 45, 25, 50, 1),
                n("Lag Mode View Distance", "lag-mode.view-distance", 6, 2, 12, 1),
                n("Sweep CPU Budget (ms)", "sweeper.max-ms-per-tick", 1.5, 0.5, 5, 0.5)));
        PAGES.put("mobs", List.of(
                t("Natural Mob Spawn", "mob-spawn.natural", true),
                t("Block Spawns in Lag Mode", "lag-mode.cancel-natural-spawns", true),
                n("Hostile per Chunk", "entity-limits.hostile", 25, 1, 200, 5),
                n("Animals per Chunk", "entity-limits.animal", 30, 1, 200, 5),
                n("Water Mobs per Chunk", "entity-limits.water", 15, 1, 200, 5),
                n("Ambient per Chunk", "entity-limits.ambient", 5, 1, 100, 1),
                n("Villagers per Chunk", "entity-limits.villager", 40, 1, 200, 5),
                n("Hard Cap multiplier", "entity-limits.hard-cap-multiplier", 2, 0, 5, 0.5)));
        PAGES.put("items", List.of(
                t("Auto Clear", "auto-clear.enabled", true),
                t("Clear Items", "auto-clear.clear-items", true),
                t("Clear XP Orbs", "auto-clear.clear-xp-orbs", true),
                t("Clear Arrows", "auto-clear.clear-arrows", true),
                t("Clear Hostile Mobs", "auto-clear.clear-hostile", false),
                t("Clear Animals", "auto-clear.clear-animals", false),
                t("Countdown Title", "auto-clear.warn-title", true),
                n("Items per Chunk", "entity-limits.item", 100, 10, 500, 10)));
        PAGES.put("net", List.of(
                t("Ping View Distance", "ping-view.enabled", true),
                t("Crowd Mode", "crowd.enabled", true),
                n("Crowd Min Players", "crowd.min-players", 12, 4, 100, 2),
                n("Crowd Radius (blocks)", "crowd.radius", 48, 16, 128, 8),
                n("Crowd View Distance", "crowd.view-distance", 5, 3, 10, 1),
                n("Crowd Simulation Distance", "crowd.simulation-distance", 3, 2, 8, 1),
                t("Online Scaling", "online-scaling.enabled", true)));
        PAGES.put("pickup", List.of(
                t("Auto Pickup for EVERYONE", "auto-pickup.enabled", true),
                t("Pickup Sound", "auto-pickup.sound", true),
                t("Inventory Full Warning", "auto-pickup.full-warning", true),
                t("Players can turn it off", "auto-pickup.player-can-toggle", true)));
    }

    private Settings() {
    }
                  }
