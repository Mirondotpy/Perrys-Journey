/*
Authors: Miron Attard
Date modified: 2026/12/29
Description: Enemy abstract class contains shared code for all enemies.
    Child of Rectangle to allow for easy drawing and collision detection.
*/

package entity;

import gamelogic.GamePanel;
import map.*;
import projectile.Projectile;

import java.awt.*;

// Abstract class syntax from https://www.w3schools.com/java/java_abstract.asp
public abstract class Enemy extends Entity {
    // End citation

    // Keep track of spawn position
    private final int originalX;
    private final int originalY;

    // Controls whether this enemy is part of an arena
    protected final boolean isArena;

    // Health stuff
    private static final int I_FRAMES = 30;

    protected Enemy(int x, int y, Dimension size, double maxHp, boolean isArena) {
        super(x, y, size, maxHp, I_FRAMES);
        
        this.isArena = isArena;
        originalX = x;
        originalY = y;
    }

    public boolean isFromArena() {
        return isArena;
    }

    // Checks whether the player is on screen
    protected boolean canSeePlayer(Player perry) {
        double dx = perry.getCenterX() - getCenterX();
        double dy = perry.getCenterY() - getCenterY();
        return Math.abs(dx) <= GamePanel.GAME_WIDTH / 2.0
            && Math.abs(dy) <= GamePanel.GAME_HEIGHT / 2.0;
    }

    protected boolean isAtOriginalPosition() {
        return Math.abs(x - originalX) <= 1 && Math.abs(y - originalY) <= 1;
    }

    protected void moveTowardOriginalPosition(double xAcceleration) {
        if (isAtOriginalPosition()) {
            xVelocity = 0;
            yVelocity = 0;
            return;
        }

        if (x < originalX) {
            xVelocity += xAcceleration;
        } else if (x > originalX) {
            xVelocity -= xAcceleration;
        }
    }

    // Super implementation doesn't take a player as an argument,
    // whereas enemies need to know where the player is
    public void move(GameMap map, Player perry) {
        super.move(map);
    }

    // Accelerates towards the enemy's spawn position
    protected void moveTowardOriginalPosition(double xAcceleration, double yAcceleration) {
        if (isAtOriginalPosition()) {
            xVelocity = 0;
            yVelocity = 0;
            return;
        }

        xVelocity += Math.signum(originalX - x) * xAcceleration;
        yVelocity += Math.signum(originalY - y) * yAcceleration;
    }

    // Called from GamePanel, handles collisions with tiles, and passes in the map to access them.
    @Override
    protected void checkCollision(GameMap map) {
        super.checkCollision(map);

        // Kill the enemy if in the void
        if (map.isInVoid(this)) {
            health = 0;
        }
    }

    // Draws the enemy to the screen
    @Override
    public void draw(Graphics g, Point topLeft) {

        // Calculate the enemy's location on the screen
        int screenX = this.x - topLeft.x;
        int screenY = this.y - topLeft.y;

        if (screenX < - this.width || screenX > GamePanel.GAME_WIDTH || screenY < - this.height || screenY > GamePanel.GAME_HEIGHT) {
            return; // Don't draw the enemy if it's off-screen
        }

        // Draw lighter if i-frames are active
        if (iFrames > 0) {
            g.setColor(new Color(255, 128, 128));
        } else {
            g.setColor(Color.red);
        }
        g.fillRect(screenX, screenY, width, height);
    }

    public double getHealth() {
        return health;
    }

    public void damage(double amt) {
        if (iFrames == 0) {
            health -= amt;
            // Set i-frames when damage is taken
            iFrames = I_FRAMES;
        }
    }

    public void knockback(double strength, double direction, double xModifier, double yModifier) {
        // If a hit just happened, activate knockback
        if (iFrames == I_FRAMES) {
            xVelocity += strength * Math.cos(direction) + xModifier;
            yVelocity += strength * Math.sin(direction) + yModifier;
        }
    }

    // Abstract attack method - different enemy types implement it different ways
    protected abstract void attack(Player perry);

    // Abstract ability method - different enemy types implement it different ways
    public abstract void specialAbility();

    // Abstract projectile method - different enemy types implement it different ways
    public Projectile[] shootProjectiles(Player perry) {
        // Shoot no projectiles by default
        return new Projectile[0];
    };
}
