package com.playwa.service;

import com.playwa.model.Item;
import com.playwa.model.Player;
import com.playwa.model.ProfileBorder;
import com.playwa.repository.ItemRepository;
import com.playwa.repository.PlayerRepository;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

public class DailyWeeksService {

    public record DailyReward(
            int dayNumber,
            String title,
            int goldReward,
            String itemName,
            int itemQuantity,
            String borderId
    ) {
        public ProfileBorder border() {
            return ProfileBorder.fromId(borderId);
        }

        public boolean hasBorderReward() {
            return border() != null;
        }

        public String rewardDisplayName() {
            ProfileBorder b = border();
            if (b != null) {
                return "Border: " + b.getDisplayName();
            }
            if (itemName != null && !itemName.isBlank() && itemQuantity > 0) {
                return itemName + " x" + itemQuantity;
            }
            return "Hadiah Misteri";
        }

        public String summaryText() {
            List<String> parts = new ArrayList<>();
            if (goldReward > 0) {
                parts.add("+" + goldReward + " Gold");
            }
            ProfileBorder b = border();
            if (b != null) {
                parts.add("Border " + b.getDisplayName());
            } else if (itemName != null && !itemName.isBlank() && itemQuantity > 0) {
                parts.add(itemName + " x" + itemQuantity);
            }
            return parts.isEmpty() ? "Hadiah Misteri" : String.join(" & ", parts);
        }
    }

    public record ClaimResult(
            boolean success,
            String message,
            DailyReward claimedReward
    ) {}

    private static final Path STORAGE_PATH = Files.exists(Paths.get("playwa"))
            ? Paths.get("playwa", "data", "daily_weeks.properties")
            : Paths.get("data", "daily_weeks.properties");

    private final List<DailyReward> rewards;
    private final Properties props = new Properties();

    public DailyWeeksService() {
        List<DailyReward> list = new ArrayList<>();
        // Hari 1, 3, dan 7 langsung memberikan Border eksklusif sebagai hadiah utama (menggantikan item)
        list.add(new DailyReward(1, "Hari 1", 50, null, 0, ProfileBorder.RUSTY_OAK.getId()));
        list.add(new DailyReward(2, "Hari 2", 75, "Potion Kecil", 2, null));
        list.add(new DailyReward(3, "Hari 3", 100, null, 0, ProfileBorder.COPPER_VANGUARD.getId()));
        list.add(new DailyReward(4, "Hari 4", 125, "Helm Baja", 1, null));
        list.add(new DailyReward(5, "Hari 5", 160, "Potion Kecil", 3, null));
        list.add(new DailyReward(6, "Hari 6", 200, "Pedang Baja", 1, null));
        list.add(new DailyReward(7, "Hari 7", 300, null, 0, ProfileBorder.AETHER_GLOW.getId()));
        this.rewards = Collections.unmodifiableList(list);
        loadProperties();
    }

    public List<DailyReward> getWeeklyRewards() {
        return rewards;
    }

    public Set<Integer> getClaimedDays(Player player) {
        String key = normalizeKey(resolvePlayerKey(player));
        String raw = props.getProperty(key + ".claimedDays", "");
        if (raw.isBlank()) {
            return Collections.emptySet();
        }
        Set<Integer> result = new LinkedHashSet<>();
        Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .forEach(s -> {
                    try {
                        int d = Integer.parseInt(s);
                        if (d >= 1 && d <= 7) {
                            result.add(d);
                        }
                    } catch (NumberFormatException ignored) {
                    }
                });
        return result;
    }

    public boolean isDayClaimed(Player player, int dayNumber) {
        return getClaimedDays(player).contains(dayNumber);
    }

    public int getCurrentDayIndex(Player player) {
        Set<Integer> claimed = getClaimedDays(player);
        if (claimed.size() >= 7) {
            return 7;
        }
        for (int day = 1; day <= 7; day++) {
            if (!claimed.contains(day)) {
                return day;
            }
        }
        return 1;
    }

    public LocalDate getLastClaimDate(Player player) {
        String key = normalizeKey(resolvePlayerKey(player));
        String raw = props.getProperty(key + ".lastClaimDate", "");
        if (raw.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(raw.trim());
        } catch (Exception ex) {
            return null;
        }
    }

    public boolean canClaimToday(Player player) {
        LocalDate lastClaim = getLastClaimDate(player);
        LocalDate today = LocalDate.now();
        return lastClaim == null || lastClaim.isBefore(today);
    }

