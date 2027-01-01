/*
Authors: Miron Attard
Date modified: 2026/12/31
Description: Bat class defines the Bat enemy type - can fly and has a dash attack.
    Child of Enemy to inherit all shared enemy properties.
*/

package entity;

import gamelogic.GamePanel;
import map.GameMap;
import projectile.Projectile;

import java.awt.*;

public class Bat extends Enemy {
    // Properties of a Bat
    private static final Dimension BAT_SIZE = new Dimension(50, 24);
    private static final double BAT_MAX_HP = 3;

    // Motion stats
    private static final double DASH_STRENGTH = 6;
    private static final double DASH_CHANCE = 0.03; // Chance per tick
    private static final int DASH_COOLDOWN = 60; // Can dashes once every second
    private static final double ACCELERATION = 0.3;
    private int dashCooldown = 0;
    // Flees once closer than 5 tiles from player
    private static final double FLEE_DISTANCE = 5 * GameMap.TILE_SIZE;
    // Dash has an inaccuracy of 1/8 pi in either direction
    private static final double DASH_INACCURACY = Math.PI/8.0;

    public Bat(int x, int y, boolean isArena) {
        super(x, y, BAT_SIZE, BAT_MAX_HP, isArena);
    }

    // Moves the Bat towards Perry through the air
    @Override
    public void move(GameMap map, Player perry) {
        super.move(map, perry);
        offGround = true; // Bats fly, so they're always in air

        // Cancel gravity by acceleraing in the opposite direction
        // Doing this after drag gives a slight upwards drift
        if (isSwimming) {
            yVelocity -= GamePanel.GRAVITY * GamePanel.WATER_DRAG;
        }
        else {
            yVelocity -= GamePanel.GRAVITY;
        }

        // If touching player, attack them
        if (isPlayerInDetectionRange(perry) && this.intersects(perry)) {
            attack(perry);
        }
        // Otherwise, try to move towards the player while in range
        else if (isPlayerInDetectionRange(perry)) {
            // Try to dash randomly
            if (Math.random() < DASH_CHANCE && dashCooldown == 0) {
                double dx = perry.getCenterX() - this.getCenterX();
                double dy = perry.getCenterY() - this.getCenterY();
                // Get direction to dash in using trig
                double direction = Math.atan2(dy, dx);
                // Change direction by a random amount
                direction += (Math.random() - 0.5) * 2 * DASH_INACCURACY;
                
                double dashAmount = DASH_STRENGTH;
                
                // If Perry gets close to the Bat, dash away instead
                if (Math.hypot(dx, dy) < FLEE_DISTANCE) {
                    dashAmount = -dashAmount;
                }
                
                xVelocity += dashAmount * Math.cos(direction);
                yVelocity += dashAmount * Math.sin(direction);

                // Activate the dash cooldown
                dashCooldown = DASH_COOLDOWN;
            }
        }   
        else {
            moveTowardOriginalPosition(ACCELERATION, ACCELERATION);
        }
        
        if (dashCooldown > 0) {
            dashCooldown--;
        }
    }

    // Damage Perry
    @Override
    public void attack(Player perry) {
        perry.damage(1);
    }

    // Bats don't have a special ability
    @Override
    public void specialAbility() {}

    // Bats don't shoot projectiles
    @Override
    public Projectile[] shootProjectiles() {
        return new Projectile[0];
    }
}
