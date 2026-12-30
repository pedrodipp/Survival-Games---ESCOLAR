package dev.pedrodipp.sg.listeners;

import dev.pedrodipp.sg.managers.ChestManager;
import dev.pedrodipp.sg.managers.GameManager;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;

public class ArenaProtectionListener implements Listener {

    private final GameManager gameManager;
    private final ChestManager chestManager;

    public ArenaProtectionListener(GameManager gameManager, ChestManager chestManager) {
        this.gameManager = gameManager;
        this.chestManager = chestManager;
    }

    @EventHandler
    public void onBreak(BlockBreakEvent event) {
        if (!gameManager.isAdmin(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent event) {
        if (!gameManager.isAdmin(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (gameManager.getEstado() == GameManager.Estado.CONTAGEM && gameManager.isVivo(player)) {
            if (event.getFrom().getBlockX() != event.getTo().getBlockX()
                    || event.getFrom().getBlockZ() != event.getTo().getBlockZ()) {
                event.setTo(event.getFrom());
            }
        }
    }

    @EventHandler
    public void onChestOpen(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Block block = event.getClickedBlock();
        if (block == null || (block.getType() != Material.CHEST && block.getType() != Material.TRAPPED_CHEST)) return;

        Player player = event.getPlayer();
        if (gameManager.isAdmin(player)) return;

        GameManager.Estado estado = gameManager.getEstado();
        if (estado != GameManager.Estado.INVENCIBILIDADE && estado != GameManager.Estado.JOGO) {
            event.setCancelled(true);
            return;
        }

        if (!gameManager.isVivo(player)) {
            event.setCancelled(true);
            return;
        }

        if (block.getState() instanceof Chest) {
            chestManager.processarBau((Chest) block.getState());
        }
    }

    @EventHandler
    public void onFoodChange(FoodLevelChangeEvent event) {
        if (gameManager.getEstado() != GameManager.Estado.JOGO) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPickup(PlayerPickupItemEvent event) {
        Player player = event.getPlayer();
        if (gameManager.isAdmin(player) || !gameManager.isVivo(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        if (gameManager.isAdmin(player) || !gameManager.isVivo(player)) {
            event.setCancelled(true);
        }
    }
}