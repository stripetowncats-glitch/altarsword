package com.arcmods.swordaltar;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.UUID;

public final class SwordAltarPlugin extends JavaPlugin implements Listener, CommandExecutor, TabCompleter {
    private static final int[] SWORD_SLOTS = {10, 12, 14, 16, 22};
    private static final String PREFIX = ChatColor.DARK_PURPLE + "[Sword Altar] " + ChatColor.RESET;

    private static final List<SwordDefinition> SWORDS = List.of(
            new SwordDefinition("inferno", "Inferno Blade", Material.BLAZE_POWDER,
                    ChatColor.RED, Color.fromRGB(255, 75, 25), "Sets enemies ablaze.", Map.of(
                    Material.NETHERITE_INGOT, 1, Material.BLAZE_ROD, 16,
                    Material.MAGMA_CREAM, 8, Material.FIRE_CHARGE, 4)),
            new SwordDefinition("frostbite", "Frostbite", Material.BLUE_ICE,
                    ChatColor.AQUA, Color.fromRGB(80, 220, 255), "Chills and slows enemies.", Map.of(
                    Material.NETHERITE_INGOT, 1, Material.PACKED_ICE, 32,
                    Material.BLUE_ICE, 8, Material.DIAMOND, 4)),
            new SwordDefinition("void", "Void Reaper", Material.ENDER_EYE,
                    ChatColor.DARK_PURPLE, Color.fromRGB(150, 55, 255), "Strikes with unstable void energy.", Map.of(
                    Material.NETHERITE_INGOT, 1, Material.ENDER_PEARL, 16,
                    Material.CRYING_OBSIDIAN, 8, Material.ECHO_SHARD, 1)),
            new SwordDefinition("nature", "Nature's Wrath", Material.EMERALD,
                    ChatColor.GREEN, Color.fromRGB(70, 255, 110), "Poisons enemies and restores health.", Map.of(
                    Material.NETHERITE_INGOT, 1, Material.EMERALD, 16,
                    Material.POISONOUS_POTATO, 8, Material.GOLDEN_APPLE, 2)),
            new SwordDefinition("thunder", "Thunderstrike", Material.LIGHTNING_ROD,
                    ChatColor.YELLOW, Color.fromRGB(255, 235, 70), "Calls a harmless visual lightning strike on hit.", Map.of(
                    Material.NETHERITE_INGOT, 1, Material.LIGHTNING_ROD, 8,
                    Material.COPPER_INGOT, 32, Material.AMETHYST_SHARD, 16))
    );

    private final Map<String, Location> altars = new LinkedHashMap<>();
    private final Set<ItemDisplay> activeDisplays = new HashSet<>();
    private final Set<UUID> craftingPlayers = new HashSet<>();
    private NamespacedKey swordKey;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        swordKey = new NamespacedKey(this, "sword_id");
        loadAltars();
        getServer().getPluginManager().registerEvents(this, this);

        PluginCommand command = getCommand("swordaltar");
        if (command != null) {
            command.setExecutor(this);
            command.setTabCompleter(this);
        }

