package de.neptun.rules;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Simple regions (full height) with flags and members. Menu: /nrg, selection with the region wand. */
public class Regions implements Listener {

    /** key, label, default (true = allowed) */
    private static final String[][] FLAGS = {
            {"build", "Build (break/place)", "false"},
            {"interact", "Interact (doors/chests)", "true"},
            {"pvp", "PvP", "true"},
            {"mobs", "Mob spawning", "true"},
            {"explosions", "Explosions", "false"}
    };

    private static boolean defaultOf(String key) {
        for (String[] f : FLAGS) {
            if (f[0].equals(key)) {
                return Boolean.parseBoolean(f[2]);
            }
        }
        return true;
    }

    static class Region {
        final String name;
        String world = "";
        int minX, maxX, minZ, maxZ;
        final Map<String, Boolean> flags = new HashMap<>();
        final Set<String> members = new LinkedHashSet<>();

        Region(String name) {
            this.name = name;
        }

        boolean contains(Location l) {
            return l.getWorld() != null && l.getWorld().getName().equals(world)
                    && l.getBlockX() >= minX && l.getBlockX() <= maxX
                    && l.getBlockZ() >= minZ && l.getBlockZ() <= maxZ;
        }

        boolean flag(String key) {
            Boolean b = flags.get(key);
            return b != null ? b : defaultOf(key);
        }
    }

    private final NeptunRules plugin;
    private final File file;
    private final Map<String, Region> regions = new LinkedHashMap<>();
    private final Map<UUID, Location> pos1 = new HashMap<>();
    private final Map<UUID, Location> pos2 = new HashMap<>();

