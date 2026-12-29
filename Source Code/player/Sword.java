/*
Authors: Miron Attard
Date modified: 2026/12/29
Description: Sword enum represents the different types of swords in the game and their properties.
*/
package player;

import map.GameMap;

public enum Sword {
    DEFAULT(1, GameMap.TILE_SIZE, 8, 30, 4);

    private double damage;
    private int hitboxSize;
    private int swingFrames;
    private int cooldownTicks;
    private double knockback;

    private Sword(double damage, int hitboxSize, int swingFrames, int cooldownTicks, double knockback) {
        this.damage = damage;
        this.hitboxSize = hitboxSize;
        this.swingFrames = swingFrames;
        this.cooldownTicks = cooldownTicks;
        this.knockback = knockback;
    }

    public double getDamage() {
        return damage;
    }

    public int getHitboxSize() {
        return hitboxSize;
    }

    public int getSwingFrames() {
        return swingFrames;
    }

    public int getCooldownTicks() {
        return cooldownTicks;
    }

    public double getKnockback() {
        return knockback;
    }
}