        startAmbientAltarEffects();
        getLogger().info("SwordAltar enabled. No altars or swords are generated naturally.");
    }

    @Override
    public void onDisable() {
        for (ItemDisplay display : new HashSet<>(activeDisplays)) {
            if (display.isValid()) display.remove();
        }
        activeDisplays.clear();
        saveAltars();
    }

    // -------------------- Commands --------------------

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(PREFIX + ChatColor.LIGHT_PURPLE + "/swordaltar spawn " + ChatColor.GRAY + "- spawn an altar");
            sender.sendMessage(PREFIX + ChatColor.LIGHT_PURPLE + "/swordaltar remove " + ChatColor.GRAY + "- remove the closest altar");
            sender.sendMessage(PREFIX + ChatColor.LIGHT_PURPLE + "/swordaltar reload " + ChatColor.GRAY + "- reload saved settings");
            return true;
        }

        if (!sender.hasPermission("swordaltar.admin")) {
            sender.sendMessage(PREFIX + ChatColor.RED + "You don't have permission to do that.");
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "spawn" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(PREFIX + "Only a player can spawn an altar.");
                    return true;
                }
                Location altar = spawnAltar(player);
                if (altar == null) {
                    player.sendMessage(PREFIX + ChatColor.RED + "Clear a 5x5 area in front of you and try again.");
                } else {
                    player.sendMessage(PREFIX + ChatColor.GREEN + "Altar created! Right-click its enchanting-table core.");
                }
                return true;
            }
            case "remove" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(PREFIX + "Only a player can remove an altar.");
                    return true;
                }
                Location nearest = findNearestAltar(player.getLocation(), 12.0);
                if (nearest == null) {
                    player.sendMessage(PREFIX + ChatColor.RED + "There is no registered altar within 12 blocks.");
                } else {
                    removeAltar(nearest);
                    player.sendMessage(PREFIX + ChatColor.GREEN + "Altar removed.");
                }
                return true;
            }
            case "reload" -> {
                reloadConfig();
                loadAltars();
                sender.sendMessage(PREFIX + ChatColor.GREEN + "Config and saved altar locations reloaded.");
                return true;
            }
            default -> {
                sender.sendMessage(PREFIX + ChatColor.RED + "Usage: /swordaltar <spawn|remove|reload>");
                return true;
            }
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return Arrays.asList("spawn", "remove", "reload").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        }
        return List.of();
    }

    // -------------------- Altar placement and persistence --------------------

    private Location spawnAltar(Player player) {
        Location playerLoc = player.getLocation();
        World world = playerLoc.getWorld();
        if (world == null) return null;

        var direction = playerLoc.getDirection().setY(0);
        if (direction.lengthSquared() < 0.01) direction.setZ(1);
        direction.normalize();

        int centerX = playerLoc.getBlockX() + (int) Math.round(direction.getX() * 3.0);
        int centerZ = playerLoc.getBlockZ() + (int) Math.round(direction.getZ() * 3.0);
        int floorY = playerLoc.getBlockY();

        // Only build into air so the command does not overwrite an existing build.
        for (int x = centerX - 2; x <= centerX + 2; x++) {
            for (int z = centerZ - 2; z <= centerZ + 2; z++) {
                if (!world.getBlockAt(x, floorY, z).isEmpty()
                        || !world.getBlockAt(x, floorY + 1, z).isEmpty()) {
                    return null;
                }
            }
        }

        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                Material floor = (Math.abs(x) == 2 && Math.abs(z) == 2)
                        ? Material.CRYING_OBSIDIAN : Material.POLISHED_BLACKSTONE_BRICKS;
                world.getBlockAt(centerX + x, floorY, centerZ + z).setType(floor, false);
            }
        }

        Location core = new Location(world, centerX, floorY + 1, centerZ);
        world.getBlockAt(centerX, floorY + 1, centerZ).setType(Material.ENCHANTING_TABLE, false);

        int[][] pedestals = {{-2, 0}, {2, 0}, {0, -2}, {0, 2}};
        for (int[] offset : pedestals) {
            world.getBlockAt(centerX + offset[0], floorY + 1, centerZ + offset[1])
                    .setType(Material.AMETHYST_BLOCK, false);
        }
        int[][] lanterns = {{-2, -1}, {-2, 1}, {2, -1}, {2, 1}};
        for (int[] offset : lanterns) {
            world.getBlockAt(centerX + offset[0], floorY + 1, centerZ + offset[1])
                    .setType(Material.SOUL_LANTERN, false);
        }

        altars.put(altarKey(core), core);
        saveAltars();
        world.playSound(core, Sound.BLOCK_BEACON_ACTIVATE, 1.0f, 0.8f);
        world.spawnParticle(Particle.PORTAL, core.clone().add(0.5, 0.7, 0.5), 70, 1.2, 0.5, 1.2, 0.1);
        return core;
    }

    private void removeAltar(Location core) {
        World world = core.getWorld();
        if (world == null) return;
        int cx = core.getBlockX();
        int cy = core.getBlockY();
        int cz = core.getBlockZ();

        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                Block floor = world.getBlockAt(cx + x, cy - 1, cz + z);
                if (floor.getType() == Material.POLISHED_BLACKSTONE_BRICKS
                        || floor.getType() == Material.CRYING_OBSIDIAN) {
                    floor.setType(Material.AIR, false);
                }
                Block top = world.getBlockAt(cx + x, cy, cz + z);
                Material type = top.getType();
                if (type == Material.ENCHANTING_TABLE || type == Material.AMETHYST_BLOCK
                        || type == Material.SOUL_LANTERN) {
                    top.setType(Material.AIR, false);
                }
            }
        }
        altars.remove(altarKey(core));
        saveAltars();
        world.playSound(core, Sound.BLOCK_BEACON_DEACTIVATE, 0.8f, 0.8f);
    }

    private Location findNearestAltar(Location from, double range) {
        Location nearest = null;
        double best = range * range;
        for (Location altar : altars.values()) {
            if (altar.getWorld() == null || from.getWorld() == null
                    || !altar.getWorld().getUID().equals(from.getWorld().getUID())) continue;
            double distance = altar.distanceSquared(from);
            if (distance <= best) {
                best = distance;
                nearest = altar;
            }
        }
        return nearest;
    }

    private String altarKey(Location location) {
        return location.getWorld().getName() + ";" + location.getBlockX() + ";"
                + location.getBlockY() + ";" + location.getBlockZ();
    }

    private void loadAltars() {
        altars.clear();
        for (String saved : getConfig().getStringList("altars")) {
            String[] parts = saved.split(";");
            if (parts.length != 4) continue;
            World world = Bukkit.getWorld(parts[0]);
            if (world == null) continue;
            try {
                Location location = new Location(world, Integer.parseInt(parts[1]),
                        Integer.parseInt(parts[2]), Integer.parseInt(parts[3]));
                altars.put(altarKey(location), location);
            } catch (NumberFormatException ignored) {
                getLogger().warning("Skipping invalid saved altar location: " + saved);
            }
        }
    }

    private void saveAltars() {
        List<String> saved = new ArrayList<>();
        for (Location location : altars.values()) {
            if (location.getWorld() != null) saved.add(altarKey(location));
        }
        getConfig().set("altars", saved);
        saveConfig();
    }

    // -------------------- Altar menu and recipes --------------------

    @EventHandler(ignoreCancelled = true)
    public void onAltarInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Block clicked = event.getClickedBlock();
        if (clicked == null) return;
        Location location = clicked.getLocation();
        if (!altars.containsKey(altarKey(location))) return;

        event.setCancelled(true);
        openMenu(event.getPlayer(), location);
    }

    private void openMenu(Player player, Location altar) {
        AltarMenu holder = new AltarMenu(altar);
        Inventory inventory = Bukkit.createInventory(holder, 27, ChatColor.DARK_PURPLE + "✦ Sword Altar ✦");
        holder.setInventory(inventory);

        ItemStack border = new ItemStack(Material.PURPLE_STAINED_GLASS_PANE);
        ItemMeta borderMeta = border.getItemMeta();
        if (borderMeta != null) {
            borderMeta.setDisplayName(" ");
            border.setItemMeta(borderMeta);
        }
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            if (slot < 9 || slot >= 18 || slot % 9 == 0 || slot % 9 == 8) inventory.setItem(slot, border);
        }

        for (int i = 0; i < SWORDS.size(); i++) {
            inventory.setItem(SWORD_SLOTS[i], createMenuIcon(SWORDS.get(i)));
        }
        player.openInventory(inventory);
        player.playSound(player.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 0.7f, 1.2f);
    }

    private ItemStack createMenuIcon(SwordDefinition sword) {
        ItemStack item = new ItemStack(Material.NETHERITE_SWORD);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setItemModel(new NamespacedKey(this, sword.id()));
            meta.setDisplayName(sword.color() + ChatColor.BOLD.toString() + sword.name());
            List<String> lore = new ArrayList<>();
            lore.add(ChatColor.GRAY + sword.ability());
            lore.add("");
            lore.add(ChatColor.GOLD + "Required materials:");
            for (Map.Entry<Material, Integer> ingredient : sword.ingredients().entrySet()) {
                lore.add(ChatColor.GRAY + "• " + ChatColor.WHITE + ingredient.getValue() + "x "
                        + prettyMaterial(ingredient.getKey()));
            }
            lore.add("");
            lore.add(ChatColor.GREEN + "Click to begin the forging ritual");
            meta.setLore(lore);
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            item.setItemMeta(meta);
        }
        return item;
    }

    @EventHandler(ignoreCancelled = true)
    public void onMenuClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof AltarMenu menu)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;

        int slot = event.getRawSlot();
        for (int i = 0; i < SWORD_SLOTS.length; i++) {
            if (SWORD_SLOTS[i] == slot) {
                beginCrafting(player, SWORDS.get(i), menu.altar());
                return;
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onMenuDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof AltarMenu) event.setCancelled(true);
    }

    private void beginCrafting(Player player, SwordDefinition sword, Location altar) {
        if (!craftingPlayers.add(player.getUniqueId())) {
            player.sendMessage(PREFIX + ChatColor.RED + "You are already forging a sword.");
            return;
        }

        if (!hasIngredients(player, sword)) {
            craftingPlayers.remove(player.getUniqueId());
            player.sendMessage(PREFIX + ChatColor.RED + "You don't have all the required materials.");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.8f, 0.7f);
            return;
        }

        takeIngredients(player, sword);
        player.closeInventory();
        player.sendMessage(PREFIX + sword.color() + "The altar has accepted your offering. The forging begins...");
        startForgingAnimation(player.getUniqueId(), sword, altar);
    }

    private boolean hasIngredients(Player player, SwordDefinition sword) {
        for (Map.Entry<Material, Integer> ingredient : sword.ingredients().entrySet()) {
            if (!player.getInventory().containsAtLeast(new ItemStack(ingredient.getKey()), ingredient.getValue())) {
                return false;
            }
        }
        return true;
    }

    private void takeIngredients(Player player, SwordDefinition sword) {
        for (Map.Entry<Material, Integer> ingredient : sword.ingredients().entrySet()) {
            int remaining = ingredient.getValue();
            for (int slot = 0; slot < player.getInventory().getSize() && remaining > 0; slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (stack == null || stack.getType() != ingredient.getKey()) continue;
                int removed = Math.min(remaining, stack.getAmount());
                remaining -= removed;
                int nextAmount = stack.getAmount() - removed;
                if (nextAmount <= 0) player.getInventory().setItem(slot, null);
                else stack.setAmount(nextAmount);
            }
        }
    }

    // -------------------- Forging animation --------------------

    private void startForgingAnimation(UUID playerId, SwordDefinition sword, Location altar) {
        World world = altar.getWorld();
        if (world == null) {
            craftingPlayers.remove(playerId);
            return;
        }

        Location displayLocation = altar.clone().add(0.5, 1.25, 0.5);
        ItemDisplay display = world.spawn(displayLocation, ItemDisplay.class);
        display.setItemStack(createSwordItem(sword));
        display.setBillboard(org.bukkit.entity.Display.Billboard.FIXED);
        display.setGravity(false);
        display.setPersistent(false);
        display.setGlowing(true);
        display.setGlowColorOverride(sword.particleColor());
        activeDisplays.add(display);

        new BukkitRunnable() {
            private int tick = 0;

            @Override
            public void run() {
                if (!display.isValid() || altar.getWorld() == null) {
                    finish(false);
                    return;
                }

                double bob = Math.sin(tick * 0.13) * 0.16;
                Location next = altar.clone().add(0.5, 1.25 + bob, 0.5);
                next.setYaw(tick * 5.0f);
                display.teleport(next);
                drawForgingParticles(altar, sword, tick);

                if (tick % 20 == 0) {
                    world.playSound(altar, forgingSound(sword), 0.8f, 0.75f + (tick / 100.0f));
                }
                if (tick == 50) {
                    world.spawnParticle(Particle.ENCHANT, altar.clone().add(0.5, 1.0, 0.5), 90, 1.0, 0.8, 1.0, 0.5);
                    world.playSound(altar, Sound.BLOCK_BEACON_POWER_SELECT, 1.0f, 1.2f);
                }

                if (tick >= 100) {
                    world.spawnParticle(Particle.EXPLOSION, altar.clone().add(0.5, 1.2, 0.5), 1);
                    world.spawnParticle(Particle.END_ROD, altar.clone().add(0.5, 1.0, 0.5), 45, 0.7, 0.8, 0.7, 0.08);
                    world.spawnParticle(Particle.DUST, altar.clone().add(0.5, 1.0, 0.5), 55,
                            0.8, 0.7, 0.8, new Particle.DustOptions(sword.particleColor(), 2.0f));
                    world.playSound(altar, Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.15f);
                    finish(true);
                    return;
                }
                tick++;
            }

            private void finish(boolean success) {
                cancel();
                activeDisplays.remove(display);
                if (display.isValid()) display.remove();
                craftingPlayers.remove(playerId);
                if (!success) return;

                ItemStack result = createSwordItem(sword);
                Player crafter = Bukkit.getPlayer(playerId);
                if (crafter != null && crafter.isOnline()) {
                    Map<Integer, ItemStack> leftovers = crafter.getInventory().addItem(result);
                    for (ItemStack leftover : leftovers.values()) {
                        world.dropItemNaturally(altar.clone().add(0.5, 1.0, 0.5), leftover);
                    }
                    crafter.sendMessage(PREFIX + ChatColor.GOLD + ChatColor.BOLD + "FORGED! "
                            + sword.color() + sword.name() + ChatColor.GOLD + " is yours.");
                } else {
                    world.dropItemNaturally(altar.clone().add(0.5, 1.0, 0.5), result);
                }
            }
        }.runTaskTimer(this, 0L, 1L);
    }

    private void drawForgingParticles(Location altar, SwordDefinition sword, int tick) {
        World world = altar.getWorld();
        if (world == null) return;
        Location center = altar.clone().add(0.5, 0.45, 0.5);
        Particle.DustOptions dust = new Particle.DustOptions(sword.particleColor(), 1.45f);
        double radius = 1.05 + 0.18 * Math.sin(tick * 0.10);

        for (int i = 0; i < 12; i++) {
            double angle = (Math.PI * 2.0 * i / 12.0) + tick * 0.075;
            Location point = center.clone().add(Math.cos(angle) * radius,
                    0.1 + 0.16 * Math.sin(tick * 0.12 + i), Math.sin(angle) * radius);
            world.spawnParticle(Particle.DUST, point, 2, dust);
            spawnSwordThemeParticle(world, sword, point);
        }

        if (tick % 4 == 0) {
            double spiralAngle = tick * 0.22;
            Location spiral = center.clone().add(Math.cos(spiralAngle) * 0.55,
                    0.25 + (tick % 30) * 0.035, Math.sin(spiralAngle) * 0.55);
            world.spawnParticle(Particle.END_ROD, spiral, 2, 0.02, 0.04, 0.02, 0.01);
            world.spawnParticle(Particle.DUST, spiral, 3, dust);
        }
    }

    private void spawnSwordThemeParticle(World world, SwordDefinition sword, Location point) {
        switch (sword.id()) {
            case "inferno" -> {
                world.spawnParticle(Particle.FLAME, point, 1);
                if (point.getBlockY() % 2 == 0) world.spawnParticle(Particle.LAVA, point, 1);
            }
            case "frostbite" -> world.spawnParticle(Particle.SNOWFLAKE, point, 1);
            case "void" -> world.spawnParticle(Particle.REVERSE_PORTAL, point, 2, 0.02, 0.02, 0.02, 0.02);
            case "nature" -> world.spawnParticle(Particle.HAPPY_VILLAGER, point, 1);
            case "thunder" -> world.spawnParticle(Particle.ELECTRIC_SPARK, point, 2, 0.03, 0.03, 0.03, 0.02);
            default -> world.spawnParticle(Particle.ENCHANT, point, 1);
        }
    }

    private Sound forgingSound(SwordDefinition sword) {
        return switch (sword.id()) {
            case "inferno" -> Sound.BLOCK_FURNACE_FIRE_CRACKLE;
            case "frostbite" -> Sound.BLOCK_GLASS_BREAK;
            case "void" -> Sound.BLOCK_PORTAL_AMBIENT;
            case "nature" -> Sound.BLOCK_AMETHYST_BLOCK_CHIME;
            case "thunder" -> Sound.BLOCK_BEACON_AMBIENT;
            default -> Sound.BLOCK_ENCHANTMENT_TABLE_USE;
        };
    }

    // -------------------- Sword items and combat effects --------------------

    private ItemStack createSwordItem(SwordDefinition sword) {
        ItemStack item = new ItemStack(Material.NETHERITE_SWORD);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setItemModel(new NamespacedKey(this, sword.id()));
            meta.setDisplayName(sword.color() + ChatColor.BOLD.toString() + sword.name());
            meta.setLore(List.of(
                    ChatColor.DARK_GRAY + "Legendary Altar Forged Weapon",
                    ChatColor.GRAY + sword.ability(),
                    ChatColor.DARK_PURPLE + "Forged at a Sword Altar"
            ));
            meta.addEnchant(Enchantment.SHARPNESS, 5, true);
            meta.addEnchant(Enchantment.UNBREAKING, 3, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ATTRIBUTES);
            meta.setUnbreakable(true);
            meta.getPersistentDataContainer().set(swordKey, PersistentDataType.STRING, sword.id());
            item.setItemMeta(meta);
        }
        return item;
    }

    private String getSwordId(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return null;
        return meta.getPersistentDataContainer().get(swordKey, PersistentDataType.STRING);
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onLegendarySwordHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker)) return;
        if (!(event.getEntity() instanceof LivingEntity target)) return;

        String id = getSwordId(attacker.getInventory().getItemInMainHand());
        if (id == null) return;
        Location hit = target.getLocation().add(0, 1.0, 0);
        World world = target.getWorld();

        switch (id) {
            case "inferno" -> {
                target.setFireTicks(Math.max(target.getFireTicks(), 100));
                world.spawnParticle(Particle.FLAME, hit, 22, 0.35, 0.4, 0.35, 0.04);
                world.spawnParticle(Particle.LAVA, hit, 3, 0.2, 0.2, 0.2, 0.0);
            }
            case "frostbite" -> {
                target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 1));
                world.spawnParticle(Particle.SNOWFLAKE, hit, 30, 0.45, 0.5, 0.45, 0.02);
                world.spawnParticle(Particle.CLOUD, hit, 10, 0.3, 0.3, 0.3, 0.01);
            }
            case "void" -> {
                event.setDamage(event.getDamage() + 3.0);
                world.spawnParticle(Particle.REVERSE_PORTAL, hit, 35, 0.35, 0.45, 0.35, 0.08);
                world.spawnParticle(Particle.PORTAL, hit, 18, 0.25, 0.3, 0.25, 0.02);
            }
            case "nature" -> {
                target.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 100, 1));
                attacker.setHealth(Math.min(attacker.getMaxHealth(), attacker.getHealth() + 2.0));
                world.spawnParticle(Particle.HAPPY_VILLAGER, hit, 18, 0.35, 0.4, 0.35, 0.02);
                world.spawnParticle(Particle.COMPOSTER, hit, 12, 0.3, 0.35, 0.3, 0.01);
            }
            case "thunder" -> {
                event.setDamage(event.getDamage() + 2.0);
                world.strikeLightningEffect(target.getLocation());
                world.spawnParticle(Particle.ELECTRIC_SPARK, hit, 35, 0.45, 0.5, 0.45, 0.08);
                world.spawnParticle(Particle.END_ROD, hit, 18, 0.25, 0.35, 0.25, 0.04);
            }
            default -> { }
        }
    }

    // -------------------- Ambient altar visuals --------------------

    private void startAmbientAltarEffects() {
        new BukkitRunnable() {
            private int ambientTicks = 0;

            @Override
            public void run() {
                ambientTicks += 20;
                for (Location altar : altars.values()) {
                    if (altar.getWorld() == null
                            || !altar.getWorld().isChunkLoaded(altar.getBlockX() >> 4, altar.getBlockZ() >> 4)) continue;
                    Location center = altar.clone().add(0.5, 0.25, 0.5);
                    altar.getWorld().spawnParticle(Particle.DUST, center, 4,
                            0.55, 0.08, 0.55,
                            new Particle.DustOptions(Color.fromRGB(155, 85, 255), 1.15f));
                    if (ambientTicks % 40 == 0) {
                        altar.getWorld().spawnParticle(Particle.ENCHANT, center, 8, 0.7, 0.3, 0.7, 0.4);
                    }
                }
            }
        }.runTaskTimer(this, 20L, 20L);
    }

    private String prettyMaterial(Material material) {
        String[] words = material.name().toLowerCase(Locale.ROOT).split("_");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (result.length() > 0) result.append(' ');
            result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return result.toString();
    }

    private static final class AltarMenu implements InventoryHolder {
        private final Location altar;
        private Inventory inventory;

        private AltarMenu(Location altar) {
            this.altar = altar.clone();
        }

        private Location altar() {
            return altar.clone();
        }

        private void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private record SwordDefinition(String id, String name, Material icon, ChatColor color,
                                   Color particleColor, String ability,
                                   Map<Material, Integer> ingredients) { }
}
