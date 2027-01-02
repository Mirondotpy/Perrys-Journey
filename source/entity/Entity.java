/*
Authors: Miron Attard
Date modified: 2026/12/31
Description: Entity abstract class holds all the shared properties of an entity that's affected by gravity and collides with walls.
    Child of Rectangle to allow for easy drawing and collision detection.
*/

package entity;

import java.awt.*;

import gamelogic.GamePanel;
import map.GameMap;
import map.Tile;

// Abstract class syntax from https://www.w3schools.com/java/java_abstract.asp
public abstract class Entity extends Rectangle {
    // End citation

    // Object velocity
    protected double yVelocity;
    protected double xVelocity;
    // Saves the fractional components of the object's position
    private double yRemainder = 0;
    private double xRemainder = 0;
    // Saves the previous position of the object for use in collision detection
    protected int previousX = 0;
    protected int previousY = 0;

    // Flags for environmental states
    protected boolean offGround = false;
    protected boolean isSwimming = false;

    // Health stuff
    protected double maxHealth;
    protected double health;
    private final int iFrameLength;
    protected int iFrames = 0;

    protected Entity(int x, int y, Dimension size, double maxHp, int iFrameLength) {
        super(x, y, size.width, size.height);

        // Sets the i-frame length for this entity
        this.iFrameLength = iFrameLength;
        maxHealth = maxHp;
        health = maxHp;
    }

    // Called from GamePanel, updates the current location of the enemy based on gravity and water
    public void move(GameMap map) {
        // Decrement i-frames if damage happened recently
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

    // Called from GamePanel - handles collisions with tiles and passes in the map to access them.
    protected void checkCollision(GameMap map) {
        boolean wasOffGround = offGround;

        // Resolve collisions on each axis
        collideX(map, getWallVelocity());
        collideY(map);

        // Check whether entity is in water and set swimming status accordingly
        isSwimming = map.isInLiquid(this);
        // Check whether entity is standing on terrain and set inAir status accordingly
        offGround = !map.isStandingOnTerrain(this);
        if (wasOffGround && !offGround) {
            onGroundHit();
        }

        // Quick checks for if the entity collides with the sides of the screen - shouldn't happen in a cave world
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
        }
    }

    // Called when the entity transitions from off-ground to grounded.
    protected void onGroundHit() {}

    // Gets the added velocity for entering a gap while falling - 0 by default
    protected double getWallVelocity() {
        return 0;
    }    

    private void collideX(GameMap map, double wallVelocity) {
        // Handle collisions in the x direction with each nearby tile
        for (Rectangle tile : map.nearbyTileBoxes(this, Tile.Type.SOLID)) {
            // Has a collision occured?
            if (this.intersects(tile)) {
                // Does the previous position of the player overlap this tile vertically?
                // This makes sure that horizontal collisions aren't activated when falling on the floor
                if (previousY + this.height > tile.y && previousY < tile.y + tile.height) {
                    // Set x position to just touch the side of the tile based on the direction of travel
                    if (previousX + this.width <= tile.x) { // Moving right
                        x = tile.x - this.width;
                        // Wall velocity allows making it into small gaps when falling
                        xVelocity = wallVelocity;
                        xRemainder = 0;
                    }
                    else if (previousX >= tile.x + tile.width) { // Moving left
                        x = tile.x + tile.width;
                        // Wall velocity allows making it into small gaps when falling
                        xVelocity = wallVelocity;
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

    // Called from the GamePanel class, draws the entity to the screen
    // Abstract class so each type has to implement it
    public abstract void draw(Graphics g, Point topLeft);

    public double getHealth() {
        return health;
    }

    // Apply some amount of damage to the entity
    public void damage(double amt) {
        if (iFrames == 0) {
            health -= amt;
            // Set i-frames when damage is taken
            iFrames = iFrameLength;
        }
    }

    public void knockback(double strength, double direction, double xModifier, double yModifier) {
        // If a hit just happened, activate knockback
        if (iFrames == iFrameLength) {
            xVelocity += strength * Math.cos(direction) + xModifier;
            yVelocity += strength * Math.sin(direction) + yModifier;
        }
    }
}
