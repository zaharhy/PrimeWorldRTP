package ua.primeworld.rtp;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

public final class PrimeWorldRTP extends JavaPlugin implements Listener, CommandExecutor {
    private static final String MENU_TITLE = ChatColor.DARK_PURPLE + "PRIMEWORLD "
            + ChatColor.GRAY + "| " + ChatColor.LIGHT_PURPLE + "RTP";

    private final Map<UUID, Map<String, Long>> cooldowns = new HashMap<UUID, Map<String, Long>>();
    private final Random random = new Random();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (getCommand("primeworldrtp") != null) {
            getCommand("primeworldrtp").setExecutor(this);
        } else {
            getLogger().severe("Command primeworldrtp is missing from plugin.yml");
                    if (getCommand("rtp") != null) {
            getCommand("rtp").setExecutor(this);
        } else {
            getLogger().severe("Command rtp is missing from plugin.yml");
        }
        }
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("PrimeWorldRTP enabled for Paper 1.16.5.");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("This command can only be used by a player.");
            return true;
        }

        Player player = (Player) sender;
        if (args.length == 0) {
            openMenu(player);
            return true;
        }

        String mode = args[0].toLowerCase();
        if (!mode.equals("near") && !mode.equals("close") && !mode.equals("far")) {
            player.sendMessage(ChatColor.RED + "Use: /primeworldrtp [near|close|far]");
            return true;
        }

        performRtp(player, mode);
        return true;
    }

    private void openMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, MENU_TITLE);
        inv.setItem(11, makeItem(Material.ENDER_PEARL, ChatColor.GREEN + "" + ChatColor.BOLD + "RTP NEAR",
                ChatColor.GRAY + "Відстань: " + ChatColor.WHITE + "100–300 блоків",
                ChatColor.GRAY + "Затримка: " + ChatColor.WHITE + "5 хвилин"));
        inv.setItem(13, makeItem(Material.COMPASS, ChatColor.DARK_GREEN + "" + ChatColor.BOLD + "RTP CLOSE",
                ChatColor.GRAY + "Відстань: " + ChatColor.WHITE + "500–1500 блоків",
                ChatColor.GRAY + "Затримка: " + ChatColor.WHITE + "20 секунд"));
        inv.setItem(15, makeItem(Material.FIREWORK_ROCKET, ChatColor.AQUA + "" + ChatColor.BOLD + "RTP FAR",
                ChatColor.GRAY + "Відстань: " + ChatColor.WHITE + "3000–10000 блоків",
                ChatColor.GRAY + "Затримка: " + ChatColor.WHITE + "60 секунд"));
        player.openInventory(inv);
    }

    private ItemStack makeItem(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(Arrays.asList(lore));
            item.setItemMeta(meta);
        }
        return item;
    }

    @EventHandler
    public void onMenuClick(InventoryClickEvent event) {
        if (!MENU_TITLE.equals(event.getView().getTitle())) {
            return;
        }

        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        if (event.getClickedInventory() == null
                || event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }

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
        String requiredWorld = getConfig().getString("world", "world");
        World world = player.getWorld();

        if (!world.getName().equalsIgnoreCase(requiredWorld)
                || world.getEnvironment() != World.Environment.NORMAL) {
            player.sendMessage(ChatColor.RED + "RTP доступний лише у світі " + requiredWorld + ".");
            return;
        }

        String path = mode + ".";
        int min = getConfig().getInt(path + "min-distance");
        int max = getConfig().getInt(path + "max-distance");
        long cooldownSeconds = getConfig().getLong(path + "cooldown-seconds");

        if (min < 1 || max < min) {
            player.sendMessage(ChatColor.RED + "Неправильні налаштування RTP. Повідом адміністрацію.");
            getLogger().warning("Invalid distance settings for mode " + mode);
            return;
        }

        long now = System.currentTimeMillis();
        Map<String, Long> playerCooldowns = cooldowns.get(player.getUniqueId());
        if (playerCooldowns == null) {
            playerCooldowns = new HashMap<String, Long>();
            cooldowns.put(player.getUniqueId(), playerCooldowns);
        }

        long readyAt = playerCooldowns.containsKey(mode) ? playerCooldowns.get(mode) : 0L;
        if (readyAt > now) {
            long seconds = (readyAt - now + 999L) / 1000L;
            player.sendMessage(ChatColor.RED + "Зачекай ще " + seconds + " сек. перед наступним RTP " + mode.toUpperCase() + ".");
            return;
        }

        player.sendMessage(ChatColor.YELLOW + "Шукаємо безпечне місце...");
        Location destination = findLocation(world, player.getLocation(), min, max);

        if (destination == null) {
            player.sendMessage(ChatColor.RED + "Не вдалося знайти безпечне місце. Спробуй ще раз.");
            return;
        }

        if (player.teleport(destination)) {
            playerCooldowns.put(mode, now + cooldownSeconds * 1000L);
            player.sendMessage(ChatColor.GREEN + "Ти успішно телепортований!");
        } else {
            player.sendMessage(ChatColor.RED + "Телепортація не вдалася.");
        }
    }

    private Location findLocation(World world, Location origin, int min, int max) {
        int attempts = Math.max(1, getConfig().getInt("location-attempts", 60));
        WorldBorder border = world.getWorldBorder();
        Location center = border.getCenter();
        double halfSize = border.getSize() / 2.0D;

        for (int i = 0; i < attempts; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = min + random.nextDouble() * (max - min);
            int x = (int) Math.floor(origin.getX() + Math.cos(angle) * distance);
            int z = (int) Math.floor(origin.getZ() + Math.sin(angle) * distance);

            if (Math.abs(x - center.getX()) > halfSize - 2.0D
                    || Math.abs(z - center.getZ()) > halfSize - 2.0D) {
                continue;
            }

            int chunkX = x >> 4;
            int chunkZ = z >> 4;
            if (!world.isChunkLoaded(chunkX, chunkZ)) {
                world.loadChunk(chunkX, chunkZ);
            }

            int y = world.getHighestBlockYAt(x, z);
            if (y <= 0 || y + 2 >= world.getMaxHeight()) {
                continue;
            }

            Material ground = world.getBlockAt(x, y, z).getType();
            Material feet = world.getBlockAt(x, y + 1, z).getType();
            Material head = world.getBlockAt(x, y + 2, z).getType();

            if (!ground.isSolid() || isHazard(ground)) {
                continue;
            }
            if (!feet.isAir() || !head.isAir()) {
                continue;
            }

            return new Location(world, x + 0.5D, y + 1.0D, z + 0.5D,
                    origin.getYaw(), origin.getPitch());
        }

        return null;
    }

    private boolean isHazard(Material material) {
        String name = material.name();
        return name.contains("LAVA")
                || name.contains("WATER")
                || name.contains("FIRE")
                || name.contains("CACTUS")
                || name.contains("MAGMA")
                || name.contains("CAMPFIRE")
                || name.contains("BERRY")
                || name.contains("WITHER_ROSE")
                || name.contains("COBWEB")
                || name.contains("POWDER_SNOW")
                || name.contains("SWEET_BERRY");
    }
}
