package com.playwa.activity;

import com.playwa.dungeon.Dungeon;
import com.playwa.dungeon.LootEntry;
import com.playwa.model.Item;
import com.playwa.model.Material;
import com.playwa.model.Player;
import com.playwa.model.monster.Monster;
import com.playwa.model.monster.Goblin;
import com.playwa.model.monster.Orc;
import com.playwa.model.monster.Skeleton;
import com.playwa.model.monster.Slime;
import com.playwa.model.monster.Spider;
import com.playwa.model.monster.Wolf;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

/** State for one player-controlled encounter or multi-floor dungeon run. */
public final class BattleSession {
    public enum Mode { HUNT, DUNGEON }
    public enum State { ACTIVE, WON, LOST, RETREATED, FLED }

    private static final Random RNG = new Random();
    private final Player player;
    private final Mode mode;
    private final Dungeon dungeon;
    private final List<Item> loot = new ArrayList<>();
    private final List<String> feed = new ArrayList<>();
    private final List<String> transcript = new ArrayList<>();
    private Monster monster;
    private int monsterMaxHp, round = 1, floor = 1, clearedFloors, exp, gold;
    private int roundsPlayed, criticalHits, dodges, damageDealt, damageTaken, itemsUsed;
    private boolean guardNext, paidOut;
    private State state = State.ACTIVE;

    private BattleSession(Player player, Mode mode, Dungeon dungeon) {
        this.player = player;
        this.mode = mode;
        this.dungeon = dungeon;
    }

    public static BattleSession hunt(Player player) {
        if (player == null || !player.isAlive()) throw new IllegalArgumentException("HP kamu 0. Istirahat dulu sebelum berburu.");
        if (!player.useStamina(15)) throw new IllegalArgumentException("Stamina kurang untuk berburu (butuh 15). Istirahat dulu.");
        BattleSession session = new BattleSession(player, Mode.HUNT, null);
        session.log("Kamu memasuki area perburuan. Siapkan dirimu!");
        session.startHuntMonster();
        return session;
    }

    public static BattleSession dungeon(Player player, Dungeon dungeon) {
        if (player == null || !player.isAlive()) throw new IllegalArgumentException("HP kamu 0. Istirahat dulu sebelum masuk dungeon.");
        if (player.getLevel() < dungeon.getMinLevel())
            throw new IllegalArgumentException(dungeon.getName() + " membutuhkan level " + dungeon.getMinLevel() + ".");
        if (!player.useStamina(dungeon.getStaminaCost()))
            throw new IllegalArgumentException("Stamina kurang untuk dungeon ini.");
        BattleSession session = new BattleSession(player, Mode.DUNGEON, dungeon);
        session.log("Kamu memasuki " + dungeon.getName() + ". " + dungeon.getFloors() + " lantai menantimu.");
        session.startDungeonFloor();
        return session;
    }

    private void startHuntMonster() {
        List<Supplier<Monster>> spawns = new ArrayList<>(List.of(Goblin::new, Slime::new));
        if (player.getLevel() >= 3) { spawns.add(Wolf::new); spawns.add(Spider::new); }
        if (player.getLevel() >= 5) spawns.add(Skeleton::new);
        if (player.getLevel() >= 7) spawns.add(Orc::new);
        monster = spawns.get(RNG.nextInt(spawns.size())).get();
        monsterMaxHp = monster.getHp();
        log(BattleNarrator.encounter(monster.getName()) + " (HP " + monsterMaxHp + ")");
    }

    private void startDungeonFloor() {
        boolean boss = floor == dungeon.getFloors();
        monster = boss ? dungeon.spawnBoss() : dungeon.spawnMonster();
        monsterMaxHp = monster.getHp();
        log("LANTAI " + floor + (boss ? "  •  BOSS" : "") + " — " + BattleNarrator.encounter(monster.getName()));
        log(monster.getName() + " memiliki " + monsterMaxHp + " HP.");
    }

