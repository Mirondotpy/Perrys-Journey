/*
Authors: Miron Attard
Date modified: 2026/12/26
Description: Enemy abstract class contains shared code for all enemies.
    Child of Rectangle to allow for easy drawing and collision detection.
*/

package enemy;

import gamelogic.GamePanel;
import map.*;

import java.awt.*;

// Abstract class syntax from https://www.w3schools.com/java/java_abstract.asp
public abstract class Enemy extends Rectangle {
    // End citation

    private final Dimension ENEMY_SIZE;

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
    protected boolean inAir = false;
    protected boolean isSwimming = false;

    protected Enemy(int x, int y, Dimension size) {
        this.ENEMY_SIZE = size;
        
        super(x, y, size.width, size.height);
    }

    // Called from GamePanel, updates the current location of the ball based on gravity and water
    protected void move() {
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
        if (inAir && !isSwimming) {
            yVelocity *= GamePanel.AIR_DRAG; // Apply drag on both axes
            xVelocity *= GamePanel.AIR_DRAG;
        }
        else {
            yVelocity *= GamePanel.LAND_DRAG; // Apply drag on both axes
            xVelocity *= GamePanel.LAND_DRAG; // Y is only used when swimming
        }
    }

    // Called from GamePanel, handles collisions with tiles, and passes in the map to access them.
    public void checkCollision(Map map) {

        Rectangle enemyBounds = new Rectangle(x, y, width, height); // Define the player's bounding box

        // Handle collisions in the x direction with each nearby tile
        for (Rectangle tile : map.nearbyTileBoxes(enemyBounds, Tile.Type.SOLID)) {
            // Has a collision occured?
            if (enemyBounds.intersects(tile)) {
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
                    // Update the position of the player bounds rectangle
                    enemyBounds.setLocation(x, y);
                }   
            }
        }

        // Handle collisions in the y direction with each nearby tile
        for (Rectangle tile : map.nearbyTileBoxes(enemyBounds, Tile.Type.SOLID)) {
            // Has a collision occured?
            if (enemyBounds.intersects(tile)) {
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
                // Update the position of the player bounds rectangle
                enemyBounds.setLocation(x, y);
            }
        }

        // Check whether Perry is in water and set swimming status accordingly
        isSwimming = map.isInLiquid(this);
        // Check whether Perry is standing on terrain and set inAir status accordingly
        inAir = !map.isStandingOnTerrain(this);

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
            inAir = false;
            // Kill the enemy here too
        }

        // Kill the enemy if in the void
        if (map.isInVoid(this)) {
            // Nothing for now
        }
    }

    public void draw(Graphics g) {
        g.setColor(Color.red);
        g.fillRect((GamePanel.GAME_WIDTH-width)/2, (GamePanel.GAME_HEIGHT-height)/2, width, height);
    }
}
