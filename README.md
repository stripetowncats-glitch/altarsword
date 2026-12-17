# SwordAltar — Paper 1.21.11

A Paper plugin (not a Fabric mod) that lets an admin spawn a magical sword-crafting altar. **No altars, structures, or swords generate naturally.**

## Features

- `/swordaltar spawn` creates an altar a few blocks in front of the player, but only when its 5×5 build area is clear.
- Right-click the enchanting-table core to open a custom crafting menu.
- Craft five swords using rare materials.
- Each craft runs a 5-second forging sequence: a floating sword rotates and bobs above the altar while a colored particle ring, rising spiral, themed particles, and sound cues play.
- Each sword has its own particle color and combat effect.
- Altar locations are saved in `plugins/SwordAltar/config.yml` and loaded again on server startup.
- `/swordaltar remove` removes the closest registered altar within 12 blocks.
- `/swordaltar reload` reloads the saved altar list.

## Commands

- `/swordaltar spawn` — spawn an altar (operator by default).
- `/swordaltar remove` — remove the nearest altar within 12 blocks.
- `/swordaltar reload` — reload config.

## Sword recipes

| Sword | Ingredients | On-hit effect |
|---|---|---|
| Inferno Blade | 1 Netherite Ingot, 16 Blaze Rods, 8 Magma Cream, 4 Fire Charges | Burns the target |
| Frostbite | 1 Netherite Ingot, 32 Packed Ice, 8 Blue Ice, 4 Diamonds | Slowness and snow particles |
| Void Reaper | 1 Netherite Ingot, 16 Ender Pearls, 8 Crying Obsidian, 1 Echo Shard | Bonus damage and void particles |
| Nature's Wrath | 1 Netherite Ingot, 16 Emeralds, 8 Poisonous Potatoes, 2 Golden Apples | Poison II and heals the wielder |
| Thunderstrike | 1 Netherite Ingot, 8 Lightning Rods, 32 Copper Ingots, 16 Amethyst Shards | Bonus damage and visual lightning |

All outputs are marked, unbreakable Netherite Swords with Sharpness V and Unbreaking III. The GUI displays the required ingredients.

## Build on GitHub (no local Gradle needed)

1. Create a new GitHub repository.
2. Upload the contents of this folder, keeping the `.github/workflows/build.yml` path intact.
3. Open the repository's **Actions** tab.
4. Select **Build SwordAltar** and run it, or push a commit to trigger the build.
5. Open the completed workflow run and download the artifact named `SwordAltar-Paper-1.21.11`.
6. Put `SwordAltar-1.0.0.jar` from the downloaded artifact into your Paper server's `plugins` folder, then restart the server.

## Requirements and notes

- Requires a Paper 1.21.11 server and Java 21.
- The GitHub build retrieves the Paper API from PaperMC's Maven repository.
- The plugin assigns custom item model IDs (`swordaltar:inferno`, `swordaltar:frostbite`, `swordaltar:void`, `swordaltar:nature`, `swordaltar:thunder`). Install the matching **SwordAltar Resource Pack** on every client to see the five custom sword designs. Without the pack, swords still work but use the vanilla Netherite Sword appearance.
- Back up your world before testing plugins that place blocks.


## Matching resource pack

Use the separate `SwordAltar-Resource-Pack-1.21.11.zip` with this updated plugin. Enable it in Options → Resource Packs, or host it and configure your Paper server's resource-pack URL for all players.
