package dev.pedrodipp.sg.listeners;

import dev.pedrodipp.sg.Main;
import dev.pedrodipp.sg.managers.GameManager;
import dev.pedrodipp.sg.managers.VisualManager;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

public class PlayerMatchListener implements Listener {

    private final Main plugin;
    private final GameManager gameManager;
    private final VisualManager visualManager;

    public PlayerMatchListener(Main plugin, GameManager gameManager, VisualManager visualManager) {
        this.plugin = plugin;
        this.gameManager = gameManager;
        this.visualManager = visualManager;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        event.setJoinMessage("§a+ §7" + player.getName());

        gameManager.aplicarVisibilidadeAdmins(player);

        if (gameManager.getEstado() == GameManager.Estado.ESPERANDO) {
            gameManager.prepararJogador(player, GameMode.SURVIVAL);
            if (gameManager.getLobbyLocation() != null) {
                player.teleport(gameManager.getLobbyLocation());
            }
        } else {
            gameManager.tornarEspectador(player);
        }

        visualManager.atualizarScoreboard(player, gameManager);
        visualManager.atualizarTagsTab(gameManager);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        event.setQuitMessage("§c- §7" + player.getName());

        if (gameManager.isVivo(player)) {
            gameManager.eliminarJogador(player, null);
        }
    }

    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        Player vitima = (Player) event.getEntity();

        if (gameManager.isAdmin(vitima) || !gameManager.isVivo(vitima)) {
            event.setCancelled(true);
            return;
        }

        if (gameManager.getEstado() != GameManager.Estado.JOGO) {
            event.setCancelled(true);
            return;
        }

        // Intercepta dano letal para evitar tela de respawn do Minecraft
        if (vitima.getHealth() - event.getFinalDamage() <= 0) {
            event.setCancelled(true);
            droparItens(vitima);

            Player assassino = null;
            if (event instanceof EntityDamageByEntityEvent) {
                EntityDamageByEntityEvent byEntity = (EntityDamageByEntityEvent) event;
                if (byEntity.getDamager() instanceof Player) {
                    assassino = (Player) byEntity.getDamager();
                } else if (byEntity.getDamager() instanceof Projectile) {
                    Projectile proj = (Projectile) byEntity.getDamager();
                    if (proj.getShooter() instanceof Player) {
                        assassino = (Player) proj.getShooter();
                    }
                }
            }

            gameManager.eliminarJogador(vitima, assassino);
        }
    }

    @EventHandler
    public void onAttack(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player) {
            Player atacante = (Player) event.getDamager();
            if (gameManager.isAdmin(atacante) || !gameManager.isVivo(atacante)) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        if (gameManager.isAdmin(player)) {
            event.setFormat("§c[ADMIN] §f" + player.getName() + "§7: §f" + event.getMessage());
        } else if (gameManager.isVivo(player)) {
            event.setFormat("§a" + player.getName() + "§7: §f" + event.getMessage());
        } else {
            event.setFormat("§7[SPEC] " + player.getName() + ": " + event.getMessage());
        }
    }

    private void droparItens(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null) {
                player.getWorld().dropItemNaturally(player.getLocation(), item);
            }
        }
        for (ItemStack armor : player.getInventory().getArmorContents()) {
            if (armor != null && armor.getType().name().contains("_")) {
                player.getWorld().dropItemNaturally(player.getLocation(), armor);
            }
        }
    }
}