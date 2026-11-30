
package com.playwa.service;

import com.playwa.model.Item;
import com.playwa.model.Player;
import com.playwa.repository.ItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.playwa.repository.PlayerRepository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Crafting: gabungkan material menjadi item baru. */
@Service
@Transactional
public class Crafting {

    public record Recipe(String result, Map<String, Integer> ingredients) {}

    // Tambahan: peluang bonus dan EXP crafting
    private static final Random RNG = new Random();
    private static final int BONUS_CHANCE = 10;
    public static final int CRAFT_EXP = 5;

    private static final List<Recipe> RECIPES = List.of(
            new Recipe("Pedang Kayu", Map.of("Kayu", 3)),
            new Recipe("Busur Pendek", Map.of("Kayu", 3, "Kulit Slime", 1)),
            new Recipe("Tongkat Ranting", Map.of("Kayu", 2, "Tanaman Herbal", 2)),
            new Recipe("Tombak Kayu", Map.of("Kayu", 3, "Batu", 1)),
            new Recipe("Kapak Batu", Map.of("Kayu", 2, "Batu", 3)),
            new Recipe("Belati Karat", Map.of("Besi", 1, "Kayu", 1)),
            new Recipe("Pedang Besi", Map.of("Besi", 3, "Kayu", 1)),
            new Recipe("Tombak Prajurit", Map.of("Besi", 2, "Kayu", 2)),
            new Recipe("Pedang Goblin", Map.of("Kulit Goblin", 2, "Besi", 2)),
            new Recipe("Pedang Baja", Map.of("Besi", 5, "Bijih Perak", 2)),
            new Recipe("Kapak Perang", Map.of("Besi", 5, "Bijih Perak", 2, "Kayu", 2)),
            new Recipe("Busur Elf", Map.of("Kayu", 4, "Taring Serigala", 2, "Permata Biru", 1)),
            new Recipe("Belati Bayangan", Map.of("Besi", 3, "Taring Serigala", 3, "Permata Biru", 2)),
            new Recipe("Tongkat Kristal", Map.of("Kayu", 3, "Bijih Perak", 2, "Permata Biru", 3)),
            new Recipe("Pedang Naga", Map.of("Bijih Perak", 4, "Permata Biru", 2, "Inti Naga", 1)),
            new Recipe("Topi Kulit", Map.of("Kulit Slime", 2)),
            new Recipe("Baju Kulit", Map.of("Kulit Goblin", 3)),
            new Recipe("Sepatu Kulit", Map.of("Kulit Slime", 2, "Kayu", 1)),
            new Recipe("Helm Besi", Map.of("Besi", 3)),
            new Recipe("Sepatu Besi", Map.of("Besi", 2, "Kulit Goblin", 1)),
            new Recipe("Zirah Besi", Map.of("Besi", 6, "Kulit Goblin", 2)),
            new Recipe("Helm Baja", Map.of("Besi", 4, "Bijih Perak", 2)),
            new Recipe("Zirah Baja", Map.of("Besi", 6, "Bijih Perak", 4, "Taring Serigala", 2)),
            new Recipe("Sepatu Angin", Map.of("Kulit Goblin", 3, "Taring Serigala", 2, "Permata Biru", 2)),
            new Recipe("Potion Kecil", Map.of("Tanaman Herbal", 2)),
            new Recipe("Potion Besar", Map.of("Tanaman Herbal", 4, "Kulit Slime", 1)),
            new Recipe("Elixir Agung", Map.of("Tanaman Herbal", 5, "Jamur Hutan", 3, "Permata Biru", 1)),
            new Recipe("Sup Jamur", Map.of("Jamur Hutan", 3, "Tanaman Herbal", 1))
    );

    private final ItemRepository items;
    private final PlayerRepository players;
    private final Inventory inventory;

    public Crafting(ItemRepository items, Inventory inventory,
                    PlayerRepository players) {
        this.items = items;
        this.inventory = inventory;
        this.players = players;
    }

    public List<Recipe> recipes() {
        return RECIPES;
    }

    public String craftItem(Player player, String resultName) {
        return craftItem(player, resultName, 1);
    }

    public String craftItem(Player player, String resultName, int qty) {
        if (player == null) {
            return "Data pemain tidak ditemukan.";
        }
        if (qty <= 0) {
            return "Jumlah crafting harus lebih dari 0.";
        }

        // Mencari resep crafting
        Recipe recipe = RECIPES.stream()
                .filter(r -> r.result().equals(resultName))
                .findFirst()
                .orElse(null);

        Item result = items.findByName(resultName).orElse(null);

        if (recipe == null || result == null) {
            return "Resep " + resultName + " tidak ditemukan.";
        }

        // Memeriksa ketersediaan bahan
        Map<Item, Integer> needs = new LinkedHashMap<>();

        for (Map.Entry<String, Integer> e : recipe.ingredients().entrySet()) {
            long neededLong = (long) e.getValue() * qty;
            if (neededLong > Integer.MAX_VALUE) {
                return "Jumlah crafting terlalu besar.";
            }
            int needed = (int) neededLong;
            Item ingredient = items.findByName(e.getKey()).orElse(null);
            int owned = ingredient == null ? 0 : inventory.count(player, ingredient);

            if (ingredient == null || owned < needed) {
                return "Bahan kurang: " + e.getKey()
                        + " (butuh " + needed + ", punya " + owned + ").";
            }

            needs.put(ingredient, needed);
        }

        // Mengurangi bahan yang digunakan
        for (Map.Entry<Item, Integer> n : needs.entrySet()) {
            if (!inventory.remove(player, n.getKey(), n.getValue())) {
                throw new IllegalStateException("Gagal mengurangi bahan: " + n.getKey().getName());
            }
        }

        // Peluang mendapatkan bonus item 10% per item yang dibuat
        int bonusCount = 0;
        for (int i = 0; i < qty; i++) {
            if (RNG.nextInt(100) < BONUS_CHANCE) {
                bonusCount++;
            }
        }
        int jumlahHasil = (int) Math.min((long) qty + bonusCount, Integer.MAX_VALUE);

        // Menambahkan hasil crafting ke inventory
        inventory.add(player, result, jumlahHasil);

        // Memberikan EXP crafting
        int totalExp = (int) Math.min((long) CRAFT_EXP * qty, Integer.MAX_VALUE);
        boolean levelUp = player.gainExp(totalExp);
        players.save(player);

        // Menampilkan hasil crafting
        String pesan = "Berhasil membuat " + jumlahHasil + "x " + resultName
                + "! +" + totalExp + " EXP.";

        if (bonusCount > 0) {
            pesan += " BONUS! +" + bonusCount + " item tambahan!";
        }

        if (levelUp) {
            pesan += " LEVEL UP! Sekarang level "
                    + player.getLevel() + ".";
        }

        return pesan;
    }
}
