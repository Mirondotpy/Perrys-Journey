/*
Authors: Miron Attard
Date modified: 2026/12/31
Description: Dryad class defines the Dryad enemy type - moves by teleporting and shoots projectiles.
    Child of Enemy to inherit all shared enemy properties.
*/

package entity;

import gamelogic.GamePanel;
import map.GameMap;
import projectile.DryadProjectile;
import projectile.GolemProjectile;

import java.awt.*;

public class Dryad extends Enemy {
    
    // Properties of a Slime
    private static final Dimension DRYAD_SIZE = new Dimension(24, 50);
    private static final double DRYAD_MAX_HP = 5;

    // Teleport and projectile stuff
    private static final double TELEPORT_CHANCE = 0.03;
    private static final int TELEPORT_COOLDOWN = 300;
    private int teleportCooldown = 0;
    private static final int PROJECTILE_COOLDOWN = 30;
    private int projectileCooldown = 0;
    
    public Dryad(int x, int y, boolean isArena) {
        super(x, y, DRYAD_SIZE, DRYAD_MAX_HP, isArena);
    }

    @Override
    public void move(GameMap map, Player perry) {
        super.move(map, perry);
        
        // Decrement the projectile cooldown
        if (projectileCooldown > 0) {
            projectileCooldown--;
        } 
    }

    // Dryads don't have a melee atack
    @Override
    public void attack(Player perry) {}

    // Shoot a dryad projectile at the player
    @Override
    public DryadProjectile[] shootProjectiles(Player perry) {
        if (projectileCooldown == 0) {
            projectileCooldown = PROJECTILE_COOLDOWN;

            double direction = Math.atan2(perry.getCenterY() - getCenterY(), perry.getCenterX() - getCenterX());
            // Center the projectile on the Dryad.
            int projectileX = (int) getCenterX() - GolemProjectile.SIZE / 2;
            int projectileY = (int) getCenterY() - GolemProjectile.SIZE / 2;

            return new DryadProjectile[] {new DryadProjectile(projectileX, projectileY, direction)};
        }
        return new DryadProjectile[0];
    }

    // Teleport to a random spot on the screen
    @Override
    public void specialAbility() {

    }
}
