# DonutSMP Auction Tracker

A client-side, read-only Fabric mod for Minecraft Java 26.3.

## Features in this build

- Press **U** in-game to open the dashboard.
- Toggle tracking for Elytra, Netherite Ingot, and Netherite Block.
- View the lowest price and number of matching listings observed in the currently open Auction House screen.
- Show or hide the HUD, resize it, and move it with the arrow controls.
- Display a small history graph. Price samples are saved locally in the Minecraft config folder and only begin accumulating when the mod observes listings.

## Read-only behaviour and limitations

- The mod does not send Auction House commands, click listing slots, buy, sell, bid, or spend currency.
- Open and search the Auction House manually. The mod only reads item stacks already present in the client-side menu.
- It checks up to the first 54 menu slots and looks for price text in the displayed item components. If DonutSMP changes its GUI title, item layout, or price formatting, some listings may not be recognized until the parser is updated.
- Results are only the listings visible to the client in the current screen/page/search. They are not a guaranteed complete market-wide price.
- No third-party DonutSMP price websites are used. No historical prices are fabricated.

## Build target

- Minecraft Java: 26.3
- Fabric Loader: 0.20.1
- Java: 25
- Fabric API: 0.170.0+26.3

## Installation

1. Install Fabric Loader for Minecraft 26.3.
2. Install Fabric API version 0.170.0+26.3 for Minecraft 26.3.
3. Download the **donutsmp-auction-tracker** artifact from the latest successful Build workflow in the repository's Actions tab.
4. Extract the artifact ZIP and copy the regular mod JAR (not the sources JAR) into your Minecraft mods folder.
5. Launch the Fabric 26.3 profile and press **U** in-game.

The automated Gradle build has succeeded. The mod still needs live in-game testing on DonutSMP to confirm the server's exact Auction House item lore and price formatting.