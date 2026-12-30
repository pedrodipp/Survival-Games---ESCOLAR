package dev.pedrodipp.sg.commands;

import org.bukkit.GameMode;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class GmCommand implements CommandExecutor {

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("Apenas jogadores podem executar comandos de Gamemode.");
            return true;
        }

        Player player = (Player) sender;

        if (!player.isOp() && !player.hasPermission("sg.admin")) {
            player.sendMessage("§cVocê não tem permissão para usar este comando.");
            return true;
        }

        if (args.length == 0) {
            player.sendMessage("");
            return true;
        }

        if(args[0].equalsIgnoreCase("c") || args[0].equalsIgnoreCase("1")) {
            player.setGameMode(GameMode.CREATIVE);
        }

        if(args[0].equalsIgnoreCase("s") || args[0].equalsIgnoreCase("0")) {
            player.setGameMode(GameMode.SURVIVAL);
        }

        if(args[0].equalsIgnoreCase("a") || args[0].equalsIgnoreCase("2")) {
            player.setGameMode(GameMode.ADVENTURE);
        }
        return true;
    }
}