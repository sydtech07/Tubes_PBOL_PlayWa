package com.playwa.service;

import com.playwa.activity.Activity;
import com.playwa.activity.ActivityResult;
import com.playwa.activity.BattleSession;
import com.playwa.dungeon.Dungeon;
import com.playwa.model.BattleRecord;
import com.playwa.model.Item;
import com.playwa.model.Player;
import com.playwa.model.ProfileBorder;
import com.playwa.repository.BattleRecordRepository;
import com.playwa.repository.ItemRepository;
import com.playwa.repository.PlayerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Jembatan: jalankan Activity (logika OOP murni) lalu simpan hasilnya ke database. */
@Service
@Transactional
public class GameService {
    private static final Logger LOG = LoggerFactory.getLogger(GameService.class);
    public static final int DUNGEON_WINS_PER_BORDER = 3;

    private static final List<ProfileBorder> DUNGEON_BORDER_MILESTONES = List.of(
            ProfileBorder.CRIMSON_EMBER,
            ProfileBorder.FROST_WARD,
            ProfileBorder.VOID_SHADOW,
            ProfileBorder.DRAGON_SCALE,
            ProfileBorder.CELESTIAL_RGB
    );

    private final PlayerRepository players;
    private final ItemRepository items;
    private final Inventory inventory;
    private final BattleRecordRepository battleRecords;

    public GameService(PlayerRepository players, ItemRepository items, Inventory inventory,
                       BattleRecordRepository battleRecords) {
        this.players = players;
        this.items = items;
        this.inventory = inventory;
        this.battleRecords = battleRecords;
    }

    public ActivityResult perform(Player player, Activity activity) {
        ActivityResult result = activity.run(player);

        // Gabungkan loot dengan nama sama supaya jumlahnya tepat dan hanya satu update per item.
        Map<String, Integer> lootCount = new LinkedHashMap<>();
        for (Item loot : result.getLoot()) lootCount.merge(loot.getName(), 1, Integer::sum);

        lootCount.forEach((name, qty) -> {
            Item saved = items.findByName(name).orElse(null);
            if (saved == null) {
                LOG.error("Loot '{}' x{} gagal masuk inventory: nama tidak ada di tabel item.", name, qty);
                result.log("(" + name + " x" + qty + " gagal masuk inventory: item belum ada di database)");
            } else {
                inventory.add(player, saved, qty);
            }
        });

        // Peluang drop border saat menyelesaikan aktivitas Petualangan
        ProfileBorder adventureBorder = tryDropBorder(
                player,
                0.22,
                List.of(ProfileBorder.LAPIS_SENTINEL, ProfileBorder.FOREST_RANGER)
        );
        if (adventureBorder != null) {
            result.log("Hadiah Langka! Border Profil Terbuka: " + adventureBorder.getDisplayName() + "!");
        }

        players.save(player);
        return result;
    }

    /** Starts a player-controlled hunt and persists its stamina cost immediately. */
    public BattleSession startHunt(Player player) {
        BattleSession session = BattleSession.hunt(player);
        players.save(player);
        return session;
    }

    /** Starts a multi-floor, player-controlled dungeon run. */
    public BattleSession startDungeon(Player player, Dungeon dungeon) {
        BattleSession session = BattleSession.dungeon(player, dungeon);
        players.save(player);
        return session;
    }

    /** Persists combat state between turns so a closed app cannot restore lost HP. */
    public void saveCombatPlayer(Player player) {
        players.save(player);
    }

