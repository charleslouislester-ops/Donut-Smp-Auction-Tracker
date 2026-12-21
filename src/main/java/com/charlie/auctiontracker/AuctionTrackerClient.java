package com.charlie.auctiontracker;

import net.fabricmc.api.ClientModInitializer;

public final class AuctionTrackerClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Client-only features will be registered here.
        // The tracker must remain passive and read-only.
    }
}
