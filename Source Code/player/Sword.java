/*
Authors: Miron Attard
Date modified: 2026/12/29
Description: Sword enum represents the different types of swords in the game and their properties.
*/
package player;

import map.GameMap;

public enum Sword {
    DEFAULT(1, (GameMap.TILE_SIZE * 3)/2, 12, 20);

    private double damage;
    private int hitboxSize;
    private int cooldownTicks;

    private Sword(double damage, int hitboxSize, int swingTicks, int cooldownTicks) {
        this.damage = damage;
        this.hitboxSize = hitboxSize;
        this.cooldownTicks = cooldownTicks;
    }

    public double getDamage() {
        return damage;
    }

    public int getHitboxSize() {
        return hitboxSize;
    }

    public int getCooldownTicks() {
        return cooldownTicks;
    }
}
