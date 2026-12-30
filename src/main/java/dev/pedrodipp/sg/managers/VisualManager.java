package dev.pedrodipp.sg.managers;

import dev.pedrodipp.sg.Main;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.*;

public class VisualManager {

    private final Main plugin;

    public VisualManager(Main plugin) {
        this.plugin = plugin;
    }

    public void atualizarScoreboard(Player player, GameManager gm) {
        ScoreboardManager manager = Bukkit.getScoreboardManager();
        if (manager == null) return;

        Scoreboard board = manager.getNewScoreboard();
        Objective obj = board.registerNewObjective("sgescola", "dummy");
        obj.setDisplaySlot(DisplaySlot.SIDEBAR);
        obj.setDisplayName("§6§lSURVIVAL GAMES");

        obj.getScore("§1").setScore(8);
        obj.getScore("§fEstado: §e" + gm.getNomeEstado()).setScore(7);
        obj.getScore("§fTempo: §a" + formatarTempo(gm.getTempoRestante())).setScore(6);
        obj.getScore("§2").setScore(5);
        obj.getScore("§fVivos: §b" + gm.getVivos().size()).setScore(4);
        obj.getScore("§fAbates: §c" + gm.getAbates(player.getUniqueId())).setScore(3);
        obj.getScore("§3").setScore(2);
        obj.getScore(gm.isAdmin(player) ? "§c[MODO ADMIN]" : "§7play.escola").setScore(1);

        player.setScoreboard(board);
    }

    public void atualizarTagsTab(GameManager gm) {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (gm.isAdmin(p)) {
                p.setPlayerListName("§c[ADMIN] §7" + p.getName());
            } else if (gm.isVivo(p)) {
                p.setPlayerListName("§a" + p.getName());
            } else {
                p.setPlayerListName("§7[SPEC] " + p.getName());
            }
        }
    }

    public String formatarTempo(int segundos) {
        int min = Math.max(0, segundos) / 60;
        int seg = Math.max(0, segundos) % 60;
        return String.format("%02d:%02d", min, seg);
    }
}