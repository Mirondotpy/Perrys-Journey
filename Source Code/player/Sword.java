/*
Authors: Miron Attard
Date modified: 2026/12/29
Description: Sword enum represents the different types of swords in the game and their properties.
*/
package player;

import map.GameMap;

public enum Sword {
    DEFAULT(1, GameMap.TILE_SIZE, 12, 40);

    private double damage;
    private int hitboxSize;
    private int swingTicks;
    private int cooldownTicks;

    private Sword(double damage, int hitboxSize, int swingTicks, int cooldownTicks) {
        this.damage = damage;
        this.hitboxSize = hitboxSize;
        this.swingTicks = swingTicks;
        this.cooldownTicks = cooldownTicks;
    }

    public double getDamage() {
        return damage;
    }

    public int getHitboxSize() {
        return hitboxSize;
    }

    public int getSwingTicks() {
        return swingTicks;
    }

    public int getCooldownTicks() {
        return cooldownTicks;
    }
}