    public void attack() {
        ensureActive();
        roundsPlayed++;
        int damage = player.getTotalAttack() + RNG.nextInt(4);
        boolean critical = RNG.nextInt(100) < 15;
        if (critical) { damage *= 2; criticalHits++; }
        int hpBefore = monster.getHp();
        monster.takeDamage(damage);
        damageDealt += hpBefore - monster.getHp();
        log(BattleNarrator.playerHit(monster.getName(), damage));
        if (critical) log("CRITICAL HIT! Seranganmu menghasilkan damage ganda.");
        if (!monster.isAlive()) { monsterDefeated(); return; }
        enemyTurn();
    }

    public void defend() {
        ensureActive();
        roundsPlayed++;
        guardNext = true;
        log("Kamu mengangkat pertahanan dan bersiap menahan serangan.");
        enemyTurn();
    }

    /** The supplied message is returned by Inventory.useItem after consuming and saving the item. */
    public void useItem(String message) {
        ensureActive();
        roundsPlayed++; itemsUsed++;
        log(message);
        enemyTurn();
    }

    public void retreat() {
        ensureActive();
        state = mode == Mode.HUNT ? State.FLED : State.RETREATED;
        if (mode == Mode.HUNT) log("Kamu mundur dari perburuan tanpa membawa hadiah.");
        else log("Kamu memilih mundur dari dungeon dan membawa pulang hasil lantai yang sudah ditaklukkan.");
    }

    private int computeEnemyDamage() {
        double rawAttack = monster.attack();
        int minFloorDamage = 1;

        if (mode == Mode.DUNGEON) {
            boolean isBoss = floor == dungeon.getFloors();
            // Makin tinggi lantai, serangan monster makin meningkat signifikan
            double floorScale = 1.0 + Math.max(0, floor - 1) * 0.22;
            double bossScale = isBoss ? 1.50 : 1.0;
            rawAttack = rawAttack * floorScale * bossScale;

            // Defense pemain tetap berpengaruh, tapi tidak meredam habis serangan boss / lantai tinggi
            int effectiveDefense = isBoss
                    ? player.getTotalDefense() / 2
                    : (player.getTotalDefense() * 2) / 3;

            int baseMin = isBoss
                    ? Math.max(12, floor * 5 + dungeon.getMinLevel())
                    : Math.max(2, floor * 2 + (floor / 2));
            int variance = isBoss ? RNG.nextInt(Math.max(4, floor * 2)) : RNG.nextInt(Math.max(2, floor));

            int mitigated = (int) Math.round(rawAttack) - effectiveDefense + variance;
            minFloorDamage = baseMin;
            int finalDamage = Math.max(minFloorDamage, mitigated);
            if (guardNext) {
                finalDamage = Math.max(1, (finalDamage + 1) / 2);
            }
            return finalDamage;
        }

        int damage = Math.max(1, (int) Math.round(rawAttack) - player.getTotalDefense());
        if (guardNext) {
            damage = Math.max(1, (damage + 1) / 2);
        }
        return damage;
    }

    private void enemyTurn() {
        if (!monster.isAlive()) return;
        if (RNG.nextInt(100) < 10) {
            dodges++;
            log("DODGE! Kamu menghindari serangan " + monster.getName() + ".");
        } else {
            int damage = computeEnemyDamage();
            int hpBefore = player.getHp();
            player.takeDamage(damage);
            damageTaken += hpBefore - player.getHp();
            log(BattleNarrator.monsterHit(monster.getName(), damage));
        }
        guardNext = false;
        log("STATUS  •  Kamu " + player.getHp() + "/" + player.getMaxHp()
                + " HP  |  " + monster.getName() + " " + monster.getHp() + "/" + monsterMaxHp + " HP");
        if (!player.isAlive()) defeated();
        else round++;
    }