    public ClaimResult claimToday(
            Player player,
            Inventory inventory,
            ItemRepository itemRepository,
            PlayerRepository playerRepository
    ) {
        if (player == null) {
            return new ClaimResult(false, "Data petualang tidak ditemukan.", null);
        }

        LocalDate today = LocalDate.now();
        LocalDate lastClaim = getLastClaimDate(player);

        if (lastClaim != null && !lastClaim.isBefore(today)) {
            return new ClaimResult(
                    false,
                    "Hadiah hari ini sudah diklaim. Reset otomatis besok (" + today.plusDays(1) + ").",
                    null
            );
        }

        Set<Integer> claimedDays = new LinkedHashSet<>(getClaimedDays(player));
        if (claimedDays.size() >= 7) {
            claimedDays.clear();
        }

        int targetDay = 1;
        for (int day = 1; day <= 7; day++) {
            if (!claimedDays.contains(day)) {
                targetDay = day;
                break;
            }
        }

        DailyReward reward = rewards.get(targetDay - 1);

        if (reward.goldReward() > 0) {
            player.addGold(reward.goldReward());
        }

        StringBuilder notes = new StringBuilder();
        ProfileBorder rewardBorder = reward.border();
        if (rewardBorder != null) {
            if (player.unlockBorder(rewardBorder.getId())) {
                notes.append(" [Border Profil Baru Terbuka!]");
            } else {
                notes.append(" [Border sudah dimiliki]");
            }
        } else if (reward.itemName() != null && !reward.itemName().isBlank() && reward.itemQuantity() > 0) {
            if (inventory != null && itemRepository != null) {
                Optional<Item> foundItem = findMatchingItem(itemRepository, reward.itemName());
                if (foundItem.isPresent()) {
                    inventory.add(player, foundItem.get(), reward.itemQuantity());
                } else {
                    notes.append(" (Item '").append(reward.itemName()).append("' tidak ditemukan di database)");
                }
            }
        }

        if (playerRepository != null) {
            playerRepository.save(player);
        }

        claimedDays.add(targetDay);
        String serializedDays = claimedDays.stream()
                .sorted()
                .map(String::valueOf)
                .collect(Collectors.joining(","));

        String normKey = normalizeKey(resolvePlayerKey(player));
        props.setProperty(normKey + ".claimedDays", serializedDays);
        props.setProperty(normKey + ".lastClaimDate", today.toString());
        saveProperties();

        return new ClaimResult(
                true,
                "Berhasil claim " + reward.title() + ": " + reward.summaryText() + notes + "!",
                reward
        );
    }

    public void resetPlayerProgress(Player player) {
        if (player == null) return;
        String normKey = normalizeKey(resolvePlayerKey(player));
        props.remove(normKey + ".claimedDays");
        props.remove(normKey + ".lastClaimDate");
        saveProperties();
    }

    private Optional<Item> findMatchingItem(ItemRepository itemRepository, String targetName) {
        if (itemRepository == null || targetName == null || targetName.isBlank()) {
            return Optional.empty();
        }
        String trimmed = targetName.trim();
        Optional<Item> exact = itemRepository.findByName(trimmed);
        if (exact.isPresent()) {
            return exact;
        }
        String lower = trimmed.toLowerCase();
        for (Item item : itemRepository.findAll()) {
            if (item.getName() != null && item.getName().toLowerCase().equals(lower)) {
                return Optional.of(item);
            }
        }
        for (Item item : itemRepository.findAll()) {
            if (item.getName() != null && item.getName().toLowerCase().contains(lower)) {
                return Optional.of(item);
            }
        }
        return Optional.empty();
    }

    private String resolvePlayerKey(Player player) {
        if (player == null) {
            return "guest";
        }
        if (player.getUsername() != null && !player.getUsername().isBlank()) {
            return player.getUsername();
        }
        if (player.getId() != null) {
            return "id_" + player.getId();
        }
        if (player.getName() != null && !player.getName().isBlank()) {
            return player.getName();
        }
        return "default_player";
    }

    private String normalizeKey(String raw) {
        if (raw == null || raw.isBlank()) {
            return "default_player";
        }
        return raw.trim().toLowerCase().replaceAll("[^a-z0-9._-]", "_");
    }

    private void loadProperties() {
        if (!Files.exists(STORAGE_PATH)) {
            return;
        }
        try (InputStream in = Files.newInputStream(STORAGE_PATH)) {
            props.load(in);
        } catch (IOException ignored) {
        }
    }

    private void saveProperties() {
        try {
            Path parent = STORAGE_PATH.getParent();
            if (parent != null && !Files.exists(parent)) {
                Files.createDirectories(parent);
            }
            try (OutputStream out = Files.newOutputStream(STORAGE_PATH)) {
                props.store(out, "PlayWa Daily Weeks Progress");
            }
        } catch (IOException ignored) {
        }
    }
}