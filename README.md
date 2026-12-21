# DonutSMP Auction Tracker

A client-side Fabric mod for Minecraft Java 26.3.

## Intended behaviour

- Press **U** to open the tracker dashboard.
- Track Elytra, Netherite Ingot, and Netherite Block.
- Show the lowest price among listings the client has actually observed in the in-game Auction House.
- Provide a configurable HUD and a local graph built only from observations made after the mod is installed.

## Important limitations

This mod is intended to be **read-only**. It must never buy, sell, bid, spend currency, send Auction House commands, or automate clicks/interactions.

The player must open and search the Auction House manually. The mod can only report listings present in the client data it can observe; it must not imply that a partial page or search is the entire market. It must not use third-party DonutSMP price websites or invent historical data.

## Build target

- Minecraft Java: 26.3
- Fabric Loader: 0.20.1
- Java: 25
- Fabric API: 0.170.0+26.3

The project scaffold and implementation are being developed. Features are not considered complete until they are implemented and tested in-game.
