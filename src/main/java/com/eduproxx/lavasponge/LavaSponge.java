package com.eduproxx.lavasponge;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.*;

public class LavaSponge extends JavaPlugin implements Listener {

    private static final int MAX_LAVA_BLOCKS = 65;
    private static final int MAX_RADIUS = 5;
    private static final BlockFace[] DIRECTIONS = {
            BlockFace.UP, BlockFace.DOWN, BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST
    };

    private NamespacedKey lavaSpongeKey;

    @Override
    public void onEnable() {
        lavaSpongeKey = new NamespacedKey(this, "lava_sponge_item");
        registerRecipe();
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("LavaSponge 1.0 activado correctamente.");
    }

    private void registerRecipe() {
        ShapedRecipe recipe = new ShapedRecipe(new NamespacedKey(this, "lava_sponge_recipe"), createLavaSponge());
        recipe.shape(" O ", "OSO", " O ");
        recipe.setIngredient('O', Material.OBSIDIAN);
        recipe.setIngredient('S', Material.SPONGE);
        Bukkit.addRecipe(recipe);
    }

    private ItemStack createLavaSponge() {
        ItemStack item = new ItemStack(Material.MAGMA_BLOCK);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ChatColor.GOLD + "" + ChatColor.BOLD + "Esponja de Lava");
        meta.setLore(List.of(
                ChatColor.GRAY + "Colócala cerca de la lava para absorberla",
                ChatColor.YELLOW + "en un radio de " + MAX_RADIUS + " bloques (máx. " + MAX_LAVA_BLOCKS + ")."
        ));
        meta.getPersistentDataContainer().set(lavaSpongeKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent event) {
        ItemStack hand = event.getItemInHand();
        if (!hand.hasItemMeta()) return;
        PersistentDataContainer pdc = hand.getItemMeta().getPersistentDataContainer();
        if (pdc.getOrDefault(lavaSpongeKey, PersistentDataType.BYTE, (byte) 0) != 1) return;

        Block origin = event.getBlockPlaced();
        int absorbed = absorbLava(origin);

        if (absorbed > 0) {
            Player player = event.getPlayer();
            origin.getWorld().playSound(origin.getLocation(), Sound.BLOCK_LAVA_EXTINGUISH, 1.0f, 0.9f);
            origin.getWorld().spawnParticle(Particle.LARGE_SMOKE, origin.getLocation().add(0.5, 0.8, 0.5), 15, 0.5, 0.5, 0.5, 0.05);
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                    new TextComponent(ChatColor.GOLD + "¡Esponja de Lava absorbió " + absorbed + " bloques de lava!"));
        }
    }

    // BFS igual que la esponja de agua de Minecraft
    private int absorbLava(Block origin) {
        Queue<Block> queue = new LinkedList<>();
        Set<Location> visited = new HashSet<>();
        queue.add(origin);
        visited.add(origin.getLocation());

        int count = 0;
        Location originLoc = origin.getLocation();

        while (!queue.isEmpty() && count < MAX_LAVA_BLOCKS) {
            Block current = queue.poll();

            for (BlockFace face : DIRECTIONS) {
                Block neighbor = current.getRelative(face);
                Location nLoc = neighbor.getLocation();
                if (visited.contains(nLoc)) continue;

                // Mantenerse dentro del radio permitido
                if (Math.abs(nLoc.getBlockX() - originLoc.getBlockX()) > MAX_RADIUS
                        || Math.abs(nLoc.getBlockY() - originLoc.getBlockY()) > MAX_RADIUS
                        || Math.abs(nLoc.getBlockZ() - originLoc.getBlockZ()) > MAX_RADIUS) {
                    continue;
                }

                if (neighbor.getType() == Material.LAVA) {
                    neighbor.setType(Material.AIR, false);
                    visited.add(nLoc);
                    queue.add(neighbor);
                    count++;
                    if (count >= MAX_LAVA_BLOCKS) break;
                }
            }
        }
        return count;
    }
}
