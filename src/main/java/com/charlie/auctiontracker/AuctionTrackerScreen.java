package com.charlie.auctiontracker;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class AuctionTrackerScreen extends Screen {
    private static final int PANEL_WIDTH = 430;
    private static final int PANEL_HEIGHT = 280;

    public AuctionTrackerScreen() {
        super(Component.literal("DonutSMP Auction Tracker"));
    }

    @Override
    protected void init() {
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;

        int index = 0;
        for (TrackerState.TrackedItem item : TrackerState.TrackedItem.values()) {
            final TrackerState.TrackedItem selected = item;
            int x = left + 22 + index * 132;
            addRenderableWidget(Button.builder(
                    Component.literal((TrackerState.isEnabled(item) ? "TRACK: ON" : "TRACK: OFF")),
                    button -> {
                        TrackerState.toggle(selected);
                        button.setMessage(Component.literal(TrackerState.isEnabled(selected) ? "TRACK: ON" : "TRACK: OFF"));
                    })
                .bounds(x, top + 78, 122, 20)
                .build());

            addRenderableWidget(Button.builder(
                    Component.literal("HUD: " + (TrackerState.isHudVisible(item) ? "ON" : "OFF")),
                    button -> {
                        TrackerState.toggleHud(selected);
                        button.setMessage(Component.literal("HUD: " + (TrackerState.isHudVisible(selected) ? "ON" : "OFF")));
                    })
                .bounds(x, top + 99, 122, 18)
                .build());
            index++;
        }

        addRenderableWidget(Button.builder(
                Component.literal("HUD: " + (TrackerState.hudEnabled ? "ON" : "OFF")),
                button -> {
                    TrackerState.hudEnabled = !TrackerState.hudEnabled;
                    button.setMessage(Component.literal("HUD: " + (TrackerState.hudEnabled ? "ON" : "OFF")));
                })
            .bounds(left + 22, top + 212, 88, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Size −"), button -> {
            TrackerState.hudScale = Math.max(0.65f, TrackerState.hudScale - 0.1f);
        }).bounds(left + 122, top + 212, 62, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Size +"), button -> {
            TrackerState.hudScale = Math.min(1.6f, TrackerState.hudScale + 0.1f);
        }).bounds(left + 190, top + 212, 62, 20).build());

        addRenderableWidget(Button.builder(Component.literal("←"), button -> TrackerState.hudOffsetX -= 12)
            .bounds(left + 265, top + 212, 28, 20).build());
        addRenderableWidget(Button.builder(Component.literal("→"), button -> TrackerState.hudOffsetX += 12)
            .bounds(left + 297, top + 212, 28, 20).build());
        addRenderableWidget(Button.builder(Component.literal("↑"), button -> TrackerState.hudOffsetY -= 12)
            .bounds(left + 329, top + 212, 28, 20).build());
        addRenderableWidget(Button.builder(Component.literal("↓"), button -> TrackerState.hudOffsetY += 12)
            .bounds(left + 361, top + 212, 28, 20).build());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        graphics.fill(0, 0, this.width, this.height, 0x99060B14);
        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xFF111C2B);
        graphics.fill(left, top, left + PANEL_WIDTH, top + 3, 0xFF42D6B5);
        graphics.fill(left + 12, top + 42, left + PANEL_WIDTH - 12, top + 43, 0xFF2A3B50);
        for (int i = 0; i < TrackerState.TrackedItem.values().length; i++) {
            int x = left + 22 + i * 132;
            graphics.fill(x, top + 120, x + 122, top + 194, 0xFF1B2A3D);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;

        graphics.text(this.font, Component.literal("DONUTSMP  /  AUCTION TRACKER"), left + 20, top + 17, 0xFFFFFFFF, true);
        graphics.text(this.font, Component.literal("LIVE OBSERVATIONS"), left + 22, top + 55, 0xFF75DCC7, true);
        graphics.text(this.font, Component.literal("Track data and HUD visibility separately for each item."), left + 22, top + 68, 0xFFB8C6D8, false);

        int index = 0;
        for (TrackerState.TrackedItem item : TrackerState.TrackedItem.values()) {
            int x = left + 22 + index * 132;
            TrackerState.PriceData data = TrackerState.data(item);
            graphics.fill(x, top + 120, x + 122, top + 194, 0xFF1B2A3D);
            graphics.text(this.font, Component.literal(item.displayName), x + 8, top + 126, 0xFFEAF2FA, false);
            graphics.text(this.font, Component.literal(TrackerState.priceText(item)), x + 8, top + 144, 0xFF42D6B5, true);
            graphics.text(this.font, Component.literal(data.observedListings + " listings seen"), x + 8, top + 160, 0xFF9AAEC3, false);
            String surge = TrackerState.surgeText(item);
            if (!surge.isEmpty()) {
                graphics.text(this.font, Component.literal(surge), x + 8, top + 174, 0xFFFF8B72, true);
            }
            drawMiniGraph(graphics, data.history, x + 8, top + 183, 104, 9);
            index++;
        }

        graphics.text(this.font, Component.literal("HUD SETTINGS"), left + 22, top + 198, 0xFF75DCC7, true);
        graphics.text(this.font, Component.literal("Move with arrows; resize with Size − / +."), left + 22, top + 239, 0xFF9AAEC3, false);
        graphics.text(this.font, Component.literal("Auto-reads listings loaded by the game while the Auction House is open."), left + 22, top + 255, 0xFFFFD38A, false);
        graphics.text(this.font, Component.literal("Surge alert = 10%+ rise between consecutive recorded lowest prices."), left + 22, top + 267, 0xFF9AAEC3, false);
    }

    private static void drawMiniGraph(GuiGraphicsExtractor graphics, Iterable<TrackerState.Sample> history,
                                      int x, int y, int width, int height) {
        List<TrackerState.Sample> samples = new ArrayList<>();
        history.forEach(samples::add);
        if (samples.isEmpty()) {
            graphics.text(net.minecraft.client.Minecraft.getInstance().font,
                    Component.literal("Waiting for data"), x, y, 0xFF72869B, false);
            return;
        }

        long min = samples.stream().mapToLong(TrackerState.Sample::price).min().orElse(0);
        long max = samples.stream().mapToLong(TrackerState.Sample::price).max().orElse(min);
        long range = Math.max(1, max - min);
        for (int i = 0; i < samples.size(); i++) {
            int px = x + (samples.size() == 1 ? 0 : i * (width - 3) / (samples.size() - 1));
            int py = y + height - 3 - (int) ((samples.get(i).price() - min) * (height - 5) / range);
            graphics.fill(px, py, px + 3, py + 3, 0xFF42D6B5);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
