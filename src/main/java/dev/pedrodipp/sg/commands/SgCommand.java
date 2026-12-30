package dev.pedrodipp.sg.commands;

import dev.pedrodipp.sg.Main;
import dev.pedrodipp.sg.managers.GameManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class SgCommand implements CommandExecutor, TabCompleter {

    private final Main plugin;
    private final GameManager gameManager;

    public SgCommand(Main plugin, GameManager gameManager) {
        this.plugin = plugin;
        this.gameManager = gameManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("Apenas jogadores podem executar comandos do SG.");
            return true;
        }

        Player player = (Player) sender;

        if (args.length == 0 || args[0].equalsIgnoreCase("ajuda")) {
            enviarAjuda(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "setlobby":
                gameManager.salvarLocal("locais.lobby", player.getLocation());
                player.sendMessage("§a[SG] Lobby de espera definido!");
                break;

            case "setcentro":
                gameManager.salvarLocal("locais.centro", player.getLocation());
                player.sendMessage("§a[SG] Centro da Cornucópia/Borda definido!");
                break;

            case "setpedestal":
                if (args.length < 2) {
                    player.sendMessage("§cUse: /sg setpedestal <1-24>");
                    return true;
                }
                try {
                    int numero = Integer.parseInt(args[1]);
                    int max = plugin.getConfig().getInt("configuracoes.maximo-pedestais", 24);
                    if (numero < 1 || numero > max) {
                        player.sendMessage("§cInforme um número entre 1 e " + max + ".");
                        return true;
                    }
                    gameManager.salvarLocal("locais.pedestais." + numero, player.getLocation());
                    player.sendMessage("§a[SG] Pedestal #" + numero + " salvo na sua posição atual!");
                } catch (NumberFormatException e) {
                    player.sendMessage("§cNúmero inválido.");
                }
                break;

            case "iniciar":
                gameManager.iniciarPartida(player);
                break;

            case "parar":
                gameManager.pararForcado();
                break;

            case "reload":
                plugin.reloadConfig();
                plugin.getChestManager().carregarLoot();
                gameManager.carregarLocais();
                player.sendMessage("§a[SG] Configurações e loot recarregados!");
                break;

            default:
                enviarAjuda(player);
                break;
        }

        return true;
    }

    private void enviarAjuda(Player player) {
        player.sendMessage("§6§l--- Comandos Survival Games ---");
        player.sendMessage("§e/sg setlobby §7- Define o lobby de espera");
        player.sendMessage("§e/sg setcentro §7- Define o centro da Cornucópia/Borda");
        player.sendMessage("§e/sg setpedestal <num> §7- Define a cápsula inicial");
        player.sendMessage("§e/sg iniciar §7- Inicia a partida nos pedestais");
        player.sendMessage("§e/sg parar §7- Encerra a partida atual");
        player.sendMessage("§e/sg reload §7- Recarrega o config.yml");
        player.sendMessage("§e/admin §7- Entra/sai do modo supervisão invisível");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> sub = Arrays.asList("ajuda", "setlobby", "setcentro", "setpedestal", "iniciar", "parar", "reload");
            return sub.stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }
}