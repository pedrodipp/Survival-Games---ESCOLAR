package dev.pedrodipp.sg.managers;

import dev.pedrodipp.sg.Main;
import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

public class GameManager {

    public enum Estado {
        ESPERANDO,
        CONTAGEM,
        INVENCIBILIDADE,
        JOGO,
        FINALIZANDO
    }

    private final Main plugin;
    private final ChestManager chestManager;
    private final VisualManager visualManager;

    private Estado estado = Estado.ESPERANDO;
    private final Set<UUID> admins = new HashSet<>();
    private final Set<UUID> vivos = new HashSet<>();
    private final Map<UUID, Integer> abates = new HashMap<>();
    private final Map<Integer, Location> pedestais = new TreeMap<>();

    private Location lobbyLocation;
    private Location centroLocation;

    private int tempoRestante = 0;
    private int tempoDecorrido = 0;
    private boolean bordaEncolhendo = false;
    private BukkitTask loopTask;

    public GameManager(Main plugin, ChestManager chestManager, VisualManager visualManager) {
        this.plugin = plugin;
        this.chestManager = chestManager;
        this.visualManager = visualManager;
        carregarLocais();
        iniciarTaskVisual();
    }

    public void carregarLocais() {
        pedestais.clear();
        lobbyLocation = stringParaLocation(plugin.getConfig().getString("locais.lobby"));
        centroLocation = stringParaLocation(plugin.getConfig().getString("locais.centro"));

        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("locais.pedestais");
        if (sec != null) {
            for (String key : sec.getKeys(false)) {
                try {
                    int id = Integer.parseInt(key);
                    Location loc = stringParaLocation(sec.getString(key));
                    if (loc != null) {
                        pedestais.put(id, loc);
                    }
                } catch (NumberFormatException ignored) {}
            }
        }
    }

    public void salvarLocal(String caminho, Location loc) {
        plugin.getConfig().set(caminho, locationParaString(loc));
        plugin.saveConfig();
        carregarLocais();
    }

