package com.playwa.activity;

import com.playwa.model.Item;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Hasil satu aktivitas: log cerita, hadiah EXP/Gold, dan loot. */
public class ActivityResult {
    private final List<String> logs = new ArrayList<>();
    private final Map<String, Integer> loot = new LinkedHashMap<>();
    private int exp, gold;
    private boolean leveledUp;

    public void log(String message) { logs.add(message); }
    public void addLoot(Item item) { if (item != null) addLoot(item.getName(), 1); }
    public void addLoot(String itemName) { addLoot(itemName, 1); }
    public void addLoot(String itemName, int qty) {
        if (itemName != null && !itemName.isBlank() && qty > 0) {
            loot.merge(itemName, qty, Integer::sum);
        }
    }
    public void addExp(int n) { exp += n; }
    public void addGold(int n) { gold += n; }
    public void setLeveledUp(boolean v) { leveledUp = v; }

    public List<String> getLogs() { return logs; }
    public Map<String, Integer> getLoot() { return Collections.unmodifiableMap(loot); }
    public int getExp() { return exp; }
    public int getGold() { return gold; }
    public boolean isLeveledUp() { return leveledUp; }
}
