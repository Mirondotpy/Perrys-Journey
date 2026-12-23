/*
Authors: Vishwa Theivendirarajah, Miron Attard
Date modified: 2026/12/23
Description: Player class represents player-controlled Perry.
    Child of Rectangle to allow for easy drawing and collision detection.
*/

import java.awt.*;
import java.awt.event.*;

public class Player extends Rectangle {

    // Define player motion and size paramesters
    public static final int PLAYER_WIDTH = 30;
    public static final int PLAYER_HEIGHT = 60;
    public static final double X_ACCELERATION_LAND = 1;
    public static final double X_ACCELERATION_AIR = X_ACCELERATION_LAND * 1.1 * (1 - GamePanel.AIR_DRAG)/(1 - GamePanel.LAND_DRAG); // This formula makes the top speed on air and land the same
    public static final double JUMP_STRENGTH = 12;

    public double yVelocity;
    public double xVelocity;
    // Saves the fractional components of the paddle's position
    private double yRemainder = 0;
    private double xRemainder = 0;
    // Saves the previous position of the player for use in collision detection
    private int previousX = 0;
    private int previousY = 0;

    // Stores the status of the each key
    private boolean[] movementKeys = new boolean[256];
    
    // Flag for in air
    private boolean inAir = true;

    // Jump stuff
    private boolean canJump = true;
    private boolean hasDoubleJump = false;
    private boolean canDoubleJump = false;

    // Constructor creates Perry some location with given dimensions
    public Player(int x, int y){
        super(x, y, PLAYER_WIDTH, PLAYER_HEIGHT);
    }

    // Called from GamePanel when any keyboard input is detected, saves it in the array
    public void keyPressed(KeyEvent e){
        if (e.getKeyCode() < movementKeys.length) {
            movementKeys[e.getKeyCode()] = true;
        }
    }

    // Called from GamePanel when any key is released, saves that key press in the array
    public void keyReleased(KeyEvent e){
        if (e.getKeyCode() < movementKeys.length) {
            movementKeys[e.getKeyCode()] = false;
        }

        if (e.getKeyCode() == KeyEvent.VK_W) {
            canJump = true; // W is released, allow jumping again
        }
    }

    // Called from GamePanel whenever a mouse click is detected
    public void mousePressed(MouseEvent e){

    }

    // Called from GamePanel, updates the current location of the ball based on gravity and key presses
    public void move() {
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

        if (inAir) {
            yVelocity += GamePanel.GRAVITY; // Apply gravity in air

            yVelocity *= GamePanel.AIR_DRAG; // Apply drag on both axes
            xVelocity *= GamePanel.AIR_DRAG;
        }
        else {
            xVelocity *= GamePanel.LAND_DRAG; // We don't need to apply vertical drag on land, just horizontal
        }
    }
    
    public void handlePlayerInput() {
        if (inAir) {
            xVelocity += (X_ACCELERATION_AIR * ((movementKeys[KeyEvent.VK_D] ? 1 : 0) - (movementKeys[KeyEvent.VK_A] ? 1 : 0))); // Accelerate in the x direction based on key input

            // If player has double jump ability and condition is right, perform a double jump on W press
            if (movementKeys[KeyEvent.VK_W] && hasDoubleJump && canDoubleJump && canJump) {
                yVelocity = -JUMP_STRENGTH;
                canDoubleJump = false; // Can't double jump again ground is hit
                canJump = false; // Can't jump again until W is released
            }
        }
        else {
            xVelocity += (X_ACCELERATION_LAND * ((movementKeys[KeyEvent.VK_D] ? 1 : 0) - (movementKeys[KeyEvent.VK_A] ? 1 : 0))); // Accelerate in the x direction based on key input

            // Jump on W press unless current press was already used to jump
            if (movementKeys[KeyEvent.VK_W] && canJump) {
                yVelocity = -JUMP_STRENGTH;
                inAir = true;
                canJump = false; // Can't jump again until W is released
            }
        }
    }

    // Called from GamePanel, handles collisions with tiles, and passes in the map to access them.
    public void checkCollision(Map map) {

        Rectangle playerBounds = new Rectangle(x, y, width, height); // Define the player's bounding box

        // Quick checks for if the player collides with the sides of the screen - shouldn't happen in a cave world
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
        }

        // Update the position of the player bounds rectangle
        playerBounds.setLocation(x, y);

        // Handle collisions in the x direction with each nearby tile
        for (Rectangle tile : map.nearbyTerrain(playerBounds)) {
            // Has a collision occured?
            if (playerBounds.intersects(tile)) {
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
                    playerBounds.setLocation(x, y);
                }   
            }
        }

        // Update the position of the player bounds rectangle
        playerBounds.setLocation(x, y);

        // Handle collisions in the x direction with each nearby tile
        for (Rectangle terrain : map.nearbyTerrain(playerBounds)) {
            // Has a collision occured?
            if (playerBounds.intersects(terrain)) {
                // Set the player's y position to just touch the side of the tile based on the direction they're travelling
                if (previousY + this.height <= terrain.y) { // Moving down
                    y = terrain.y - this.height;
                    yVelocity = 0;
                    yRemainder = 0;
                    // Ground was hit, reactivate double jump
                    canDoubleJump = true;
                }
                else if (previousY >= terrain.y + terrain.height) { // Moving up
                    y = terrain.y + terrain.height;
                    yVelocity = 0;
                    yRemainder = 0;
                }
                // Update the position of the player bounds rectangle
                playerBounds.setLocation(x, y);
            }
        }

        // Check whether Perry is standing on terrain and set inAir status accordingly
        inAir = !map.isStandingOnTerrain(this);
    }

    // Called from the GamePanel class, draws the player to the screen
    public void draw(Graphics g) {
        g.setColor(Color.blue);
        g.fillRect((GamePanel.GAME_WIDTH-PLAYER_WIDTH)/2, (GamePanel.GAME_HEIGHT-PLAYER_HEIGHT)/2, PLAYER_WIDTH, PLAYER_HEIGHT);
    }
    
    public void activateDoubleJump() {
        hasDoubleJump = true;
    }
}