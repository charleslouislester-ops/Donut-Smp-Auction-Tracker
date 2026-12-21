package com.charlie.auctiontracker;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.Map;

import net.fabricmc.loader.api.FabricLoader;

public final class TrackerState {
    public enum TrackedItem {
        ELYTRA("Elytra", "elytra"),
        NETHERITE_INGOT("Netherite Ingot", "netherite_ingot"),
        NETHERITE_BLOCK("Netherite Block", "netherite_block");

        public final String displayName;
        public final String registryPath;

        TrackedItem(String displayName, String registryPath) {
            this.displayName = displayName;
            this.registryPath = registryPath;
        }
    }

    public record Sample(long timeMillis, long price) {}

    public static final class PriceData {
        public long lowestPrice = -1;
        public int observedListings = 0;
        public long lastObserved = 0;
        public final ArrayDeque<Sample> history = new ArrayDeque<>();
    }

    private static final Map<TrackedItem, PriceData> DATA = new EnumMap<>(TrackedItem.class);
    private static final Map<TrackedItem, Boolean> ENABLED = new EnumMap<>(TrackedItem.class);
    private static final Map<TrackedItem, Boolean> HUD_VISIBLE = new EnumMap<>(TrackedItem.class);
    private static final Path HISTORY_FILE = FabricLoader.getInstance().getConfigDir().resolve("donutsmp-auction-tracker-history.csv");

    public static boolean hudEnabled = true;
    public static float hudScale = 1.0f;
    public static float dashboardScale = 1.0f;
    public static int hudOffsetX = 0;
    public static int hudOffsetY = 0;
    private static long lastScanTick = 0;

    static {
        for (TrackedItem item : TrackedItem.values()) {
            DATA.put(item, new PriceData());
            ENABLED.put(item, true);
            HUD_VISIBLE.put(item, true);
        }
    }

    private TrackerState() {}

    public static void loadHistory() {
        if (!Files.exists(HISTORY_FILE)) return;
        try {
            for (String line : Files.readAllLines(HISTORY_FILE, StandardCharsets.UTF_8)) {
                String[] fields = line.split(",", 3);
                if (fields.length != 3) continue;
                try {
                    TrackedItem item = TrackedItem.valueOf(fields[0]);
                    long time = Long.parseLong(fields[1]);
                    long price = Long.parseLong(fields[2]);
                    if (price <= 0) continue;
                    PriceData data = DATA.get(item);
                    data.history.addLast(new Sample(time, price));
                    while (data.history.size() > 48) data.history.removeFirst();
                    data.lowestPrice = price;
                    data.lastObserved = time;
                } catch (IllegalArgumentException ignored) {
                    // Skip damaged or unknown rows rather than inventing values.
                }
            }
        } catch (IOException ignored) {
            // Tracking still works in memory if the local history file cannot be read.
        }
    }

    private static void saveHistory() {
        StringBuilder output = new StringBuilder();
        for (TrackedItem item : TrackedItem.values()) {
            for (Sample sample : DATA.get(item).history) {
                output.append(item.name()).append(',')
                        .append(sample.timeMillis()).append(',')
                        .append(sample.price()).append('\n');
            }
        }
        try {
            Files.createDirectories(HISTORY_FILE.getParent());
            Files.writeString(HISTORY_FILE, output, StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // The current session remains usable if saving is unavailable.
        }
    }

    public static PriceData data(TrackedItem item) {
        return DATA.get(item);
    }

    public static boolean isEnabled(TrackedItem item) {
        return ENABLED.get(item);
    }

    public static void toggle(TrackedItem item) {
        ENABLED.put(item, !ENABLED.get(item));
    }

    public static boolean isHudVisible(TrackedItem item) {
        return HUD_VISIBLE.get(item);
    }

    public static void toggleHud(TrackedItem item) {
        HUD_VISIBLE.put(item, !HUD_VISIBLE.get(item));
    }

    /** Returns the percentage rise from the previous recorded observation, or 0 if unavailable. */
    public static double surgePercent(TrackedItem item) {
        var iterator = DATA.get(item).history.descendingIterator();
        if (!iterator.hasNext()) return 0;
        long latest = iterator.next().price();
        if (!iterator.hasNext()) return 0;
        long previous = iterator.next().price();
        if (previous <= 0 || latest <= previous) return 0;
        return (latest - previous) * 100.0 / previous;
    }

    public static boolean isSurging(TrackedItem item) {
        return surgePercent(item) >= 10.0;
    }

    public static String surgeText(TrackedItem item) {
        double percent = surgePercent(item);
        return percent >= 10.0 ? "SURGE +" + String.format("%.0f", percent) + "%" : "";
    }

    private static boolean immediateScanRequested = false;

    public static void requestImmediateScan() {
        immediateScanRequested = true;
    }

    public static boolean shouldScan(long tick) {
        if (immediateScanRequested) {
            immediateScanRequested = false;
            lastScanTick = tick;
            return true;
        }
        if (tick - lastScanTick < 10) return false;
        lastScanTick = tick;
        return true;
    }

    public static void record(TrackedItem item, long price, int count) {
        if (price <= 0) return;
        PriceData data = DATA.get(item);
        data.observedListings = count;
        data.lastObserved = System.currentTimeMillis();
        Sample latest = data.history.peekLast();
        boolean priceChanged = data.lowestPrice != price;
        boolean minuteElapsed = latest == null || data.lastObserved - latest.timeMillis() >= 60_000L;
        data.lowestPrice = price;
        if (priceChanged || minuteElapsed) {
            data.history.addLast(new Sample(data.lastObserved, price));
            while (data.history.size() > 48) data.history.removeFirst();
            saveHistory();
        }
    }

    public static void updateListingCount(TrackedItem item, int count) {
        DATA.get(item).observedListings = count;
    }

    public static String priceText(TrackedItem item) {
        long price = data(item).lowestPrice;
        return price > 0 ? "$" + String.format("%,d", price) : "Not observed yet";
    }
}
