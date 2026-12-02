package com.playwa.service;

import com.playwa.activity.Activity;
import com.playwa.activity.ActivityResult;
import com.playwa.activity.BattleSession;
import com.playwa.dungeon.Dungeon;
import com.playwa.model.Item;
import com.playwa.model.Player;
import com.playwa.repository.ItemRepository;
import com.playwa.repository.BattleRecordRepository;
import com.playwa.repository.PlayerRepository;
import com.playwa.model.BattleRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.LinkedHashMap;
import java.util.Map;

/** Jembatan: jalankan Activity (logika OOP murni) lalu simpan hasilnya ke database. */
@Service
@Transactional
public class GameService {
    private static final Logger LOG = LoggerFactory.getLogger(GameService.class);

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
        }
        players.save(player);
        battleRecords.save(new BattleRecord(player, session, result));
        return result;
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
