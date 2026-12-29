/*
Authors: Miron Attard
Date modified: 2026/12/28
Description: Bat class defines the Bat enemy type - can fly and has a dash attack
    Child of Enemy to inherit all shared enemy properties
*/

package enemy;

import gamelogic.GamePanel;
import map.GameMap;
import player.Player;

import java.awt.*;

public class Bat extends Enemy {
    // Properties of a Bat
    private static final Dimension BAT_SIZE = new Dimension(50, 24);
    private static final double BAT_MAX_HP = 3;

    // Motion stats
    private static final double DASH_STRENGTH = 6;
    private static final double DASH_CHANCE = 0.03; // Chance per tick
    private static final int DASH_COOLDOWN = 60; // Can dashes once every second
    private int dashCooldown = 0;
    // Flees once closer than 5 tiles from player
    private static final double FLEE_DISTANCE = 5 * GameMap.TILE_SIZE;
    // Dash has an inaccuracy of 1/8 pi in either direction
    private static final double DASH_INACCURACY = Math.PI/8.0;

    public Bat(int x, int y) {
        super(x, y, BAT_SIZE, BAT_MAX_HP);
    }

    public void move(GameMap map, Player perry) {
        super.move(map, perry);
        inAir = true; // Bats fly, so they're always in air

        // Cancel gravity by acceleraing in the opposite direction
        // Doing this after drag gives a slight upwards drift
        if (isSwimming) {
            yVelocity -= GamePanel.GRAVITY * GamePanel.WATER_DRAG;
        }
        else {
            yVelocity -= GamePanel.GRAVITY;
        }

        // If touching player, attack them
        if (this.intersects(perry)) {
            attack(perry);
        }
        // Otherwise, try to move towards them
        else {
            // Try to dash randomly
            if (Math.random() < DASH_CHANCE && dashCooldown == 0) {
                double dx = perry.getCenterX() - this.getCenterX();
                double dy = perry.getCenterY() - this.getCenterY();
                // Get direction to dash in using trig
                double direction = Math.atan2(dy, dx);
                // Change direction by a random amount
                direction += (Math.random() - 0.5) * 2 * DASH_INACCURACY;
                
                // If Perry gets close to the Bat, dash away
                if (Math.hypot(dx, dy) < FLEE_DISTANCE) {
                    // Find x and y components of dash
                    xVelocity -= DASH_STRENGTH * Math.cos(direction);
                    yVelocity -= DASH_STRENGTH * Math.sin(direction);
                // Otherwise, dash closer
                } else {
                    // Find x and y components of dash
                    xVelocity += DASH_STRENGTH * Math.cos(direction);
                    yVelocity += DASH_STRENGTH * Math.sin(direction);
                }

                // Activate the dash cooldown
                dashCooldown = DASH_COOLDOWN;
            }
        }   
        
        if (dashCooldown > 0) {
            dashCooldown--;
        }
    }

    public void attack(Player perry) {
        perry.damage(1);
    }

    public void specialAbility() {

    }
}
