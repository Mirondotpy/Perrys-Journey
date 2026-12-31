/*
Authors: Vishwa Theivendirarajah, Miron Attard
Date modified: 2026/12/31
Description: Player class represents player-controlled Perry.
    Child of Rectangle to allow for easy drawing and collision detection.
*/
package player;

import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;

import gamelogic.GamePanel;
import enemy.Enemy;
import map.*;

public class Player extends Rectangle {

    // Define player motion and size paramesters
    private static final double X_ACCELERATION_LAND = 1;
    // Top speed in air is 20% faster than on land, this formula takes into account the difference between air and land drag
    private static final double X_ACCELERATION_AIR = 1.2 * X_ACCELERATION_LAND * (1 - GamePanel.AIR_DRAG)/(1 - GamePanel.LAND_DRAG);
    // 50% acceleration when crouching
    private static final double CROUCH_ACCELERATION_MODIFIER = 0.5;
    private static final double JUMP_STRENGTH = 12;
    // 6 frames of coyote time, or 0.1 s
    private static final int COYOTE_FRAMES = 6;
    // 12 frames of dash, or 0.2 s
    private static final int DASH_FRAMES = 12;
    private static final double DASH_SPEED = 12;
    // Player can only dash once per second
    private static final int DASH_COOLDOWN_FRAMES = 60;

    // Dimensions of Perry in different states
    public static final Dimension PLAYER_SIZE_NORMAL = new Dimension(24, 60); // Need to be even numbers for integer division by 2
    public static final Dimension PLAYER_SIZE_CROUCHING = new Dimension(24, 28);

    // Player velocity
    private double yVelocity;
    private double xVelocity;
    // Saves the fractional components of the player's position
    private double yRemainder = 0;
    private double xRemainder = 0;
    // Saves the previous position of the player for use in collision detection
    private int previousX = 0;
    private int previousY = 0;

    // Stores the status of the each key
    private boolean[] movementKeys = new boolean[256];

    // Player states
    private boolean offGround = true;
    private boolean isCrouching = false;
    private boolean isSwimming = false;

    // Jump stuff
    private boolean canJump = true;
    private boolean hasDoubleJump = true;
    private boolean canDoubleJump = false;
    private int coyoteFrames = COYOTE_FRAMES;

    // Dash stuff
    private int dashFrames = 0;
    private int dashDirection = 0;
    private int dashCooldown = 0;
    private int lastHorizontalDirection = -1;

    // Health stuff
    private static final double MAX_HEALTH = 5;
    private static final int I_FRAMES = 60; // 1 second of invincibility after a hit
    private double health = MAX_HEALTH;
    private int iFrames = 0;
    private boolean respawnedFromDeath = false;

    // Player spawn points
    private Point majorSpawnPoint = new Point();
    private Point minorSpawnPoint = new Point();

    // Combat
    private Sword currentSword;
    private int attackCooldown = 0;
    private Rectangle attackHitbox = new Rectangle();
    private double attackDirection = 0;
    private static final double KNOCKBACK_VELOCITY_TRANSFER = 0.5;

    // Keybinds
    private int leftKey = KeyEvent.VK_A;
    private int rightKey = KeyEvent.VK_D;
    private int jumpKey = KeyEvent.VK_W;
    private int crouchKey = KeyEvent.VK_SHIFT;
    private int dashKey = KeyEvent.VK_E;

    // Constructor creates Perry some location with given dimensions
    public Player(int x, int y){
        super(x, y, PLAYER_SIZE_NORMAL.width, PLAYER_SIZE_NORMAL.height);

        currentSword = Sword.DEFAULT;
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
    }

    // Called from GamePanel whenever a mouse click is detected
    public void mousePressed(MouseEvent e) {
        // Only activate an attack on left click when the cooldown is over
        if (e.getButton() == MouseEvent.BUTTON1 && attackCooldown == 0) {
            attackCooldown = currentSword.getCooldownTicks();

            // Get direction from player centre to mouse click using trig
            double dx = e.getX() - GamePanel.GAME_WIDTH / 2.0;
            double dy = e.getY() - GamePanel.GAME_HEIGHT / 2.0;
            attackDirection = Math.atan2(dy, dx);            
        }   
    }

