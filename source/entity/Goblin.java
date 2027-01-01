/*
Authors: Miron Attard
Date modified: 2026/12/31
Description: Goblin class defines the Goblin enemy type - has a melee attack and moves fast.
    Child of Enemy to inherit all shared enemy properties.
*/

package entity;

import gamelogic.GamePanel;
import map.GameMap;
import projectile.Projectile;

import java.awt.*;

public class Goblin extends Enemy {
    // Properties of a Slime
    private static final Dimension GOBLIN_SIZE = new Dimension(24, 50);
    private static final double GOBLIN_MAX_HP = 5;

    // Motion stats
    private static final double JUMP_STRENGTH = 12;
    private static final double X_ACCELERATION_LAND = 0.8;
    // Top speed in air is 20% faster than on land, this formula takes into account the difference between air and land drag
    private static final double X_ACCELERATION_AIR = 1.2 * X_ACCELERATION_LAND * (1 - GamePanel.AIR_DRAG)/(1 - GamePanel.LAND_DRAG);

    public Goblin(int x, int y, boolean isArena) {
        super(x, y, GOBLIN_SIZE, GOBLIN_MAX_HP, isArena);
    }

    // Moves the Goblin towards Perry, jumping if stuck
    @Override
    public void move(GameMap map, Player perry) {
        super.move(map, perry);

        double xAcceleration;

        boolean playerInRange = isPlayerInDetectionRange(perry);

        // If player is close, attack them
        if (playerInRange && this.intersects(perry)) {
            attack(perry);
        }
        // Otherwise, try to move towards the player while in range
        else if (playerInRange) {
            // Accelerate towards player
            if (perry.x < this.x) {
                xAcceleration = -1;
            } else {
                xAcceleration = 1;
            }
            // Apply modifiers based on conditions
            if (offGround && !isSwimming) {
                xAcceleration *= X_ACCELERATION_AIR;
            } else {
                xAcceleration *= X_ACCELERATION_LAND;
            }
            if (isSwimming) {
                xAcceleration *= GamePanel.WATER_DRAG;
            }
            xVelocity += xAcceleration;
        }
        else {
            moveTowardOriginalPosition(X_ACCELERATION_LAND);
        }
        
        double dx = perry.getCenterX() - this.getCenterX();
        double dy = perry.getCenterY() - this.getCenterY();
        // Get direction to Perry in using trig
        double direction = Math.atan2(dy, dx);

        // Try to jump if stuck horizontally or Perry is almost directly above
        if (playerInRange && (previousX == x || Math.abs(direction + Math.PI/2.0) < Math.PI/8.0)) {
            if (!offGround) {
                yVelocity = -JUMP_STRENGTH;
            }
            if (isSwimming) {
                yVelocity -= X_ACCELERATION_LAND;
            }
        }
        else if (!playerInRange && previousX == x && !offGround) {
            yVelocity = -JUMP_STRENGTH;
        }
    }

    // Damage Perry
    @Override
    public void attack(Player perry) {
        perry.damage(1);
    }

    // Goblins don't have a special ability
    @Override
    public void specialAbility() {}

    // Goblins don't shoot any projectiles
    @Override
    public Projectile[] shootProjectiles() {
        return new Projectile[0];
    }
}
