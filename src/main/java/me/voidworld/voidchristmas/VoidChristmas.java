package me.voidworld.voidchristmas;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.NamespacedKey;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class VoidChristmas extends JavaPlugin implements Listener, CommandExecutor {

    private NamespacedKey flowerKey;
    private NamespacedKey flourKey;
    private Location center;
    private final Set<Location> chests = new HashSet<>();
    private final Set<Location> composters = new HashSet<>();
    private final List<Location> built = new ArrayList<>();
    private boolean running = false;

    @Override
    public void onEnable() {
        flowerKey = new NamespacedKey(this, "flower");
        flourKey = new NamespacedKey(this, "flour");
        getServer().getPluginManager().registerEvents(this, this);
        getCommand("event").setExecutor(this);
        getLogger().info("VoidChristmas запущен!");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command,
                             String label, String[] args) {
        if (!sender.hasPermission("voidchristmas.admin")) {
            sender.sendMessage("§cНет прав!");
            return true;
        }

        if (!(sender instanceof Player)) {
            sender.sendMessage("Команду должен выполнить игрок.");
            return true;
        }

        Player player = (Player) sender;

        if (args.length != 2 || !args[0].equalsIgnoreCase("christmas")) {
            player.sendMessage("§e/event christmas start или stop");
            return true;
        }

        if (args[1].equalsIgnoreCase("start")) {
            if (running) {
                player.sendMessage("§cИвент уже запущен!");
                return true;
            }
            startEvent(player);
        } else if (args[1].equalsIgnoreCase("stop")) {
            stopEvent();
            player.sendMessage("§cРождественский ивент остановлен.");
        }
        return true;
    }

    private void startEvent(Player player) {
        running = true;
        center = player.getLocation().getBlock().getLocation();
        buildStructure();

        new BukkitRunnable() {
            @Override
            public void run() {
                if (!running) {
                    cancel();
                    return;
                }
                spawnFlower();
            }
        }.runTaskTimer(this, 100L, 200L);

        Bukkit.broadcastMessage("§b§l✦ §fРождественский ивент начался!");
        player.sendMessage("§aСанта появился здесь!");
    }

    private void setBlock(int x, int y, int z, Material material) {
        Location loc = center.clone().add(x, y, z);
        Block block = loc.getBlock();
        built.add(loc.clone());
        block.setType(material);
    }

    private void buildStructure() {
        // Снежная площадка
        for (int x = -5; x <= 5; x++) {
            for (int z = -4; z <= 4; z++) {
                setBlock(x, 0, z, Material.SNOW_BLOCK);
            }
        }

        // Сани
        for (int x = -2; x <= 2; x++) {
            setBlock(x, 1, -2, Material.RED_WOOL);
            setBlock(x, 2, -2, Material.RED_WOOL);
        }
        setBlock(-3, 1, -2, Material.SPRUCE_STAIRS);
        setBlock(3, 1, -2, Material.SPRUCE_STAIRS);

        // Сиденье саней
        setBlock(0, 1, -1, Material.SPRUCE_PLANKS);

        // Санта — декоративная фигура
        setBlock(0, 2, 1, Material.RED_WOOL);
        setBlock(0, 3, 1, Material.RED_WOOL);
        setBlock(0, 4, 1, Material.WHITE_WOOL);
        setBlock(0, 5, 1, Material.PLAYER_HEAD);

        // Компостеры
        setBlock(-3, 1, 2, Material.COMPOSTER);
        setBlock(3, 1, 2, Material.COMPOSTER);
        composters.add(center.clone().add(-3, 1, 2));
        composters.add(center.clone().add(3, 1, 2));

        // Сундуки
        for (int x = -2; x <= 2; x += 2) {
            Location loc = center.clone().add(x, 1, 3);
            loc.getBlock().setType(Material.CHEST);
            built.add(loc.clone());
            chests.add(loc);
        }

        center.getWorld().spawnParticle(
                Particle.SNOW_SHOVEL,
                center.clone().add(0, 3, 0),
                80, 2, 2, 2, 0.05
        );
    }

    private ItemStack flower() {
        ItemStack item = new ItemStack(Material.RED_TULIP);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§bРождественский цветок");
        meta.setLore(Collections.singletonList("§7Отнеси его в компостер!"));
        meta.getPersistentDataContainer().set(
                flowerKey, PersistentDataType.BYTE, (byte) 1
        );
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack flour() {
        ItemStack item = new ItemStack(Material.BONE_MEAL);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§bВолшебная мука");
        meta.setLore(Collections.singletonList(
                "§7Открывает окисленный медный сундук у саней Санты"
        ));
        meta.getPersistentDataContainer().set(
                flourKey, PersistentDataType.BYTE, (byte) 1
        );
        item.setItemMeta(meta);
        return item;
    }

    private void spawnFlower() {
        Random random = new Random();
        Location loc = center.clone().add(
                random.nextInt(9) - 4,
                1,
                random.nextInt(7) - 3
        );
        Item item = center.getWorld().dropItemNaturally(loc, flower());
        item.setPickupDelay(0);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (!running || event.getClickedBlock() == null) return;
        Player player = event.getPlayer();
        Block block = event.getClickedBlock();

        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        ItemStack hand = event.getItem();
        if (hand == null || !hand.hasItemMeta()) return;

        ItemMeta meta = hand.getItemMeta();

        if (composters.contains(block.getLocation())
                && meta.getPersistentDataContainer().has(
                flowerKey, PersistentDataType.BYTE)) {
            event.setCancelled(true);
            hand.setAmount(hand.getAmount() - 1);
            player.getInventory().addItem(flour());
            player.sendMessage("§aТы получил Волшебную муку!");
            return;
        }

        if (chests.contains(block.getLocation())
                && meta.getPersistentDataContainer().has(
                flourKey, PersistentDataType.BYTE)) {
            event.setCancelled(true);
            hand.setAmount(hand.getAmount() - 1);
            giveLoot(player);
        }
    }

    private void giveLoot(Player player) {
        Random random = new Random();
        ItemStack[] loot = {
                new ItemStack(Material.DIAMOND, 3),
                new ItemStack(Material.GOLD_INGOT, 8),
                new ItemStack(Material.EMERALD, 5),
                new ItemStack(Material.GOLDEN_APPLE, 2),
                new ItemStack(Material.IRON_INGOT, 16)
        };

        ItemStack reward = loot[random.nextInt(loot.length)];
        player.getInventory().addItem(reward);
        player.sendMessage("§6Санта наградил тебя: §e" +
                reward.getAmount() + " " + reward.getType());
        player.playSound(player.getLocation(),
                Sound.ENTITY_PLAYER_LEVELUP, 1, 1);
    }

    private void stopEvent() {
        running = false;

        for (Location loc : built) {
            loc.getBlock().setType(Material.AIR);
        }

        for (Entity entity : center.getWorld().getEntities()) {
            if (entity instanceof Item &&
                    entity.getLocation().distance(center) < 15) {
                entity.remove();
            }
        }

        built.clear();
        chests.clear();
        composters.clear();
        center.getWorld().playSound(center,
                Sound.BLOCK_NOTE_BLOCK_BELL, 1, 1);
    }
}