    // Called from GamePanel every frame and damages any enemies in the attack range
    public void tryToAttack(ArrayList<Enemy> enemies) {
        // Only try to attack if the sword was just swung
        if (attackCooldown >= currentSword.getCooldownTicks() - currentSword.getSwingFrames()) {
            int size = currentSword.getHitboxSize();
            double attackOriginX = getCenterX() + size * Math.cos(attackDirection);
            double attackOriginY = getCenterY() + size * Math.sin(attackDirection);

            // Define the hitbox where the attack deals damage
            attackHitbox = new Rectangle((int)(attackOriginX - size / 2.0), (int)(attackOriginY - size / 2.0), size, size);

            for (Enemy enemy: enemies) {
                if (attackHitbox.intersects(enemy)) {
                    enemy.damage(currentSword.getDamage());
                    enemy.knockback(currentSword.getKnockback(), attackDirection, xVelocity * KNOCKBACK_VELOCITY_TRANSFER, yVelocity * KNOCKBACK_VELOCITY_TRANSFER);
                }
            }
        }   
    }

    // Called from GamePanel, updates the current location of the player based on gravity and water
    public void move(GameMap map) {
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

        // A blocked uncrouch should be retried as soon as the player has room.
        if (isCrouching && !movementKeys[crouchKey]) {
            tryToUncrouch(map);
        }

        // Update coyote time
        if (!offGround && !isSwimming) {
            coyoteFrames = COYOTE_FRAMES;
        } else if (coyoteFrames > 0) {
            coyoteFrames--;
        }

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
            respawnAtMinor(); // Player fell out of the world, respawn them
        }

        // Update minor and major checkpoints when their tiles are touched.
        Point touchedMinorSpawnPoint = map.getSpawnPointTouching(this, Tile.MINORCHECKPOINT);
        if (touchedMinorSpawnPoint != null) {
            setMinorSpawnPoint(touchedMinorSpawnPoint);
        }

        Point touchedMajorSpawnPoint = map.getSpawnPointTouching(this, Tile.MAJORCHECKPOINT);
        if (touchedMajorSpawnPoint != null) {
            setMajorSpawnPoint(touchedMajorSpawnPoint);
        }

