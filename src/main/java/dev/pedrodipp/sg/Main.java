package dev.pedrodipp.sg;

import dev.pedrodipp.sg.commands.AdminCommand;
import dev.pedrodipp.sg.commands.GmCommand;
import dev.pedrodipp.sg.commands.SgCommand;
import dev.pedrodipp.sg.listeners.ArenaProtectionListener;
import dev.pedrodipp.sg.listeners.PlayerMatchListener;
import dev.pedrodipp.sg.managers.ChestManager;
import dev.pedrodipp.sg.managers.GameManager;
import dev.pedrodipp.sg.managers.VisualManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;

public class Main extends JavaPlugin {

    private GameManager gameManager;
    private ChestManager chestManager;
    private VisualManager visualManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        getServer().getMessenger().registerOutgoingPluginChannel(this, "BungeeCord");

        this.chestManager = new ChestManager(this);
        this.visualManager = new VisualManager(this);
        this.gameManager = new GameManager(this, chestManager, visualManager);

        SgCommand sgCommand = new SgCommand(this, gameManager);
        getCommand("sg").setExecutor(sgCommand);
        getCommand("sg").setTabCompleter(sgCommand);
        getCommand("admin").setExecutor(new AdminCommand(gameManager));
        getCommand("gm").setExecutor(new GmCommand());

        getServer().getPluginManager().registerEvents(new ArenaProtectionListener(gameManager, chestManager), this);
        getServer().getPluginManager().registerEvents(new PlayerMatchListener(this, gameManager, visualManager), this);

        getLogger().info("SgEscola habilitado com sucesso!");
    }

    @Override
    public void onDisable() {
        if (chestManager != null) {
            chestManager.limparTodosBaus();
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            enviarParaLobby(player);
        }
    }

    public void enviarParaLobby(Player player) {
        String servidorLobby = getConfig().getString("configuracoes.servidor-lobby", "LOBBY");
        try {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(b);
            out.writeUTF("Connect");
            out.writeUTF(servidorLobby);
            player.sendPluginMessage(this, "BungeeCord", b.toByteArray());
        } catch (Exception e) {
            player.kickPlayer("§cServidor reiniciando. Conecte-se ao Lobby.");
        }
    }

    public GameManager getGameManager() {
        return gameManager;
    }

    public ChestManager getChestManager() {
        return chestManager;
    }

    public VisualManager getVisualManager() {
        return visualManager;
    }
}