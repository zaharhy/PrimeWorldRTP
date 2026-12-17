package ua.primeworld.rtp;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.*;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

public class PrimeWorldRTP extends JavaPlugin implements Listener {
    private static final String MENU_TITLE = ChatColor.DARK_PURPLE + "PRIMEWORLD " + ChatColor.GRAY + "| " + ChatColor.LIGHT_PURPLE + "RTP";
    private final Map<UUID, Map<String, Long>> cooldowns = new ConcurrentHashMap<>();
    private final Random random = new Random();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("PrimeWorldRTP enabled.");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("This command can only be used by a player.");
            return true;
        }
        openMenu((Player) sender);
        return true;
    }

    private void openMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, MENU_TITLE);
        inv.setItem(11, makeItem(Material.COMPASS, ChatColor.GREEN + "RTP NEAR",
                ChatColor.GRAY + "Distance: 100-300 blocks",
                ChatColor.GRAY + "Cooldown: 5 minutes"));
        inv.setItem(13, makeItem(Material.ENDER_PEARL, ChatColor.AQUA + "RTP CLOSE",
                ChatColor.GRAY + "Distance: 500-1,500 blocks",
                ChatColor.GRAY + "Cooldown: 20 seconds"));
        inv.setItem(15, makeItem(Material.ENDER_EYE, ChatColor.LIGHT_PURPLE + "RTP FAR",
                ChatColor.GRAY + "Distance: 3,000-10,000 blocks",
                ChatColor.GRAY + "Cooldown: 60 seconds"));
        player.openInventory(inv);
    }

    private ItemStack makeItem(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(Arrays.asList(lore));
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onMenuClick(InventoryClickEvent event) {
        if (!MENU_TITLE.equals(event.getView().getTitle())) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player)) return;
        if (event.getClickedInventory() == null || event.getClickedInventory() != event.getView().getTopInventory()) return;

        Player player = (Player) event.getWhoClicked();
        int slot = event.getRawSlot();
        if (slot == 11) {
            player.closeInventory();
            performRtp(player, "near");
        } else if (slot == 13) {
            player.closeInventory();
            performRtp(player, "close");
        } else if (slot == 15) {
            player.closeInventory();
            performRtp(player, "far");
        }
    }

    private void performRtp(Player player, String mode) {
        List<String> allowed = getConfig().getStringList("allowed-worlds");
        World world = player.getWorld();
        if (!allowed.isEmpty() && !allowed.contains(world.getName())) {
            player.sendMessage(ChatColor.RED + "RTP is not enabled in this world.");
            return;
        }

        String path = mode + ".";
        int min = getConfig().getInt(path + "min-distance");
        int max = getConfig().getInt(path + "max-distance");
        long cooldown = getConfig().getLong(path + "cooldown-seconds");
        long now = System.currentTimeMillis();
        Map<String, Long> playerCooldowns = cooldowns.computeIfAbsent(player.getUniqueId(), k -> new HashMap<>());
        long readyAt = playerCooldowns.getOrDefault(mode, 0L);
        if (readyAt > now) {
            long seconds = (readyAt - now + 999L) / 1000L;
            player.sendMessage(ChatColor.RED + "Wait " + seconds + " seconds before using this RTP again.");
            return;
        }

        Location destination = findLocation(world, player.getLocation(), min, max);
        if (destination == null) {
            player.sendMessage(ChatColor.RED + "Could not find a safe location. Please try again.");
            return;
        }

        if (player.teleport(destination)) {
            playerCooldowns.put(mode, now + cooldown * 1000L);
            player.sendMessage(ChatColor.GREEN + "Teleported successfully!");
        }
    }

    private Location findLocation(World world, Location origin, int min, int max) {
        int attempts = Math.max(1, getConfig().getInt("location-attempts", 60));
        WorldBorder border = world.getWorldBorder();
        Location center = border.getCenter();
        double half = border.getSize() / 2.0D;
        int minY = 0; // Minecraft 1.16.5 has a fixed lower build limit
        int maxY = world.getMaxHeight();

        for (int i = 0; i < attempts; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = min + random.nextDouble() * Math.max(0, max - min);
            int x = (int) Math.round(origin.getX() + Math.cos(angle) * distance);
            int z = (int) Math.round(origin.getZ() + Math.sin(angle) * distance);

            if (Math.abs(x - center.getX()) > half - 2 || Math.abs(z - center.getZ()) > half - 2) continue;
            if (!world.isChunkLoaded(x >> 4, z >> 4)) world.loadChunk(x >> 4, z >> 4);
            int y = world.getHighestBlockYAt(x, z);
            if (y <= minY || y + 2 >= maxY) continue;

            Location feet = new Location(world, x + 0.5D, y + 1.0D, z + 0.5D);
            Material ground = world.getBlockAt(x, y, z).getType();
            Material body = world.getBlockAt(x, y + 1, z).getType();
            Material head = world.getBlockAt(x, y + 2, z).getType();

            if (!ground.isSolid() || isHazard(ground)) continue;
            if (!body.isAir() || !head.isAir()) continue;
            if (feet.getBlock().isLiquid()) continue;
            return feet;
        }
        return null;
    }

    private boolean isHazard(Material material) {
        String name = material.name();
        return name.contains("LAVA") || name.contains("WATER") || name.contains("FIRE")
                || name.contains("CACTUS") || name.contains("MAGMA") || name.contains("CAMPFIRE")
                || name.contains("BERRY") || name.contains("WITHER_ROSE") || name.contains("POWDER_SNOW")
                || name.contains("COBWEB");
    }
}
