package com.charlie.auctiontracker;

import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.Map;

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

    public static boolean hudEnabled = true;
    public static float hudScale = 1.0f;
    public static int hudOffsetX = 0;
    public static int hudOffsetY = 0;
    private static long lastScanTick = 0;

    static {
        for (TrackedItem item : TrackedItem.values()) {
            DATA.put(item, new PriceData());
            ENABLED.put(item, true);
        }
    }

    private TrackerState() {}

    public static PriceData data(TrackedItem item) {
        return DATA.get(item);
    }

    public static boolean isEnabled(TrackedItem item) {
        return ENABLED.get(item);
    }

    public static void toggle(TrackedItem item) {
        ENABLED.put(item, !ENABLED.get(item));
    }

    public static boolean shouldScan(long tick) {
        if (tick - lastScanTick < 20) return false;
        lastScanTick = tick;
        return true;
    }

    public static void record(TrackedItem item, long price, int count) {
        if (price <= 0) return;
        PriceData data = DATA.get(item);
        data.observedListings = count;
        data.lastObserved = System.currentTimeMillis();
        if (data.lowestPrice != price) {
            data.lowestPrice = price;
            data.history.addLast(new Sample(data.lastObserved, price));
            while (data.history.size() > 48) data.history.removeFirst();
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