    /** Applies a completed encounter's payout exactly once. */
    public ActivityResult finishBattle(BattleSession session) {
        if (session == null || !session.isComplete()) throw new IllegalStateException("Pertarungan belum selesai.");
        if (session.isPaidOut()) throw new IllegalStateException("Hadiah pertarungan sudah diproses.");

        Player player = session.getPlayer();
        ActivityResult result = new ActivityResult();
        int exp = session.getExpReward();
        int gold = session.getGoldReward();
        result.addExp(exp);
        result.addGold(gold);

        boolean eligible = session.getState() == BattleSession.State.WON
                || session.getState() == BattleSession.State.RETREATED;
        if (eligible) {
            player.addGold(gold);
            result.setLeveledUp(player.gainExp(exp));
            Map<String, Integer> lootCount = new LinkedHashMap<>();
            for (Item loot : session.getLoot()) lootCount.merge(loot.getName(), 1, Integer::sum);
            lootCount.forEach((name, qty) -> {
                Item saved = items.findByName(name).orElse(null);
                if (saved == null) {
                    LOG.error("Loot '{}' x{} tidak ditemukan di database.", name, qty);
                    result.log(name + " x" + qty + " gagal masuk inventori.");
                } else {
                    inventory.add(player, saved, qty);
                    for (int i = 0; i < qty; i++) result.addLoot(saved);
                }
            });

            if (session.getState() == BattleSession.State.WON) {
                boolean isDungeon = session.getDungeon() != null;
                if (isDungeon) {
                    processDungeonBorderMilestone(player, result);
                } else {
                    ProfileBorder huntBorder = tryDropBorder(player, 0.20, List.of(
                            ProfileBorder.LAPIS_SENTINEL,
                            ProfileBorder.FOREST_RANGER
                    ));
                    if (huntBorder != null) {
                        result.log("BORDER_UNLOCKED:" + huntBorder.getId());
                        result.log("Hadiah Kosmetik! Border Profil Terbuka: " + huntBorder.getDisplayName() + "!");
                    }
                }
            }
        }
        players.save(player);
        battleRecords.save(new BattleRecord(player, session, result));
        return result;
    }

    /**
     * Setiap 3x kemenangan dungeon membuka 1 border dungeon secara berurutan
     * dan mencatat progres / hadiahnya ke ActivityResult untuk ditampilkan di layar akhir dungeon.
     */
    private void processDungeonBorderMilestone(Player player, ActivityResult result) {
        long previousWins = battleRecords.countByPlayerAndModeAndOutcome(player, "DUNGEON", "WON");
        long totalWins = previousWins + 1;
        int mod = (int) (totalWins % DUNGEON_WINS_PER_BORDER);

        ProfileBorder nextLocked = findNextLockedDungeonBorder(player);
        if (nextLocked == null) {
            result.log("Semua Border Dungeon telah dikoleksi (" + totalWins + "x menang dungeon).");
            return;
        }

        if (mod == 0) {
            boolean unlocked = player.unlockBorder(nextLocked.getId());
            if (unlocked) {
                result.log("BORDER_UNLOCKED:" + nextLocked.getId());
                result.log("Hadiah Milestone " + totalWins + "x Menang Dungeon! Border Profil Baru Terbuka: "
                        + nextLocked.getDisplayName() + " (Pasang di Pengaturan Akun).");
            }
        } else {
            result.log("BORDER_PROGRESS:" + mod + "/" + DUNGEON_WINS_PER_BORDER + ":" + nextLocked.getId());
            result.log("Progres Border Dungeon: " + mod + "/" + DUNGEON_WINS_PER_BORDER
                    + " kemenangan menuju Border " + nextLocked.getDisplayName() + ".");
        }
    }

    private ProfileBorder findNextLockedDungeonBorder(Player player) {
        if (player == null) return null;
        for (ProfileBorder candidate : DUNGEON_BORDER_MILESTONES) {
            if (!player.hasBorder(candidate.getId())) {
                return candidate;
            }
        }
        return null;
    }

    private ProfileBorder tryDropBorder(Player player, double chance, List<ProfileBorder> pool) {
        if (player == null || pool == null || pool.isEmpty()) return null;
        if (ThreadLocalRandom.current().nextDouble() > chance) return null;

        List<ProfileBorder> locked = new ArrayList<>();
        for (ProfileBorder candidate : pool) {
            if (!player.hasBorder(candidate.getId())) {
                locked.add(candidate);
            }
        }
        if (locked.isEmpty()) return null;

        ProfileBorder chosen = locked.get(ThreadLocalRandom.current().nextInt(locked.size()));
        return player.unlockBorder(chosen.getId()) ? chosen : null;
    }

    /** Mengambil maksimal 30 catatan battle terakhir milik pemain. */
    public java.util.List<BattleRecord> recentBattles(Player player) {
        return battleRecords.findTop30ByPlayerOrderByPlayedAtDescIdDesc(player);
    }

    public String rest(Player player) {
        player.rest();
        players.save(player);
        return "Kamu beristirahat. Stamina penuh, HP " + player.getHp() + "/" + player.getMaxHp();
    }
}