        // Respawn the player if touching void
        if (map.isInVoid(this)) {
            respawnAtMinor();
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
                        // Give some small velocity if pushing against the wall to ensure that the player makes it into small gaps
                        xVelocity = (movementKeys[rightKey] && !movementKeys[leftKey] ? 1 : 0);
                        xRemainder = 0;
                    }
                    else if (previousX >= tile.x + tile.width) { // Moving left
                        x = tile.x + tile.width;
                        // Same here, but negative velocity and A instead of D
                        xVelocity = (movementKeys[leftKey] && !movementKeys[rightKey] ? -1 : 0);;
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
                // Set the player's y position to just touch the side of the tile based on the direction they're travelling
                if (previousY + this.height <= tile.y) { // Moving down
                    y = tile.y - this.height;
                    yVelocity = 0;
                    yRemainder = 0;
                    // Ground was hit, reactivate double jump
                    canDoubleJump = true;
                }
                else if (previousY >= tile.y + tile.height) { // Moving up
                    y = tile.y + tile.height;
                    yVelocity = 0;
                    yRemainder = 0;
                }
            }
        }
    }

    // Called from GamePanel, moves player based on input (key presses)
    public void handlePlayerInput() {
        // Stores amount to change velocity by for easy modification
        double yAcceleration;
        double xAcceleration;
        // -1 if left control, 1 if right control, 0 if none or both
        int leftRightKeys = (movementKeys[rightKey] ? 1 : 0) - (movementKeys[leftKey] ? 1 : 0);
        // -1 if crouch, 1 if jump, 0 if none or both. Exclusively used for swimming 
        int upDownSwimming = (movementKeys[jumpKey] ? 1 : 0) - (movementKeys[crouchKey] ? 1 : 0);

        // Decrement dash cooldown frames if a dash happened recently
        if (dashCooldown > 0) {
            dashCooldown--;
        }

        // Decrement attack cooldown frames if an attack happened recently
        if (attackCooldown > 0) {
            attackCooldown--;
        }

        // Decrement i-frames if damage happened recently
        if (iFrames > 0) {
            iFrames--;
        }

        if (dashCooldown == 0 && movementKeys[dashKey]) {
            // Set dash direction to direction of motion
            if (xVelocity > 0) {
                dashDirection = 1;
            } else if (xVelocity < 0) {
                dashDirection = -1;
            // Otherwise, use last direction of motion
            } else {
                dashDirection = lastHorizontalDirection;
            }

            // Start dashing, and set the dash cooldown
            dashFrames = DASH_FRAMES;
            dashCooldown = DASH_COOLDOWN_FRAMES;
        }

        // Accelerate in the x direction based on key input and conditions
        if (dashFrames > 0) {
            xVelocity = dashDirection * DASH_SPEED;
            dashFrames--;
        }
        else {
            xAcceleration = leftRightKeys;
            if (isSwimming) {
                xAcceleration *= GamePanel.WATER_DRAG;
            }
            if (offGround && !isSwimming) {
                xAcceleration *= X_ACCELERATION_AIR;
            } else {
                xAcceleration *= X_ACCELERATION_LAND;
            }
            if (isCrouching) {
                xAcceleration *= CROUCH_ACCELERATION_MODIFIER;
            }
            xVelocity += xAcceleration;
        }

        if (leftRightKeys != 0) {
            lastHorizontalDirection = leftRightKeys;
        } else if (xVelocity > 0) {
            lastHorizontalDirection = 1;
        } else if (xVelocity < 0) {
            lastHorizontalDirection = -1;
        }

        // Jump on jump press unless current press was already used to jump
        // Allow coyote frames instead of grounded condition
        if (movementKeys[jumpKey] && canJump && (!offGround || coyoteFrames > 0)) {
            yAcceleration = -JUMP_STRENGTH;
            if (isSwimming) {
                yAcceleration *= GamePanel.WATER_DRAG;
            }
            yVelocity = yAcceleration; // A jump sets velocity instead of subtracting

            offGround = true;
            canJump = false; // Can't jump again until W is released
            coyoteFrames = 0; // Jump has happened, prevent double-jumping with coyote time
        }

        // If player has double jump ability and condition is right, perform a double jump on jump press
        if (movementKeys[jumpKey] && coyoteFrames == 0 && offGround && hasDoubleJump && canDoubleJump && canJump && !isSwimming) {
            yVelocity = -JUMP_STRENGTH;
            if (dashFrames > 0) {
                dashFrames = 0;
            } else if (leftRightKeys * xVelocity < 0) {
                xVelocity *= -1;
            }
            canDoubleJump = false; // Can't double jump again ground is hit
            canJump = false; // Can't jump again until jump is released
        }

        if (isSwimming) {
            // Use x acceleration on land for vertical acceleration while swimming
            yAcceleration = upDownSwimming * X_ACCELERATION_LAND;
            if (isCrouching) {
                yAcceleration *= GamePanel.WATER_DRAG; // Prevents crouching from dropping too fast
            }
            yVelocity -= yAcceleration;

            if (canDoubleJump) {
                canDoubleJump = false; // Can't double jump right out of water
            }   
        }

        if (!movementKeys[jumpKey] && !canJump) {
            canJump = true; // Jump is released, allow jumping again
        }

        if (movementKeys[crouchKey] && !isCrouching) {
            isCrouching = true; // crouch is pressed, activate crouch
            width = PLAYER_SIZE_CROUCHING.width;
            height = PLAYER_SIZE_CROUCHING.height;
            y += PLAYER_SIZE_NORMAL.height - PLAYER_SIZE_CROUCHING.height; // Move player down so its feet stay in the same place
        }

        if (movementKeys[KeyEvent.VK_R]) {
            respawnAtMinor();
        }
    }

    // Called every frame when crouch key is released
    private void tryToUncrouch(GameMap map) {
        int standingY = y - (PLAYER_SIZE_NORMAL.height - PLAYER_SIZE_CROUCHING.height);
        Rectangle standingBounds = new Rectangle(x, standingY, PLAYER_SIZE_NORMAL.width, PLAYER_SIZE_NORMAL.height);

        if (standingY >= 0) {
            for (Rectangle tile : map.nearbyTileBoxes(standingBounds, Tile.Type.SOLID)) {
                if (standingBounds.intersects(tile)) {
                    // If uncrouching would make the player intersect a tile, don't uncrouch
                    return;
                }
            }

            // Otherwise, uncrouch
            isCrouching = false;
            width = PLAYER_SIZE_NORMAL.width;
            height = PLAYER_SIZE_NORMAL.height;
            y = standingY;
        }
    }

    // Called from the GamePanel class, draws the player to the screen
    public void draw(Graphics g) {
        // Draw lighter if i-frames are active
        if (iFrames > 0) {
            g.setColor(new Color(128, 128, 255));
        } else {
            g.setColor(Color.blue);
        }
        // Draw the player in the centre of the screen
        g.fillRect((GamePanel.GAME_WIDTH-width)/2, (GamePanel.GAME_HEIGHT-height)/2, width, height);

        // Draw hearts at the top of the screen for health
        g.setColor(Color.red);
        for (int i = 1; i <= Math.ceil(health); i++) {
            g.fillRect((int)(GameMap.TILE_SIZE * (i - 0.5)), GameMap.TILE_SIZE/2, GameMap.TILE_SIZE/2, GameMap.TILE_SIZE/2);
        }

        // Fill in the attack hitbox for debugging
        if (currentSword.getCooldownTicks() - attackCooldown < 5) {
            g.setColor(Color.gray);
            g.fillRect((int)(attackHitbox.x + GamePanel.GAME_WIDTH/2 - getCenterX()), (int)(attackHitbox.y + GamePanel.GAME_HEIGHT/2 - getCenterY()), attackHitbox.width, attackHitbox.height);
        }
    }
    
    // Called when the double jump ability is gained
    public void activateDoubleJump() {
        hasDoubleJump = true;
    }

    public void respawnAtMinor() {
        // Minor respawn doesn't reset health
        respawnAt(minorSpawnPoint);
    }

    public void respawnAtMajor() {
        // Reset health
        health = MAX_HEALTH;

        respawnAt(majorSpawnPoint);
    }

    // Respawns the player at a specified point
    private void respawnAt(Point respawnPoint) {
        // Spawn the player in the middle of the checkpoint tile
        int spawnXPixels = respawnPoint.x * GameMap.TILE_SIZE + (GameMap.TILE_SIZE - Player.PLAYER_SIZE_NORMAL.width)/2;
        int spawnYPixels = respawnPoint.y * GameMap.TILE_SIZE - Player.PLAYER_SIZE_NORMAL.height;

        x = spawnXPixels;
        y = spawnYPixels;

        // Reset velocity and dash
        xVelocity = 0;
        yVelocity = 0;
        dashFrames = 0;
    }

    // Sets the major and minor spawn points to a specified location,
    // since a major spawn point is also a minor one.
    public void setMajorSpawnPoint(Point p) {
        majorSpawnPoint = new Point(p);
        minorSpawnPoint = new Point(p);
    }

    public void setMinorSpawnPoint(Point p) {
        minorSpawnPoint = new Point(p);
    }

    public double getHealth() {
        return health;
    }

    // Checks whether the player just died from losing their health rather than the void
    public boolean consumeRespawnedFromDeath() {
        if (respawnedFromDeath) {
            respawnedFromDeath = false;
            return true;
        }
        return false;
    }

    // Applies damage to the player
    public void damage(double amt) {
        if (iFrames == 0) {
            health -= amt;
            // Set i-frames when damage is taken
            iFrames = I_FRAMES;
        }
        if (health <= 0) {
            respawnedFromDeath = true;
            respawnAtMajor();
        }
    }
}