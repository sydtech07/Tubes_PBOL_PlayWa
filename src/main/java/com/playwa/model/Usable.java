package com.playwa.model;

/** Interface: item yang bisa dipakai pemain. */
public interface Usable {
    String use(Player player);

    /** Jika item belum perlu/bisa dipakai sekarang (misal HP penuh), kembalikan alasannya; null jika boleh. */
    default String unavailableReason(Player player) { return null; }

    /** Potion habis setelah dipakai, senjata tidak. */
    default boolean isConsumedOnUse() { return true; }
}
