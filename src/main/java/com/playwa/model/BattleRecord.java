package com.playwa.model;

import com.playwa.activity.ActivityResult;
import com.playwa.activity.BattleSession;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/** Riwayat satu perburuan atau dungeon yang sudah selesai. */
@Entity
@Table(name = "battle_record", indexes = @Index(name = "idx_battle_player_date", columnList = "player_id, played_at"))
public class BattleRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @Column(name = "activity_mode", nullable = false, length = 16)
    private String mode;

    @Column(nullable = false, length = 80)
    private String location;

    @Column(nullable = false, length = 16)
    private String outcome;

    @Column(name = "played_at", nullable = false)
    private LocalDateTime playedAt;

    private int characterLevel;
    private int floorsCleared;
    private int floorCount;
    private int roundsPlayed;
    private int damageDealt;
    private int damageTaken;
    private int criticalHits;
    private int dodges;
    private int itemsUsed;
    private int expReward;
    private int goldReward;

    @Column(nullable = false, length = 500)
    private String lootSummary;

    @Column(name = "combat_log", columnDefinition = "LONGTEXT", nullable = false)
    private String combatLog;

    protected BattleRecord() {}

    public BattleRecord(Player player, BattleSession session, ActivityResult payout) {
        this.player = player;
        this.mode = session.getMode().name();
        this.location = session.getLocationName();
        this.outcome = session.getState().name();
        this.playedAt = LocalDateTime.now();
        this.characterLevel = player.getLevel();
        this.floorsCleared = session.getClearedFloors();
        this.floorCount = session.getFloorCount();
        this.roundsPlayed = session.getRoundsPlayed();
        this.damageDealt = session.getDamageDealt();
        this.damageTaken = session.getDamageTaken();
        this.criticalHits = session.getCriticalHits();
        this.dodges = session.getDodges();
        this.itemsUsed = session.getItemsUsed();
        this.expReward = payout.getExp();
        this.goldReward = payout.getGold();

        Map<String, Integer> loot = new LinkedHashMap<>();
        payout.getLoot().forEach(item -> loot.merge(item.getName(), 1, Integer::sum));
        this.lootSummary = loot.isEmpty() ? "Tidak ada" : loot.entrySet().stream()
                .map(entry -> entry.getKey() + (entry.getValue() > 1 ? " x" + entry.getValue() : ""))
                .collect(Collectors.joining(", "));
        this.combatLog = String.join("\n", session.getTranscript());
    }

    public Long getId() { return id; }
    public Player getPlayer() { return player; }
    public String getMode() { return mode; }
    public String getLocation() { return location; }
    public String getOutcome() { return outcome; }
    public LocalDateTime getPlayedAt() { return playedAt; }
    public int getCharacterLevel() { return characterLevel; }
    public int getFloorsCleared() { return floorsCleared; }
    public int getFloorCount() { return floorCount; }
    public int getRoundsPlayed() { return roundsPlayed; }
    public int getDamageDealt() { return damageDealt; }
    public int getDamageTaken() { return damageTaken; }
    public int getCriticalHits() { return criticalHits; }
    public int getDodges() { return dodges; }
    public int getItemsUsed() { return itemsUsed; }
    public int getExpReward() { return expReward; }
    public int getGoldReward() { return goldReward; }
    public String getLootSummary() { return lootSummary; }
    public String getCombatLog() { return combatLog; }
}
