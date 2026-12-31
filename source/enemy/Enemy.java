/*
Authors: Miron Attard
Date modified: 2026/12/29
Description: Enemy abstract class contains shared code for all enemies.
    Child of Rectangle to allow for easy drawing and collision detection.
*/

package enemy;

import gamelogic.GamePanel;
import map.*;
import player.Player;
import projectile.Projectile;

import java.awt.*;

// Abstract class syntax from https://www.w3schools.com/java/java_abstract.asp
public abstract class Enemy extends Rectangle {
    // End citation

    // Keep track of spawn position
    private final int originalX;
    private final int originalY;

    // Enemy velocity
    protected double yVelocity;
    protected double xVelocity;
    // Saves the fractional components of the enemy's position
    private double yRemainder = 0;
    private double xRemainder = 0;
    // Saves the previous position of the enemy for use in collision detection
    protected int previousX = 0;
    protected int previousY = 0;

    // These function the same as the player
    protected boolean offGround = false;
    protected boolean isSwimming = false;

    // Controls whether this enemy is part of an arena
    protected final boolean isArena;

    // Health stuff
    protected double maxHealth;
    protected double health;
    private static int I_FRAMES = 30;
    protected int iFrames = 0;

    protected Enemy(int x, int y, Dimension size, double maxHp, boolean isArena) {
        super(x, y, size.width, size.height);
        
        this.isArena = isArena;
        originalX = x;
        originalY = y;
        maxHealth = maxHp;
        health = maxHp;
    }

    public boolean isFromArena() {
        return isArena;
    }

    protected boolean isPlayerInDetectionRange(Player perry) {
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

    protected void moveTowardOriginalPosition(double xAcceleration, double yAcceleration) {
        if (isAtOriginalPosition()) {
            xVelocity = 0;
            yVelocity = 0;
            return;
        }

        xVelocity += Math.signum(originalX - x) * xAcceleration;
        yVelocity += Math.signum(originalY - y) * yAcceleration;
    }

    // Called from GamePanel, updates the current location of the enemy based on gravity and water
    public void move(GameMap map, Player perry) {
        // Update i-frames
        if (iFrames > 0) {
            iFrames--;
        }

        // Record the previous position
        previousX = x;
        previousY = y;

        // Convert movement to int
        xRemainder += xVelocity;
        yRemainder += yVelocity;
        int xMovement = (int) xRemainder;
        int yMovement = (int) yRemainder;

        // Move that many pixels, and subtract off from remainder (leaving an amount from -1 to 1)
        x += xMovement;
        y += yMovement;
        xRemainder -= xMovement;
        yRemainder -= yMovement;

        // Apply gravity
        if (isSwimming) {
            yVelocity += GamePanel.GRAVITY * GamePanel.WATER_DRAG;
        }
        else {
            yVelocity += GamePanel.GRAVITY;
        }
        
        // Only use air physics if not swimming
        if (offGround && !isSwimming) {
            yVelocity *= GamePanel.AIR_DRAG; // Apply drag on both axes
            xVelocity *= GamePanel.AIR_DRAG;
        }
        else {
            yVelocity *= GamePanel.LAND_DRAG; // Apply drag on both axes
            xVelocity *= GamePanel.LAND_DRAG; // Y is only used when swimming
        }

        checkCollision(map);
    }

    // Called from GamePanel, handles collisions with tiles, and passes in the map to access them.
    private void checkCollision(GameMap map) {
        // Resolve collisions on each axis
        collideX(map);
        collideY(map);

        // Check whether Perry is in water and set swimming status accordingly
        isSwimming = map.isInLiquid(this);
        // Check whether Perry is standing on terrain and set inAir status accordingly
        offGround = !map.isStandingOnTerrain(this);

        // Quick checks for if the enemy collides with the sides of the screen - shouldn't happen in a cave world
        if (x < 0) {
            x = 0;
            xVelocity = 0;
        }
        if (x + width > map.getWorldWidth()) {
            x = map.getWorldWidth() - width;
            xVelocity = 0;
        }
        if (y < 0) {
            y = 0;
            yVelocity = 0;
        }
        if (y + height > map.getWorldHeight()) {
            y = map.getWorldHeight() - height;
            yVelocity = 0;
            offGround = false;
            // Kill the enemy here too
        }

        // Kill the enemy if in the void
        if (map.isInVoid(this)) {
            // Nothing for now
        }
    }

    private void collideX(GameMap map) {
        // Handle collisions in the x direction with each nearby tile
        for (Rectangle tile : map.nearbyTileBoxes(this, Tile.Type.SOLID)) {
            // Has a collision occured?
            if (this.intersects(tile)) {
                // Does the previous position of the player overlap this tile vertically?
                // This makes sure that horizontal collisions aren't activated when falling on the floor
                if (previousY + this.height > tile.y && previousY < tile.y + tile.height) {
                    // Set the player's x position to just touch the side of the tile based on the direction they're travelling
                    if (previousX + this.width <= tile.x) { // Moving right
                        x = tile.x - this.width;
                        xVelocity = 0;
                        xRemainder = 0;
                    }
                    else if (previousX >= tile.x + tile.width) { // Moving left
                        x = tile.x + tile.width;
                        xVelocity = 0;
                        xRemainder = 0;
                    }
                }   
            }
        }
    }

    private void collideY(GameMap map) {
        // Handle collisions in the y direction with each nearby tile
        for (Rectangle tile : map.nearbyTileBoxes(this, Tile.Type.SOLID)) {
            // Has a collision occured?
            if (this.intersects(tile)) {
                // Set the enemy's y position to just touch the side of the tile based on the direction they're travelling
                if (previousY + this.height <= tile.y) { // Moving down
                    y = tile.y - this.height;
                    yVelocity = 0;
                    yRemainder = 0;
                }
                else if (previousY >= tile.y + tile.height) { // Moving up
                    y = tile.y + tile.height;
                    yVelocity = 0;
                    yRemainder = 0;
                }
            }
        }
    }

    // Draws the enemy to the screen
    public void draw(Graphics g, Player perry) {
        // Define the top left corner of the screen in relation to the world origin
        Point topLeft = new Point(
            perry.x + perry.width / 2 - GamePanel.GAME_WIDTH / 2,
            perry.y + perry.height / 2 - GamePanel.GAME_HEIGHT / 2
        );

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
    public abstract Projectile[] shootProjectiles();
}