    private void monsterDefeated() {
        log(BattleNarrator.victory(monster.getName()));
        log("Ronde " + round + " selesai. Kamu " + player.getHp() + "/" + player.getMaxHp() + " HP tersisa.");
        exp += monster.getExpReward();
        gold += monster.getGoldReward();
        if (mode == Mode.HUNT) {
            String drop = switch (monster.getName()) {
                case "Slime" -> "Kulit Slime";
                case "Goblin" -> "Kulit Goblin";
                case "Serigala" -> "Taring Serigala";
                case "Laba-laba" -> "Sutra Laba-laba";
                case "Kerangka" -> "Tulang Kerangka";
                case "Orc" -> "Kulit Orc";
                default -> null;
            };
            if (drop != null && RNG.nextInt(100) < 50) loot.add(new Material(drop, 12));
            state = State.WON;
            return;
        }

        clearedFloors++;
        roll(dungeon.getLootTable(), loot);
        boolean boss = floor == dungeon.getFloors();
        if (boss) roll(dungeon.getBossLoot(), loot);
        if (boss) {
            log("BOSS DITAKLUKKAN! Dungeon berhasil diselesaikan.");
            state = State.WON;
        } else if (player.getHp() * 100 / player.getMaxHp() < 50) {
            log("HP di bawah 50%. Kamu mundur dengan hadiah dari " + clearedFloors + " lantai.");
            state = State.RETREATED;
        } else {
            floor++;
            log("Lantai " + floor + " terbuka. Kamu boleh lanjut atau mundur membawa hasil saat ini.");
            round = 1;
            startDungeonFloor();
        }
    }

    private void defeated() {
        int lost = player.getGold() / 10;
        player.spendGold(lost);
        player.heal(10);
        exp = 0; gold = 0; loot.clear();
        state = State.LOST;
        log("Kamu tumbang dan kehilangan " + lost + " gold. Regu penjaga membawamu kembali dengan 10 HP.");
    }

    private void roll(List<LootEntry> table, List<Item> into) {
        for (LootEntry entry : table) {
            if (RNG.nextInt(100) >= entry.chancePercent()) continue;
            int qty = entry.minQty() + RNG.nextInt(entry.maxQty() - entry.minQty() + 1);
            for (int i = 0; i < qty; i++) into.add(new Material(entry.itemName(), 0));
        }
    }

    private void log(String message) { feed.add(message); transcript.add(message); }

    private void ensureActive() {
        if (state != State.ACTIVE) throw new IllegalStateException("Pertarungan ini sudah selesai.");
    }

    public Player getPlayer() { return player; }
    public Mode getMode() { return mode; }
    public Dungeon getDungeon() { return dungeon; }
    public Monster getMonster() { return monster; }
    public int getMonsterMaxHp() { return monsterMaxHp; }
    public int getRound() { return round; }
    public int getFloor() { return floor; }
    public int getFloorCount() { return dungeon == null ? 1 : dungeon.getFloors(); }
    public String getLocationName() { return mode == Mode.HUNT ? "Area Perburuan" : dungeon.getName(); }
    public int getClearedFloors() { return clearedFloors; }
    public int getExpReward() { return exp; }
    public int getGoldReward() { return gold; }
    public int getRoundsPlayed() { return roundsPlayed; }
    public int getCriticalHits() { return criticalHits; }
    public int getDodges() { return dodges; }
    public int getDamageDealt() { return damageDealt; }
    public int getDamageTaken() { return damageTaken; }
    public int getItemsUsed() { return itemsUsed; }
    public List<Item> getLoot() { return List.copyOf(loot); }
    public List<String> getTranscript() { return List.copyOf(transcript); }
    public State getState() { return state; }
    public boolean isComplete() { return state != State.ACTIVE; }
    public boolean isPaidOut() { return paidOut; }
    public void markPaidOut() { paidOut = true; }
    public List<String> drainFeed() { List<String> lines = List.copyOf(feed); feed.clear(); return lines; }
}