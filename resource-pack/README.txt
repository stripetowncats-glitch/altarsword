# SwordAltar Resource Pack — Java 1.21.11

This pack supplies the custom item models and textures for the five SwordAltar plugin weapons.

## Important: matching plugin build

Use the updated SwordAltar plugin source/build supplied alongside this pack. The updated plugin assigns these item model IDs to sword items:

- `swordaltar:inferno`
- `swordaltar:frostbite`
- `swordaltar:void`
- `swordaltar:nature`
- `swordaltar:thunder`

A resource pack alone cannot identify the plugin's private PersistentDataContainer tag. The plugin must set the Minecraft `item_model` component; the updated source does that.

## Install in your client

1. Put `SwordAltar-Resource-Pack-1.21.11.zip` into your `.minecraft/resourcepacks` folder.
2. Open Minecraft Java 1.21.11 → Options → Resource Packs.
3. Move **SwordAltar: Five Legendary Swords** to the Enabled column.
4. Join the Paper server and craft a sword at the altar.

## Server-wide distribution

For every player to see the custom models, each client must enable this pack, or the server owner can host the ZIP at a direct HTTPS download URL and configure the server's resource-pack URL and SHA-1 in `server.properties`.

## Contents

- Five custom 32×32 pixel-art sword textures.
- Five custom 1.21.11 item model definitions.
- Five handheld item models.
- Pack icon and metadata for resource pack format 75.0.
