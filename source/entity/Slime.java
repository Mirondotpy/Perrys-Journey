/*
Authors: Miron Attard
Date modified: 2026/12/31
Description: Slime class defines the Slime enemy type - has a melee attack and jumps around.
    Child of Enemy to inherit all shared enemy properties.
*/

package entity;

import gamelogic.GamePanel;
import map.GameMap;

import java.awt.*;

public class Slime extends Enemy {
    // Properties of a Slime
    private static final Dimension SLIME_SIZE = new Dimension(30, 30);
    private static final double SLIME_MAX_HP = 3;

    // Motion stats
    private static final double JUMP_STRENGTH = 12;
    private static final double JUMP_CHANCE = 0.02; // Chance per tick
    private static final double X_ACCELERATION_LAND = 0.5;
    private static final double KNOCKBACK = 8;
    // Top speed in air is 20% faster than on land, this formula takes into account the difference between air and land drag
    private static final double X_ACCELERATION_AIR = 1.2 * X_ACCELERATION_LAND * (1 - GamePanel.AIR_DRAG)/(1 - GamePanel.LAND_DRAG);

    public Slime(int x, int y, boolean isArena) {
        super(x, y, SLIME_SIZE, SLIME_MAX_HP, isArena);
    }

    // Moves the Slime towards Perry, jumping randomly and when stuck
    @Override
    public void move(GameMap map, Player perry) {
        super.move(map, perry);

        double xAcceleration;

        boolean playerInRange = canSeePlayer(perry);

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

        // Try to jump if stuck horizontally, Perry is almost directly above, or randomly each tick
        if (playerInRange && (previousX == x || Math.abs(direction + Math.PI/2.0) < Math.PI/8.0 || Math.random() < JUMP_CHANCE)) {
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
        // Always knock the player up
        double kbDirection = Math.atan2(-Math.abs(yVelocity), xVelocity);
        perry.knockback(KNOCKBACK, kbDirection, 0, 0);
        perry.damage(1);
    }

    // Slimes don't have a special ability
    @Override
    public void specialAbility() {}
}
