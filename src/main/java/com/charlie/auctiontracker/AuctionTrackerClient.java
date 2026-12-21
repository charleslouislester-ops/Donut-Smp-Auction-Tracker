package com.charlie.auctiontracker;

import java.util.EnumMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public final class AuctionTrackerClient implements ClientModInitializer {
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("donutsmp_auction_tracker", "main"));
    private static final Pattern PRICE_PATTERN =
            Pattern.compile("(?i)(?:\\$|price\\s*[:=]?\\s*\\$?)([0-9][0-9,]*)");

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

        // Observe the player's own /ah command. We never send commands on the player's behalf.
        ClientSendMessageEvents.COMMAND.register(command -> {
            String normalized = command.trim().toLowerCase();
            if (normalized.equals("ah") || normalized.startsWith("ah ")) {
                TrackerState.requestImmediateScan();
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            clientTick++;
            while (openDashboard.consumeClick()) {
                if (client.gui.screen() instanceof AuctionTrackerScreen) {
                    client.gui.setScreen(null);
                } else {
                    client.gui.setScreen(new AuctionTrackerScreen());
                }
            }
            // Reads only slots already delivered to this client by the server.
            if (TrackerState.shouldScan(clientTick)) {
                scanVisibleAuctionListings(client);
            }
        });
    }

    /**
     * Checks the currently loaded Auction House listings while its screen is open.
     * It never sends commands, changes pages, clicks slots, or performs market actions.
     * The server may paginate results, so this cannot represent listings not yet sent to the client.
     */
    private static void scanVisibleAuctionListings(Minecraft client) {
        if (client.player == null || client.gui.screen() == null) return;

        String title = client.gui.screen().getTitle().getString().toLowerCase();
        if (!title.contains("auction") && !title.equals("ah")) return;

        Map<TrackerState.TrackedItem, Long> foundLowest = new EnumMap<>(TrackerState.TrackedItem.class);
        Map<TrackerState.TrackedItem, Integer> counts = new EnumMap<>(TrackerState.TrackedItem.class);

        int inspected = 0;
        for (var slot : client.player.containerMenu.slots) {
            if (inspected++ >= 54) break;
            ItemStack stack = slot.getItem();
            if (stack.isEmpty()) continue;

            String registryPath = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            String searchable = stack.getHoverName().getString() + " " + stack.getComponents();

            for (TrackerState.TrackedItem item : TrackerState.TrackedItem.values()) {
                if (!TrackerState.isEnabled(item) || !registryPath.equals(item.registryPath)) continue;

                Matcher matcher = PRICE_PATTERN.matcher(searchable);
                Long price = null;
                while (matcher.find()) {
                    try {
                        long parsed = Long.parseLong(matcher.group(1).replace(",", ""));
                        if (parsed > 0 && (price == null || parsed < price)) price = parsed;
                    } catch (NumberFormatException ignored) {
                        // Ignore malformed display text; never guess a price.
                    }
                }

                if (price != null) {
                    counts.merge(item, 1, Integer::sum);
                    foundLowest.merge(item, price, Math::min);
                }
            }
        }

        for (TrackerState.TrackedItem item : TrackerState.TrackedItem.values()) {
            TrackerState.updateListingCount(item, counts.getOrDefault(item, 0));
            Long price = foundLowest.get(item);
            if (price != null) TrackerState.record(item, price, counts.getOrDefault(item, 0));
        }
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
        int panelWidth = 218;
        int panelHeight = 25 + visibleItems * 15;
        int x = Math.max(4, width - panelWidth - 12);
        int y = Math.max(4, height / 2 - panelHeight / 2);

        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(TrackerState.hudScale, TrackerState.hudScale);
        graphics.fill(0, 0, panelWidth, panelHeight, 0xE6111C2B);
        graphics.fill(0, 0, panelWidth, 2, 0xFF42D6B5);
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
}
