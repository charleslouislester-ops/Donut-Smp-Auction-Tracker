package com.charlie.auctiontracker;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public final class AuctionTrackerClient implements ClientModInitializer {
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("donutsmp_auction_tracker", "main"));
    private static final Pattern PRICE_PATTERN =
            Pattern.compile("(?i)(?:\\\\$|price\\\\s*[:=]?\\\\s*\\\\$?)([0-9][0-9,]*(?:\\\\.[0-9]+)?\\\\s*[kmb]?)");

    private static long clientTick = 0;

    @Override
    public void onInitializeClient() {
        TrackerState.loadHistory();

        KeyMapping openDashboard = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.donutsmp_auction_tracker.open",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_U,
                CATEGORY
        ));

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("donutsmp_auction_tracker", "tracker_hud"),
                AuctionTrackerClient::renderHud
        );

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            clientTick++;
            while (openDashboard.consumeClick()) {
                if (client.gui.screen() instanceof AuctionTrackerScreen) {
                    client.gui.setScreen(null);
                } else {
                    client.gui.setScreen(new AuctionTrackerScreen());
                }
            }

            // Poll the open container directly. This does not depend on detecting /ah
            // and never clicks slots, changes pages, or sends any command.
            if (clientTick % 2 == 0) {
                scanVisibleAuctionListings(client);
            }
        });
    }

    /**
     * Reads the slots and tooltip text from the currently open Auction House container.
     * Only the first 54 container slots are treated as auction listings; player inventory
     * slots are excluded. No interaction with the server is performed.
     */
    private static void scanVisibleAuctionListings(Minecraft client) {
        if (client.player == null || client.level == null) return;
        if (!(client.gui.screen() instanceof AbstractContainerScreen<?> containerScreen)) return;

        String title = containerScreen.getTitle().getString().toLowerCase();
        if (!title.contains("auction") && !title.equals("ah") && !title.contains("market")) return;

        Map<TrackerState.TrackedItem, Long> foundLowest = new EnumMap<>(TrackerState.TrackedItem.class);
        Map<TrackerState.TrackedItem, Integer> counts = new EnumMap<>(TrackerState.TrackedItem.class);

        var menu = containerScreen.getMenu();
        int listingSlots = Math.min(54, menu.slots.size());
        for (int slotIndex = 0; slotIndex < listingSlots; slotIndex++) {
            ItemStack stack = menu.slots.get(slotIndex).getItem();
            if (stack.isEmpty()) continue;

            String registryPath = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            TrackerState.TrackedItem matchedItem = null;
            for (TrackerState.TrackedItem item : TrackerState.TrackedItem.values()) {
                if (TrackerState.isEnabled(item) && registryPath.equals(item.registryPath)) {
                    matchedItem = item;
                    break;
                }
            }
            if (matchedItem == null) continue;

            StringBuilder searchable = new StringBuilder(stack.getHoverName().getString());
            for (Component line : stack.getTooltipLines(
                    Item.TooltipContext.of(client.level, client.player),
                    client.player,
                    TooltipFlag.NORMAL)) {
                searchable.append(' ').append(line.getString());
            }

            Long price = extractPrice(searchable.toString());
            if (price != null) {
                counts.merge(matchedItem, 1, Integer::sum);
                foundLowest.merge(matchedItem, price, Math::min);
            }
        }

        for (TrackerState.TrackedItem item : TrackerState.TrackedItem.values()) {
            TrackerState.updateListingCount(item, counts.getOrDefault(item, 0));
            Long price = foundLowest.get(item);
            if (price != null) TrackerState.record(item, price, counts.getOrDefault(item, 0));
        }
    }

    private static Long extractPrice(String text) {
        Matcher matcher = PRICE_PATTERN.matcher(text);
        Long lowest = null;
        while (matcher.find()) {
            String raw = matcher.group(1).replace(",", "").replaceAll("\\\\s+", "").toLowerCase();
            try {
                BigDecimal amount;
                if (raw.endsWith("k")) {
                    amount = new BigDecimal(raw.substring(0, raw.length() - 1)).multiply(BigDecimal.valueOf(1_000));
                } else if (raw.endsWith("m")) {
                    amount = new BigDecimal(raw.substring(0, raw.length() - 1)).multiply(BigDecimal.valueOf(1_000_000));
                } else if (raw.endsWith("b")) {
                    amount = new BigDecimal(raw.substring(0, raw.length() - 1)).multiply(BigDecimal.valueOf(1_000_000_000));
                } else {
                    amount = new BigDecimal(raw);
                }
                long parsed = amount.longValue();
                if (parsed > 0 && (lowest == null || parsed < lowest)) lowest = parsed;
            } catch (NumberFormatException ignored) {
                // Ignore malformed listing text rather than guessing a price.
            }
        }
        return lowest;
    }

    private static void renderHud(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft client = Minecraft.getInstance();
        if (!TrackerState.hudEnabled || client.player == null) return;

        int visibleItems = 0;
        for (TrackerState.TrackedItem item : TrackerState.TrackedItem.values()) {
            if (TrackerState.isEnabled(item) && TrackerState.isHudVisible(item)) visibleItems++;
        }
        if (visibleItems == 0) return;

        int width = client.getWindow().getGuiScaledWidth();
        int height = client.getWindow().getGuiScaledHeight();
        int panelWidth = Math.round(218 * TrackerState.hudScale);
        int panelHeight = Math.round((25 + visibleItems * 15) * TrackerState.hudScale);
        int x = clamp(width - panelWidth - 12 + TrackerState.hudOffsetX, 4, Math.max(4, width - panelWidth - 4));
        int y = clamp(height / 2 - panelHeight / 2 + TrackerState.hudOffsetY, 4, Math.max(4, height - panelHeight - 4));

        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(TrackerState.hudScale, TrackerState.hudScale);
        graphics.fill(0, 0, 218, 25 + visibleItems * 15, 0xE6111C2B);
        graphics.fill(0, 0, 218, 2, 0xFF42D6B5);
        graphics.text(client.font, Component.literal("AUCTION TRACKER"), 8, 8, 0xFFFFFFFF, true);

        int line = 23;
        for (TrackerState.TrackedItem item : TrackerState.TrackedItem.values()) {
            if (!TrackerState.isEnabled(item) || !TrackerState.isHudVisible(item)) continue;
            graphics.text(client.font,
                    Component.literal(item.displayName + ": " + TrackerState.priceText(item)),
                    8, line, 0xFFEAF2FA, false);
            String surge = TrackerState.surgeText(item);
            if (!surge.isEmpty()) {
                graphics.text(client.font, Component.literal(surge), 142, line, 0xFFFF8B72, true);
            }
            line += 15;
        }
        graphics.pose().popMatrix();
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