    public boolean iniciarPartida(Player iniciador) {
        if (estado != Estado.ESPERANDO) {
            iniciador.sendMessage("§cJá existe uma partida em andamento!");
            return false;
        }
        if (centroLocation == null) {
            iniciador.sendMessage("§cDefina o centro da arena primeiro com /sg setcentro");
            return false;
        }

        List<Player> competidores = new ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!isAdmin(p)) {
                competidores.add(p);
            }
        }

        int minJogadores = plugin.getConfig().getInt("configuracoes.minimo-jogadores", 2);
        if (competidores.size() < minJogadores) {
            iniciador.sendMessage("§cJogadores insuficientes! Mínimo: " + minJogadores);
            return false;
        }
        if (pedestais.size() < competidores.size()) {
            iniciador.sendMessage("§cPedestais insuficientes! Configurados: " + pedestais.size() + " / Jogadores: " + competidores.size());
            return false;
        }

        chestManager.limparTodosBaus();
        vivos.clear();
        abates.clear();
        bordaEncolhendo = false;
        tempoDecorrido = 0;

        // Configura borda inicial
        World world = centroLocation.getWorld();
        WorldBorder border = world.getWorldBorder();
        border.setCenter(centroLocation);
        border.setSize(plugin.getConfig().getDouble("borda.tamanho-inicial", 200));

        // Teleporta para os pedestais
        List<Location> listaPedestais = new ArrayList<>(pedestais.values());
        for (int i = 0; i < competidores.size(); i++) {
            Player p = competidores.get(i);
            prepararJogador(p, GameMode.SURVIVAL);
            p.teleport(listaPedestais.get(i));
            vivos.add(p.getUniqueId());
            abates.put(p.getUniqueId(), 0);
        }

        estado = Estado.CONTAGEM;
        tempoRestante = plugin.getConfig().getInt("configuracoes.tempo-contagem-pedestais", 10);

        Bukkit.broadcastMessage("§6§l[SG] §eOs jogadores foram posicionados nos pedestais!");

        loopTask = new BukkitRunnable() {
            @Override
            public void run() {
                tickPartida();
            }
        }.runTaskTimer(plugin, 20L, 20L);

        return true;
    }

    private void tickPartida() {
        if (estado == Estado.CONTAGEM) {
            if (tempoRestante <= 0) {
                estado = Estado.INVENCIBILIDADE;
                tempoRestante = plugin.getConfig().getInt("configuracoes.tempo-invencibilidade", 20);
                Bukkit.broadcastMessage("§a§l[SG] §fA partida começou! Você tem §e" + tempoRestante + "s §fde invencibilidade!");
                tocarSomTodos(Sound.ENDERDRAGON_GROWL);
            } else {
                if (tempoRestante <= 5 || tempoRestante == 10) {
                    Bukkit.broadcastMessage("§e[SG] Liberando pedestais em §c" + tempoRestante + "s§e...");
                    tocarSomTodos(Sound.NOTE_PLING);
                }
                tempoRestante--;
            }
            return;
        }

        if (estado == Estado.INVENCIBILIDADE) {
            if (tempoRestante <= 0) {
                estado = Estado.JOGO;
                tempoRestante = plugin.getConfig().getInt("configuracoes.tempo-maximo-segundos", 480);
                Bukkit.broadcastMessage("§c§l[SG] §fA invencibilidade acabou! PvP liberado!");
                tocarSomTodos(Sound.ANVIL_LAND);
            } else {
                if (tempoRestante <= 5) {
                    Bukkit.broadcastMessage("§e[SG] PvP ativado em §c" + tempoRestante + "s§e...");
                }
                tempoRestante--;
            }
            return;
        }

        if (estado == Estado.JOGO) {
            tempoDecorrido++;
            tempoRestante--;

            int tempoEncolher = plugin.getConfig().getInt("borda.tempo-iniciar-encolhimento", 180);
            if (!bordaEncolhendo && tempoDecorrido >= tempoEncolher) {
                bordaEncolhendo = true;
                double tamanhoFinal = plugin.getConfig().getDouble("borda.tamanho-final", 20);
                long duracao = plugin.getConfig().getLong("borda.duracao-encolhimento", 240);
                centroLocation.getWorld().getWorldBorder().setSize(tamanhoFinal, duracao);
                Bukkit.broadcastMessage("§c§l[SG] §eA borda começou a fechar em direção ao centro!");
            }

            if (tempoRestante <= 0) {
                encerrarPorTempo();
            }
        }
    }

    public void eliminarJogador(Player vitima, Player assassino) {
        if (!vivos.remove(vitima.getUniqueId())) return;

        if (assassino != null && !assassino.equals(vitima)) {
            abates.put(assassino.getUniqueId(), getAbates(assassino.getUniqueId()) + 1);
            Bukkit.broadcastMessage("§c☠ §f" + vitima.getName() + " §7foi eliminado por §e" + assassino.getName() + "§7! (§b" + vivos.size() + " vivos§7)");
        } else {
            Bukkit.broadcastMessage("§c☠ §f" + vitima.getName() + " §7morreu! (§b" + vivos.size() + " vivos§7)");
        }

        tornarEspectador(vitima);
        verificarVitoria();
    }

    public void tornarEspectador(Player player) {
        prepararJogador(player, GameMode.SPECTATOR);
        if (centroLocation != null) {
            player.teleport(centroLocation.clone().add(0, 5, 0));
        }
        player.sendMessage("§7Você agora está assistindo a partida.");
    }

    public void verificarVitoria() {
        if (estado == Estado.ESPERANDO || estado == Estado.FINALIZANDO) return;

        if (vivos.size() <= 1) {
            Player vencedor = null;
            if (vivos.size() == 1) {
                UUID id = vivos.iterator().next();
                vencedor = Bukkit.getPlayer(id);
            }
            finalizarPartida(vencedor);
        }
    }

    private void encerrarPorTempo() {
        Bukkit.broadcastMessage("§6§l[SG] §eTempo esgotado! Nenhum vencedor único restou.");
        finalizarPartida(null);
    }

    public void finalizarPartida(Player vencedor) {
        if (estado == Estado.FINALIZANDO) return;
        estado = Estado.FINALIZANDO;

        if (loopTask != null) {
            loopTask.cancel();
            loopTask = null;
        }

        if (vencedor != null) {
            Bukkit.broadcastMessage("§8§m----------------------------------------");
            Bukkit.broadcastMessage("§6§l  VITÓRIA NO SURVIVAL GAMES!");
            Bukkit.broadcastMessage("§f  Campeão: §a§l" + vencedor.getName() + " §7(" + getAbates(vencedor.getUniqueId()) + " abates)");
            Bukkit.broadcastMessage("§8§m----------------------------------------");
            tocarSomTodos(Sound.LEVEL_UP);
        }

        new BukkitRunnable() {
            @Override
            public void run() {
                resetarArena();
                for (Player p : Bukkit.getOnlinePlayers()) {
                    if (!isAdmin(p)) {
                        plugin.enviarParaLobby(p);
                    }
                }
            }
        }.runTaskLater(plugin, 140L); // 7 segundos para comemorar antes de voltar ao lobby
    }

    public void pararForcado() {
        if (loopTask != null) {
            loopTask.cancel();
            loopTask = null;
        }
        Bukkit.broadcastMessage("§c[SG] Partida encerrada pela administração.");
        resetarArena();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!isAdmin(p)) {
                prepararJogador(p, GameMode.SURVIVAL);
                if (lobbyLocation != null) {
                    p.teleport(lobbyLocation);
                }
            }
        }
    }

    private void resetarArena() {
        estado = Estado.ESPERANDO;
        vivos.clear();
        abates.clear();
        tempoRestante = 0;
        tempoDecorrido = 0;
        bordaEncolhendo = false;
        chestManager.limparTodosBaus();

        if (centroLocation != null && centroLocation.getWorld() != null) {
            World world = centroLocation.getWorld();
            world.getWorldBorder().setSize(1000);

            // Remove todos os itens dropados no chão
            for (org.bukkit.entity.Item item : world.getEntitiesByClass(org.bukkit.entity.Item.class)) {
                item.remove();
            }

            // Opcional: remove também flechas presas no chão/paredes e orbes de XP
            for (org.bukkit.entity.Arrow arrow : world.getEntitiesByClass(org.bukkit.entity.Arrow.class)) {
                arrow.remove();
            }
            for (org.bukkit.entity.ExperienceOrb orb : world.getEntitiesByClass(org.bukkit.entity.ExperienceOrb.class)) {
                orb.remove();
            }
        }
    }

    public void toggleAdmin(Player player) {
        UUID uuid = player.getUniqueId();
        if (admins.contains(uuid)) {
            admins.remove(uuid);
            prepararJogador(player, GameMode.SURVIVAL);
            for (Player online : Bukkit.getOnlinePlayers()) {
                online.showPlayer(player);
            }
            if (lobbyLocation != null) {
                player.teleport(lobbyLocation);
            }
            player.sendMessage("§c[SG] Modo Admin desativado.");
        } else {
            admins.add(uuid);
            vivos.remove(uuid);
            prepararJogador(player, GameMode.CREATIVE);
            player.setAllowFlight(true);
            player.setFlying(true);
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (!isAdmin(online)) {
                    online.hidePlayer(player);
                }
            }
            player.sendMessage("§a[SG] Modo Admin ativado! Você está invisível e fora da partida.");
            verificarVitoria();
        }
        visualManager.atualizarTagsTab(this);
    }

    public void aplicarVisibilidadeAdmins(Player novoJogador) {
        if (isAdmin(novoJogador)) return;
        for (UUID adminId : admins) {
            Player admin = Bukkit.getPlayer(adminId);
            if (admin != null && admin.isOnline()) {
                novoJogador.hidePlayer(admin);
            }
        }
    }

    public void prepararJogador(Player player, GameMode mode) {
        player.getInventory().clear();
        player.getInventory().setArmorContents(null);
        player.setHealth(20.0);
        player.setFoodLevel(20);
        player.setSaturation(20f);
        player.setFireTicks(0);
        player.setExp(0f);
        player.setLevel(0);
        player.getActivePotionEffects().forEach(e -> player.removePotionEffect(e.getType()));
        player.setGameMode(mode);
    }

    private void iniciarTaskVisual() {
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    visualManager.atualizarScoreboard(p, GameManager.this);
                }
                visualManager.atualizarTagsTab(GameManager.this);
            }
        }.runTaskTimer(plugin, 20L, 20L);
    }

    private void tocarSomTodos(Sound sound) {
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.playSound(p.getLocation(), sound, 1.0f, 1.0f);
        }
    }

    private String locationParaString(Location loc) {
        return loc.getWorld().getName() + ";" + loc.getX() + ";" + loc.getY() + ";" + loc.getZ() + ";" + loc.getYaw() + ";" + loc.getPitch();
    }

    private Location stringParaLocation(String str) {
        if (str == null || str.isEmpty()) return null;
        try {
            String[] p = str.split(";");
            World w = Bukkit.getWorld(p[0]);
            if (w == null) return null;
            return new Location(w, Double.parseDouble(p[1]), Double.parseDouble(p[2]), Double.parseDouble(p[3]), Float.parseFloat(p[4]), Float.parseFloat(p[5]));
        } catch (Exception e) {
            return null;
        }
    }

    // Getters
    public Estado getEstado() { return estado; }
    public boolean isAdmin(Player p) { return admins.contains(p.getUniqueId()); }
    public boolean isVivo(Player p) { return vivos.contains(p.getUniqueId()); }
    public Set<UUID> getVivos() { return vivos; }
    public int getTempoRestante() { return tempoRestante; }
    public Location getLobbyLocation() { return lobbyLocation; }
    public int getAbates(UUID uuid) { return abates.getOrDefault(uuid, 0); }

    public String getNomeEstado() {
        switch (estado) {
            case ESPERANDO: return "Aguardando";
            case CONTAGEM: return "Pedestais";
            case INVENCIBILIDADE: return "Sem PvP";
            case JOGO: return "Em Combate";
            case FINALIZANDO: return "Finalizando";
            default: return "";
        }
    }
}