package dev.pedrodipp.sg.managers;

import dev.pedrodipp.sg.Main;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.*;

public class ChestManager {

    private final Main plugin;
    private final Set<Location> bausAbertos = new HashSet<>();
    private final List<LootEntry> lootTable = new ArrayList<>();
    private final Random random = new Random();

    public ChestManager(Main plugin) {
        this.plugin = plugin;
        carregarLoot();
    }

    public void carregarLoot() {
        lootTable.clear();
        List<String> lista = plugin.getConfig().getStringList("loot-baus.itens");
        for (String linha : lista) {
            try {
                String[] partes = linha.split(":");
                Material mat = Material.valueOf(partes[0].toUpperCase());
                int qtd = Integer.parseInt(partes[1]);
                int chance = Integer.parseInt(partes[2]);
                lootTable.add(new LootEntry(mat, qtd, chance));
            } catch (Exception e) {
                plugin.getLogger().warning("Item invalido no config.yml (loot-baus): " + linha);
            }
        }
    }

    public void processarBau(Chest chest) {
        Location loc = chest.getLocation();
        if (bausAbertos.contains(loc)) {
            return;
        }
        bausAbertos.add(loc);

        Inventory inv = chest.getInventory();
        inv.clear();

        if (lootTable.isEmpty()) return;

        int min = plugin.getConfig().getInt("loot-baus.minimo-itens", 3);
        int max = plugin.getConfig().getInt("loot-baus.maximo-itens", 6);
        int quantidadeSlots = min + random.nextInt(Math.max(1, (max - min) + 1));

        Set<Integer> slotsUsados = new HashSet<>();
        int tentativas = 0;

        while (slotsUsados.size() < quantidadeSlots && tentativas < 50) {
            tentativas++;
            LootEntry entry = lootTable.get(random.nextInt(lootTable.size()));
            if (random.nextInt(100) < entry.chance) {
                int slot = random.nextInt(inv.getSize());
                if (!slotsUsados.contains(slot)) {
                    slotsUsados.add(slot);
                    inv.setItem(slot, new ItemStack(entry.material, entry.quantidade));
                }
            }
        }
    }

    public void limparTodosBaus() {
        for (Location loc : bausAbertos) {
            if (loc.getWorld() != null) {
                BlockState state = loc.getBlock().getState();
                if (state instanceof Chest) {
                    ((Chest) state).getInventory().clear();
                }
            }
        }
        bausAbertos.clear();
    }

    private static class LootEntry {
        final Material material;
        final int quantidade;
        final int chance;

        LootEntry(Material material, int quantidade, int chance) {
            this.material = material;
            this.quantidade = quantidade;
            this.chance = chance;
        }
    }
}