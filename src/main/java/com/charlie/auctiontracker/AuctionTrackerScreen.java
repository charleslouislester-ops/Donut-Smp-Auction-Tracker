package com.charlie.auctiontracker;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class AuctionTrackerScreen extends Screen {
    private static final int BASE_PANEL_WIDTH = 430;
    private static final int BASE_PANEL_HEIGHT = 280;

    public AuctionTrackerScreen() {
        super(Component.literal("DonutSMP Auction Tracker"));
    }

    private int scaled(float value) {
        return Math.round(value * TrackerState.dashboardScale);
    }

    private int panelWidth() {
        return scaled(BASE_PANEL_WIDTH);
    }

    private int panelHeight() {
        return scaled(BASE_PANEL_HEIGHT);
    }

    @Override
    protected void init() {
        int left = (this.width - panelWidth()) / 2;
        int top = (this.height - panelHeight()) / 2;

        int index = 0;
        for (TrackerState.TrackedItem item : TrackerState.TrackedItem.values()) {
            final TrackerState.TrackedItem selected = item;
            int x = left + scaled(22 + index * 132);
            addRenderableWidget(Button.builder(
                    Component.literal(TrackerState.isEnabled(item) ? "TRACK: ON" : "TRACK: OFF"),
                    button -> {
                        TrackerState.toggle(selected);
                        button.setMessage(Component.literal(TrackerState.isEnabled(selected) ? "TRACK: ON" : "TRACK: OFF"));
                    })
                .bounds(x, top + scaled(78), scaled(122), scaled(20))
                .build());

            addRenderableWidget(Button.builder(
                    Component.literal("HUD: " + (TrackerState.isHudVisible(item) ? "ON" : "OFF")),
                    button -> {
                        TrackerState.toggleHud(selected);
                        button.setMessage(Component.literal("HUD: " + (TrackerState.isHudVisible(selected) ? "ON" : "OFF")));
                    })
                .bounds(x, top + scaled(99), scaled(122), scaled(18))
                .build());
            index++;
        }

        addRenderableWidget(Button.builder(
                Component.literal("HUD: " + (TrackerState.hudEnabled ? "ON" : "OFF")),
                button -> {
                    TrackerState.hudEnabled = !TrackerState.hudEnabled;
                    button.setMessage(Component.literal("HUD: " + (TrackerState.hudEnabled ? "ON" : "OFF")));
                })
            .bounds(left + scaled(22), top + scaled(212), scaled(88), scaled(20)).build());

        addRenderableWidget(Button.builder(Component.literal("HUD size −"), button -> {
            TrackerState.hudScale = Math.max(0.65f, TrackerState.hudScale - 0.1f);
        }).bounds(left + scaled(118), top + scaled(212), scaled(82), scaled(20)).build());

        addRenderableWidget(Button.builder(Component.literal("HUD size +"), button -> {
            TrackerState.hudScale = Math.min(1.6f, TrackerState.hudScale + 0.1f);
        }).bounds(left + scaled(206), top + scaled(212), scaled(82), scaled(20)).build());

        addRenderableWidget(Button.builder(Component.literal("Dashboard −"), button -> {
            TrackerState.dashboardScale = Math.max(0.70f, TrackerState.dashboardScale - 0.05f);
            this.rebuildWidgets();
        }).bounds(left + scaled(294), top + scaled(212), scaled(62), scaled(20)).build());

        addRenderableWidget(Button.builder(Component.literal("Dashboard +"), button -> {
            TrackerState.dashboardScale = Math.min(1.30f, TrackerState.dashboardScale + 0.05f);
            this.rebuildWidgets();
        }).bounds(left + scaled(362), top + scaled(212), scaled(62), scaled(20)).build());

        // Arrow controls move the HUD in 12-pixel steps. The HUD stays inside the screen.
        addRenderableWidget(Button.builder(Component.literal("←"), button -> {
            TrackerState.hudOffsetX -= 12;
        }).bounds(left + scaled(22), top + scaled(234), scaled(38), scaled(20)).build());

        addRenderableWidget(Button.builder(Component.literal("↑"), button -> {
            TrackerState.hudOffsetY -= 12;
        }).bounds(left + scaled(64), top + scaled(234), scaled(38), scaled(20)).build());

        addRenderableWidget(Button.builder(Component.literal("↓"), button -> {
            TrackerState.hudOffsetY += 12;
        }).bounds(left + scaled(106), top + scaled(234), scaled(38), scaled(20)).build());

        addRenderableWidget(Button.builder(Component.literal("→"), button -> {
            TrackerState.hudOffsetX += 12;
        }).bounds(left + scaled(148), top + scaled(234), scaled(38), scaled(20)).build());

        addRenderableWidget(Button.builder(Component.literal("Center HUD"), button -> {
            TrackerState.hudOffsetX = 0;
            TrackerState.hudOffsetY = 0;
        }).bounds(left + scaled(190), top + scaled(234), scaled(82), scaled(20)).build());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int left = (this.width - panelWidth()) / 2;
        int top = (this.height - panelHeight()) / 2;
        graphics.fill(0, 0, this.width, this.height, 0x99060B14);
        graphics.pose().pushMatrix();
        graphics.pose().translate(left, top);
        graphics.pose().scale(TrackerState.dashboardScale, TrackerState.dashboardScale);
        graphics.fill(0, 0, BASE_PANEL_WIDTH, BASE_PANEL_HEIGHT, 0xFF111C2B);
        graphics.fill(0, 0, BASE_PANEL_WIDTH, 3, 0xFF42D6B5);
        graphics.fill(12, 42, BASE_PANEL_WIDTH - 12, 43, 0xFF2A3B50);
        for (int i = 0; i < TrackerState.TrackedItem.values().length; i++) {
            int x = 22 + i * 132;
            graphics.fill(x, 120, x + 122, 194, 0xFF1B2A3D);
        }
        graphics.pose().popMatrix();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        int left = (this.width - panelWidth()) / 2;
        int top = (this.height - panelHeight()) / 2;

        graphics.pose().pushMatrix();
        graphics.pose().translate(left, top);
        graphics.pose().scale(TrackerState.dashboardScale, TrackerState.dashboardScale);

        graphics.text(this.font, Component.literal("DONUTSMP  /  AUCTION TRACKER"), 20, 17, 0xFFFFFFFF, true);
        graphics.text(this.font, Component.literal("LIVE OBSERVATIONS"), 22, 55, 0xFF75DCC7, true);
        graphics.text(this.font, Component.literal("Track data and HUD visibility separately for each item."), 22, 68, 0xFFB8C6D8, false);

        int index = 0;
        for (TrackerState.TrackedItem item : TrackerState.TrackedItem.values()) {
            int x = 22 + index * 132;
            TrackerState.PriceData data = TrackerState.data(item);
            graphics.fill(x, 120, x + 122, 194, 0xFF1B2A3D);
            graphics.text(this.font, Component.literal(item.displayName), x + 8, 126, 0xFFEAF2FA, false);
            graphics.text(this.font, Component.literal(TrackerState.priceText(item)), x + 8, 144, 0xFF42D6B5, true);
            graphics.text(this.font, Component.literal(data.observedListings + " listings seen"), x + 8, 160, 0xFF9AAEC3, false);
            String surge = TrackerState.surgeText(item);
            if (!surge.isEmpty()) {
                graphics.text(this.font, Component.literal(surge), x + 8, 174, 0xFFFF8B72, true);
            }
            drawMiniGraph(graphics, data.history, x + 8, 183, 104, 9);
            index++;
        }

        graphics.text(this.font, Component.literal("HUD SETTINGS"), 22, 198, 0xFF75DCC7, true);
        graphics.text(this.font, Component.literal("Use the arrow buttons below to move the HUD; Center HUD resets it."), 22, 260, 0xFF9AAEC3, false);
        graphics.text(this.font, Component.literal("Open the Auction House with /ah and leave its listings screen open."), 22, 272, 0xFFFFD38A, false);
        graphics.pose().popMatrix();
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
