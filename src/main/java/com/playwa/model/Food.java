package com.playwa.model;

import jakarta.persistence.*;

@Entity @DiscriminatorValue("FOOD")
public class Food extends Item implements Usable {
    private Integer restoreHp;
    private Integer restoreStamina;

    protected Food() {}
    public Food(String name, Rarity rarity, int price, int restoreHp, int restoreStamina) {
        super(name, price, rarity); this.restoreHp = restoreHp; this.restoreStamina = restoreStamina;
    }

    @Override public String getCategory() { return "Makanan"; }
    @Override public String getDescription() { return "HP +" + restoreHp + ", Stamina +" + restoreStamina; }
    @Override public String unavailableReason(Player player) {
        int hpGain = restoreHp == null ? 0 : restoreHp;
        int staGain = restoreStamina == null ? 0 : restoreStamina;
        boolean needHp = hpGain > 0 && player.getHp() < player.getMaxHp();
        boolean needSta = staGain > 0 && player.getStamina() < player.getMaxStamina();
        if (!needHp && !needSta) {
            return staGain > 0 && hpGain > 0
                    ? "HP dan Stamina kamu sudah penuh!"
                    : (staGain > 0 ? "Stamina kamu sudah penuh!" : "HP kamu sudah penuh!");
        }
        return null;
    }
    @Override public String use(Player player) {
        int hpGain = restoreHp == null ? 0 : restoreHp;
        int staGain = restoreStamina == null ? 0 : restoreStamina;
        player.heal(hpGain);
        player.restoreStamina(staGain);
        return player.getName() + " makan " + getName() + " (HP +" + hpGain + ", Stamina +" + staGain + ")";
    }
}
