package com.playwa.model;

/** Interface: item yang bisa dipakai pemain. */
public interface Usable {
    String use(Player player);

    /** Mencegah consumable dipakai ketika tidak ada stat yang bisa dipulihkan. */
    default boolean canUse(Player player) { return true; }

    default String unavailableMessage(Player player) { return "Item ini belum bisa digunakan."; }

    /** Potion habis setelah dipakai, senjata tidak. */
    default boolean isConsumedOnUse() { return true; }
}
