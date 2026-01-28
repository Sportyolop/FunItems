package me.comaru.funtrap;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormat;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormats;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardReader;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedCuboidRegion;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.io.File;
import java.io.FileInputStream;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class TrapManager {

    private static final Map<String, Map<Vector, BlockData>> schematicCache = new HashMap<>();
    public static Map<UUID, String> selectedSkins = new HashMap<>();

    private static final Map<Location, Integer> blockUsageCount = new ConcurrentHashMap<>();
    private static final Map<Location, BlockData> originalBlocks = new ConcurrentHashMap<>();

    public static void giveTrapItem(Player player) {
        ItemStack item = new ItemStack(Material.NETHERITE_SCRAP);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName("§6★ Трапка");
            List<String> lore = Arrays.asList("§7Нажми ПКМ, чтобы поймать врага!");
            meta.setLore(lore);
            meta.getPersistentDataContainer().set(TrapKeys.TRAP_ID, PersistentDataType.STRING, "usable");
            item.setItemMeta(meta);
        }
        player.getInventory().addItem(item);
        player.sendMessage("§a[Funtrap] Вы получили трапку!");
    }

    public static void loadAllSchematics() {
        File dir = new File(Main.getInstance().getDataFolder(), "schematics");
        if (!dir.exists()) dir.mkdirs();

        File[] files = dir.listFiles();
        if (files == null) return;

        for (File file : files) {
            if (file.getName().endsWith(".schem") || file.getName().endsWith(".schematic")) {
                String name = file.getName().split("\\.")[0].toLowerCase();
                Map<Vector, BlockData> data = loadSchemToMap(file);
                if (!data.isEmpty()) {
                    schematicCache.put(name, data);
                    Bukkit.getLogger().info("[Funtrap] Скин '" + name + "' загружен (включая пустоты).");
                }
            }
        }
    }

    private static Map<Vector, BlockData> loadSchemToMap(File file) {
        Map<Vector, BlockData> result = new HashMap<>();
        try {
            ClipboardFormat format = ClipboardFormats.findByFile(file);
            if (format == null) return result;
            try (ClipboardReader reader = format.getReader(new FileInputStream(file))) {
                Clipboard clipboard = reader.read();
                BlockVector3 min = clipboard.getMinimumPoint();
                BlockVector3 max = clipboard.getMaximumPoint();
                BlockVector3 origin = clipboard.getOrigin();
                for (int x = min.getX(); x <= max.getX(); x++) {
                    for (int y = min.getY(); y <= max.getY(); y++) {
                        for (int z = min.getZ(); z <= max.getZ(); z++) {
                            BlockVector3 v = BlockVector3.at(x, y, z);
                            BlockData data = BukkitAdapter.adapt(clipboard.getBlock(v));
                            Vector relative = new Vector(x - origin.getX(), y - origin.getY(), z - origin.getZ());
                            result.put(relative, data);
                        }
                    }
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
        return result;
    }

    public static void createTrap(Player player, String unused) {
        String skin = selectedSkins.getOrDefault(player.getUniqueId(), "default").trim().toLowerCase();
        Map<Vector, BlockData> trapDesign = schematicCache.get(skin);

        if (trapDesign == null) {
            player.sendMessage("§c[!] Скин '" + skin + "' не найден.");
            return;
        }

        Location centerLoc = player.getLocation().getBlock().getLocation().add(0.5, 0, 0.5);
        World world = centerLoc.getWorld();
        int r = 4;

        Set<Location> trapBlocks = new HashSet<>();
        String currentRid = "trap_" + UUID.randomUUID().toString().substring(0, 8);

        trapDesign.forEach((offset, data) -> {
            Location blockLoc = centerLoc.clone().add(offset).getBlock().getLocation();
            Block b = blockLoc.getBlock();
            if (isContainer(b.getType())) return;
            trapBlocks.add(blockLoc);
            originalBlocks.putIfAbsent(blockLoc, b.getBlockData().clone());
            blockUsageCount.put(blockLoc, blockUsageCount.getOrDefault(blockLoc, 0) + 1);
            b.setBlockData(data, false);
        });

        try {
            RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
            RegionManager rm = container.get(BukkitAdapter.adapt(world));
            ProtectedCuboidRegion region = new ProtectedCuboidRegion(currentRid,
                    BukkitAdapter.asBlockVector(centerLoc.clone().add(-r, -1, -r)),
                    BukkitAdapter.asBlockVector(centerLoc.clone().add(r, 6, r)));
            region.setFlag(Flags.BLOCK_BREAK, StateFlag.State.DENY);
            region.setFlag(Flags.BLOCK_PLACE, StateFlag.State.DENY);
            if (rm != null) rm.addRegion(region);
        } catch (Exception ignored) {}

        world.playSound(centerLoc, Sound.ENTITY_ENDER_DRAGON_GROWL, 1.2f, 1.0f);
        world.playSound(centerLoc, Sound.ENTITY_EVOKER_FANGS_ATTACK, 1.5f, 0.9f);
        world.playSound(centerLoc, Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.2f);
        world.playSound(centerLoc, Sound.ENTITY_WITHER_BREAK_BLOCK, 1.0f, 0.5f);

        BukkitTask effectsTask = startTrapEffects(centerLoc);

        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getWorld().equals(world) && p.getLocation().distance(centerLoc) <= 6) {
                p.setCooldown(Material.ENDER_PEARL, 100);
                p.setCooldown(Material.CHORUS_FRUIT, 100);
            }
        }

        new BukkitRunnable() {
            @Override
            public void run() {
                Bukkit.getScheduler().runTask(Main.getInstance(), () -> {
                    effectsTask.cancel();

                    // --- ЗВУКИ ПРИ ИСЧЕЗНОВЕНИИ ТРАПКИ ---
                    world.playSound(centerLoc, Sound.ENTITY_EVOKER_PREPARE_ATTACK, 1.2f, 1.0f);
                    world.playSound(centerLoc, Sound.ITEM_TOTEM_USE, 0.8f, 1.5f);
                    world.playSound(centerLoc, Sound.ENTITY_ENDER_DRAGON_HURT, 1.0f, 0.8f);

                    for (Location loc : trapBlocks) {
                        int count = blockUsageCount.getOrDefault(loc, 1) - 1;
                        if (count <= 0) {
                            BlockData original = originalBlocks.remove(loc);
                            if (original != null) loc.getBlock().setBlockData(original, false);
                            blockUsageCount.remove(loc);
                        } else {
                            blockUsageCount.put(loc, count);
                        }
                    }
                    RegionManager currentRm = WorldGuard.getInstance().getPlatform().getRegionContainer().get(BukkitAdapter.adapt(world));
                    if (currentRm != null) currentRm.removeRegion(currentRid);
                });
            }
        }.runTaskLater(Main.getInstance(), 200L);
    }

    private static boolean isContainer(Material type) {
        return type == Material.CHEST || type == Material.TRAPPED_CHEST || type == Material.BARREL ||
                type.name().contains("SHULKER") || type == Material.HOPPER || type == Material.DISPENSER;
    }

    private static BukkitTask startTrapEffects(Location center) {
        return new BukkitRunnable() {
            double t = 0;
            @Override
            public void run() {
                t += Math.PI / 16;
                for (double phi = 0; phi <= Math.PI * 2; phi += Math.PI) {
                    double x = 0.4 * t * Math.cos(t + phi);
                    double y = 0.2 * t;
                    double z = 0.4 * t * Math.sin(t + phi);
                    if (y > 5) t = 0;
                    center.getWorld().spawnParticle(Particle.DRAGON_BREATH, center.clone().add(x, y, z), 1, 0, 0, 0, 0.01);
                }
                double angle = t * 2; double radius = 4.0;
                double x1 = radius * Math.cos(angle); double z1 = radius * Math.sin(angle);
                center.getWorld().spawnParticle(Particle.PORTAL, center.clone().add(x1, 2, z1), 5, 0.1, 0.1, 0.1, 0.05);
                double y2 = radius * Math.sin(angle); double z2 = radius * Math.cos(angle);
                center.getWorld().spawnParticle(Particle.PORTAL, center.clone().add(0, 2 + y2, z2), 5, 0.1, 0.1, 0.1, 0.05);
            }
        }.runTaskTimer(Main.getInstance(), 0L, 1L);
    }
}