    public Regions(NeptunRules plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "regions.yml");
        load();
    }

    // ---------------------------------------------------------------- storage

    private void load() {
        regions.clear();
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection sec = y.getConfigurationSection("regions");
        if (sec == null) {
            return;
        }
        for (String n : sec.getKeys(false)) {
            ConfigurationSection s = sec.getConfigurationSection(n);
            if (s == null) {
                continue;
            }
            Region r = new Region(n);
            r.world = s.getString("world", "");
            r.minX = s.getInt("minX");
            r.maxX = s.getInt("maxX");
            r.minZ = s.getInt("minZ");
            r.maxZ = s.getInt("maxZ");
            ConfigurationSection f = s.getConfigurationSection("flags");
            if (f != null) {
                for (String k : f.getKeys(false)) {
                    r.flags.put(k, f.getBoolean(k));
                }
            }
            for (String m : s.getStringList("members")) {
                r.members.add(m.toLowerCase(Locale.ROOT));
            }
            regions.put(n, r);
        }
    }

    private void save() {
        YamlConfiguration y = new YamlConfiguration();
        for (Region r : regions.values()) {
            String b = "regions." + r.name + ".";
            y.set(b + "world", r.world);
            y.set(b + "minX", r.minX);
            y.set(b + "maxX", r.maxX);
            y.set(b + "minZ", r.minZ);
            y.set(b + "maxZ", r.maxZ);
            for (Map.Entry<String, Boolean> en : r.flags.entrySet()) {
                y.set(b + "flags." + en.getKey(), en.getValue());
            }
            y.set(b + "members", new ArrayList<>(r.members));
        }
        try {
            file.getParentFile().mkdirs();
            y.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not save regions.yml: " + ex.getMessage());
        }
    }

    // ---------------------------------------------------------------- wand + selection

    public void giveWand(Player p) {
        ItemStack wand = Gui.item(Material.GOLDEN_AXE, "Region wand",
                "Left click a block: position 1", "Right click a block: position 2");
        p.getInventory().addItem(wand);
        p.sendMessage(Gui.gray("Select two corners with the wand, then open /nrg."));
    }

    private static boolean isWand(ItemStack it) {
        if (it == null || it.getType() != Material.GOLDEN_AXE || !it.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = it.getItemMeta();
        return meta.hasDisplayName()
                && PlainTextComponentSerializer.plainText().serialize(meta.displayName()).equals("Region wand");
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onWand(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND || e.getClickedBlock() == null || !isWand(e.getItem())) {
            return;
        }
        Player p = e.getPlayer();
        if (!p.hasPermission("neptunrules.admin")) {
            return;
        }
        Location l = e.getClickedBlock().getLocation();
        if (e.getAction() == Action.LEFT_CLICK_BLOCK) {
            pos1.put(p.getUniqueId(), l);
            p.sendMessage(Gui.gray("Position 1: " + l.getBlockX() + ", " + l.getBlockZ()));
            e.setCancelled(true);
        } else if (e.getAction() == Action.RIGHT_CLICK_BLOCK) {
            pos2.put(p.getUniqueId(), l);
            p.sendMessage(Gui.gray("Position 2: " + l.getBlockX() + ", " + l.getBlockZ()));
            e.setCancelled(true);
        }
    }

    private Location[] selection(Player p) {
        Location a = pos1.get(p.getUniqueId());
        Location b = pos2.get(p.getUniqueId());
        if (a == null || b == null || a.getWorld() == null || !a.getWorld().equals(b.getWorld())) {
            p.sendMessage(Gui.gray("Select two positions with the region wand first (/nrg wand)."));
            return null;
        }
        return new Location[]{a, b};
    }

    private static void apply(Region r, Location[] s) {
        r.world = s[0].getWorld().getName();
        r.minX = Math.min(s[0].getBlockX(), s[1].getBlockX());
        r.maxX = Math.max(s[0].getBlockX(), s[1].getBlockX());
        r.minZ = Math.min(s[0].getBlockZ(), s[1].getBlockZ());
        r.maxZ = Math.max(s[0].getBlockZ(), s[1].getBlockZ());
    }

    // ---------------------------------------------------------------- menus

    public void openList(Player p) {
        Gui g = new Gui(6, "Regions");
        List<Region> sorted = new ArrayList<>(regions.values());
        sorted.sort(Comparator.comparing(r -> r.name));
        int slot = 0;
        for (Region r : sorted) {
            if (slot >= 45) {
                break;
            }
            g.set(slot++, Gui.item(Material.OAK_FENCE, r.name,
                    "World: " + r.world,
                    "Size: " + (r.maxX - r.minX + 1) + " x " + (r.maxZ - r.minZ + 1),
                    "Click to edit"), e -> openRegion(p, r));
        }
        g.set(45, Gui.item(Material.GOLDEN_AXE, "Get the region wand"), e -> giveWand(p));
        g.set(49, Gui.item(Material.EMERALD, "New region from selection"), e -> {
            Location[] s = selection(p);
            if (s == null) {
                return;
            }
            plugin.prompts().ask(p, "Type a name for the region", name -> {
                if (name == null) {
                    openList(p);
                    return;
                }
                String key = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "");
                if (key.isEmpty() || regions.containsKey(key)) {
                    p.sendMessage(Gui.gray("That name is empty or already used."));
                    openList(p);
                    return;
                }
                Region r = new Region(key);
                apply(r, s);
                regions.put(key, r);
                save();
                openRegion(p, r);
            });
        });
        g.set(53, Gui.item(Material.BARRIER, "Close"), e -> p.closeInventory());
        g.open(p);
    }

    private void openRegion(Player p, Region r) {
        Gui g = new Gui(4, "Region: " + r.name);
        for (int i = 0; i < FLAGS.length; i++) {
            String key = FLAGS[i][0];
            boolean on = r.flag(key);
            g.set(10 + i, Gui.item(on ? Material.LIME_DYE : Material.GRAY_DYE,
                    FLAGS[i][1] + ": " + (on ? "allowed" : "denied"),
                    "Click to switch",
                    "Members and owners are never blocked"), e -> {
                r.flags.put(key, !on);
                save();
                openRegion(p, r);
            });
        }
        g.set(19, Gui.item(Material.PLAYER_HEAD, "Members (" + r.members.size() + ")", "Click to edit"),
                e -> openMembers(p, r));
        g.set(20, Gui.item(Material.ENDER_PEARL, "Teleport to the region"), e -> {
            World w = Bukkit.getWorld(r.world);
            if (w == null) {
                p.sendMessage(Gui.gray("This world is not loaded."));
                return;
            }
            int cx = (r.minX + r.maxX) / 2;
            int cz = (r.minZ + r.maxZ) / 2;
            p.teleport(new Location(w, cx + 0.5, w.getHighestBlockYAt(cx, cz) + 1, cz + 0.5));
        });
        g.set(21, Gui.item(Material.COMPASS, "Use the current selection", "Moves the region to your two positions"), e -> {
            Location[] s = selection(p);
            if (s != null) {
                apply(r, s);
                save();
                p.sendMessage(Gui.gray("Region updated."));
                openRegion(p, r);
            }
        });
        g.set(25, Gui.item(Material.TNT, "Delete region", "Shift-click to delete"), e -> {
            if (!e.isShiftClick()) {
                p.sendMessage(Gui.gray("Shift-click to delete."));
                return;
            }
            regions.remove(r.name);
            save();
            openList(p);
        });
        g.set(31, Gui.item(Material.OAK_DOOR, "Back"), e -> openList(p));
        g.open(p);
    }

    private void openMembers(Player p, Region r) {
        Gui g = new Gui(6, "Members: " + r.name);
        int slot = 0;
        for (String m : new ArrayList<>(r.members)) {
            if (slot >= 45) {
                break;
            }
            g.set(slot++, Gui.item(Material.PAPER, m, "Click to remove"), e -> {
                r.members.remove(m);
                save();
                openMembers(p, r);
            });
        }
        g.set(45, Gui.item(Material.OAK_DOOR, "Back"), e -> openRegion(p, r));
        g.set(49, Gui.item(Material.EMERALD, "Add a player"), e ->
                plugin.prompts().ask(p, "Type the player name", name -> {
                    if (name != null) {
                        r.members.add(name.toLowerCase(Locale.ROOT));
                        save();
                    }
                    openMembers(p, r);
                }));
        g.open(p);
    }

    // ---------------------------------------------------------------- protection

    /** False if a region at this place denies the flag and the player is not a member. */
    private boolean allowed(Player p, Location l, String flag) {
        if (p.hasPermission("neptunrules.bypass")) {
            return true;
        }
        String name = p.getName().toLowerCase(Locale.ROOT);
        for (Region r : regions.values()) {
            if (r.contains(l) && !r.flag(flag) && !r.members.contains(name)) {
                return false;
            }
        }
        return true;
    }

    /** False if any region at this place denies the flag (members do not matter). */
    private boolean flagAllowed(Location l, String flag) {
        for (Region r : regions.values()) {
            if (r.contains(l) && !r.flag(flag)) {
                return false;
            }
        }
        return true;
    }

    private void deny(Player p) {
        p.sendActionBar(Component.text("You can't do that here."));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        if (!allowed(e.getPlayer(), e.getBlock().getLocation(), "build")) {
            e.setCancelled(true);
            deny(e.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        if (!allowed(e.getPlayer(), e.getBlock().getLocation(), "build")) {
            e.setCancelled(true);
            deny(e.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent e) {
        if (!allowed(e.getPlayer(), e.getBlock().getLocation(), "build")) {
            e.setCancelled(true);
            deny(e.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent e) {
        if (!allowed(e.getPlayer(), e.getBlock().getLocation(), "build")) {
            e.setCancelled(true);
            deny(e.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getClickedBlock() == null || isWand(e.getItem())) {
            return;
        }
        if (!allowed(e.getPlayer(), e.getClickedBlock().getLocation(), "interact")) {
            e.setCancelled(true);
            deny(e.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player victim)) {
            return;
        }
        Entity damager = e.getDamager();
        Player attacker = null;
        if (damager instanceof Player p) {
            attacker = p;
        } else if (damager instanceof Projectile pr && pr.getShooter() instanceof Player p) {
            attacker = p;
        }
        if (attacker != null && !flagAllowed(victim.getLocation(), "pvp")) {
            e.setCancelled(true);
            deny(attacker);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent e) {
        e.blockList().removeIf(b -> !flagAllowed(b.getLocation(), "explosions"));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent e) {
        e.blockList().removeIf(b -> !flagAllowed(b.getLocation(), "explosions"));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent e) {
        if (e.getSpawnReason() == CreatureSpawnEvent.SpawnReason.NATURAL && !flagAllowed(e.getLocation(), "mobs")) {
            e.setCancelled(true);
        }
    }
}
