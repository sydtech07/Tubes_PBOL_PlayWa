package com.playwa.model;

import jakarta.persistence.*;
import java.util.*;

/** Encapsulation: semua atribut private, perubahan lewat method. */
@Entity
public class Player {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private int level = 1, exp = 0, gold = 100;
    private int hp = 100, maxHp = 100;
    private int stamina = 50, maxStamina = 50;
    private int baseAttack = 5;
    private int weaponBonus = 0;
    private int helmetDef = 0, chestDef = 0, bootsDef = 0;
    private String weaponName, helmetName, chestName, bootsName;
    @Column(unique = true) private String username;
    private String passwordHash;

    // Penyimpanan koleksi border terkunci & border aktif di foto profil
    private String equippedBorder;
    @Column(length = 500)
    private String unlockedBorders = "";

    protected Player() {}
    public Player(String name) { this.name = name; }

    /** Ganti nama karakter (biayanya diurus AccountService). */
    public void rename(String newName) { this.name = newName; }

    /** Kembalikan karakter ke kondisi awal. Username dan password tetap. */
    public void resetProgress() {
        level = 1; exp = 0; gold = 100;
        maxHp = 100; hp = 100; maxStamina = 50; stamina = 50; baseAttack = 5;
        weaponBonus = 0; helmetDef = 0; chestDef = 0; bootsDef = 0;
        weaponName = null; helmetName = null; chestName = null; bootsName = null;
        equippedBorder = null;
        unlockedBorders = "";
    }

    public Player(String name, String username, String passwordHash) { this.name = name; this.username = username; this.passwordHash = passwordHash; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }

    // --- Manajemen Border Profil ---
    public Set<String> getUnlockedBorders() {
        Set<String> set = new LinkedHashSet<>();
        if (unlockedBorders != null && !unlockedBorders.isBlank()) {
            for (String s : unlockedBorders.split(",")) {
                if (!s.isBlank()) set.add(s.trim());
            }
        }
        return set;
    }

    public boolean hasBorder(String borderId) {
        return borderId != null && getUnlockedBorders().contains(borderId.trim());
    }

    public boolean unlockBorder(String borderId) {
        if (borderId == null || borderId.isBlank()) return false;
        Set<String> current = getUnlockedBorders();
        boolean added = current.add(borderId.trim());
        if (added) {
            this.unlockedBorders = String.join(",", current);
        }
        return added;
    }

    public String getEquippedBorder() { return equippedBorder; }

    public boolean equipBorder(String borderId) {
        if (borderId == null || borderId.isBlank()) {
            this.equippedBorder = null;
            return true;
        }
        if (!hasBorder(borderId)) {
            return false;
        }
        this.equippedBorder = borderId.trim();
        return true;
    }

    public void equip(Weapon weapon) { weaponBonus = weapon.getAttackPower(); weaponName = weapon.getName(); }
    public int getTotalAttack() { return baseAttack + weaponBonus; }
    public int getWeaponBonus() { return weaponBonus; }
    public void equip(Armor armor) {
        switch (armor.getSlot()) {
            case HELMET -> { helmetDef = armor.getDefense(); helmetName = armor.getName(); }
            case CHEST -> { chestDef = armor.getDefense(); chestName = armor.getName(); }
            case BOOTS -> { bootsDef = armor.getDefense(); bootsName = armor.getName(); }
        }
    }
    public void unequip(String slot) {
        switch (slot) {
            case "weapon" -> { weaponBonus = 0; weaponName = null; }
            case "helmet" -> { helmetDef = 0; helmetName = null; }
            case "chest" -> { chestDef = 0; chestName = null; }
            case "boots" -> { bootsDef = 0; bootsName = null; }
            default -> { }
        }
    }
    public void unequipByName(String itemName) {
        if (itemName.equals(weaponName)) unequip("weapon");
        if (itemName.equals(helmetName)) unequip("helmet");
        if (itemName.equals(chestName)) unequip("chest");
        if (itemName.equals(bootsName)) unequip("boots");
    }
    public boolean isEquipped(String itemName) {
        return itemName.equals(weaponName) || itemName.equals(helmetName)
                || itemName.equals(chestName) || itemName.equals(bootsName);
    }
    public String getWeaponName() { return weaponName; }
    public String getHelmetName() { return helmetName; }
    public String getChestName() { return chestName; }
    public String getBootsName() { return bootsName; }
    public int getTotalDefense() { return helmetDef + chestDef + bootsDef; }
    public void restoreStamina(int amount) { stamina = Math.min(maxStamina, stamina + amount); }

    public int expToNextLevel() { return level * 100; }

    public boolean gainExp(int amount) {
        exp += amount;
        boolean leveledUp = false;
        while (exp >= expToNextLevel()) {
            exp -= expToNextLevel();
            level++; maxHp += 20; baseAttack += 2; hp = maxHp;
            leveledUp = true;
        }
        return leveledUp;
    }

    public void heal(int amount) { hp = Math.min(maxHp, hp + amount); }
    public void takeDamage(int dmg) { hp = Math.max(0, hp - dmg); }
    public boolean isAlive() { return hp > 0; }
    /** Menambah gold. Jumlah non-positif diabaikan; hasil dibatasi agar tidak overflow jadi negatif. */
    public void addGold(int amount) {
        if (amount <= 0) return;
        gold = (int) Math.min((long) gold + amount, Integer.MAX_VALUE);
    }
    /** Mengurangi gold. Gagal (false) kalau jumlah tidak positif atau gold kurang. */
    public boolean spendGold(int amount) {
        if (amount <= 0 || gold < amount) return false;
        gold -= amount;
        return true;
    }
    public boolean useStamina(int amount) { if (stamina < amount) return false; stamina -= amount; return true; }
    public void rest() { stamina = maxStamina; heal(maxHp / 2); }

    public Long getId() { return id; }
    public String getName() { return name; }
    public int getLevel() { return level; }
    public int getExp() { return exp; }
    public int getGold() { return gold; }
    public int getHp() { return hp; }
    public int getMaxHp() { return maxHp; }
    public int getStamina() { return stamina; }
    public int getMaxStamina() { return maxStamina; }
    public int getBaseAttack() { return baseAttack; }
}