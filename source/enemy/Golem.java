package enemy;

// Java AWT Rectangle and Graphics documentation:
// https://docs.oracle.com/en/java/javase/17/docs/api/java.desktop/java/awt/Rectangle.html
// https://docs.oracle.com/en/java/javase/17/docs/api/java.desktop/java/awt/Graphics.html
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;

import gamelogic.GamePanel;
import map.GameMap;
import map.Tile;
import player.Player;
import projectile.Projectile;

/*
 * Golem miniboss.
 * Uses Enemy's shared movement/collision behavior and adds targeting,
 * a ground-level slam, and slam-arm rendering.
 */
public class Golem extends Enemy {
    // Golem hitbox and combat constants.
    private static final Dimension GOLEM_SIZE = new Dimension(96, 240);
    private static final double GOLEM_MAX_HP = 20;
    private static final double X_ACCELERATION = 0.35;
    private static final double SLAM_DAMAGE = 2;
    private static final double CONTACT_DAMAGE = 1;
    // Punch deals less damage than the slam and covers a much larger horizontal area.
    private static final double PUNCH_DAMAGE = 1;
    private static final int SLAM_RANGE = 96;
    private static final int SLAM_COOLDOWN = 90;
    // Punch range, cooldown, extension step, and rectangle height.
    private static final int PUNCH_RANGE = 192;
    private static final int PUNCH_COOLDOWN = 120;
    private static final int PUNCH_STEP = 6;
    private static final int PUNCH_HEIGHT = 48;
    private static final int ARM_WIDTH = 96;
    private static final int ARM_HEIGHT = 48;
    private static final int ARM_DROP_SPEED = 5;
    private static final int SAME_LEVEL_TOLERANCE = 3;

    // Slam state. These fields keep the attack active across frames.
    private boolean isSlamming;
    private boolean slamHasHit;
    private int slamCooldown;
    // Punch state tracks whether the arm is active, retracting, or has already hit.
    private boolean isPunching;
    private boolean isPunchRetracting;
    private boolean punchHasHit;
    private int punchCooldown;
    // Stored direction keeps the punch moving toward its original target.
    private int punchDirection;
    private final Rectangle activeArm = new Rectangle();
    // Second-phase state and the rocks waiting for GamePanel to add to the enemy list.
    private boolean secondPhaseStarted;
    private int secondPhaseDelay = 120;
    private final ArrayList<GolemRock> pendingRocks = new ArrayList<>();

    public Golem(int x, int y, boolean isArena) {
        // Position the Golem's bottom on the tile at/above the arena spawn marker.
        int spawnYOffset = GOLEM_SIZE.height - map.GameMap.TILE_SIZE;
        super(x, y - spawnYOffset, GOLEM_SIZE, GOLEM_MAX_HP, isArena);
    }

    @Override
    public void damage(double amount) {
        // Ignore every hit while the Golem is transforming into its second phase.
        if (secondPhaseStarted) {
            return;
        }
        super.damage(amount);
    }

    // Update inherited physics first, then target the player or run the slam.
    public void move(GameMap map, Player perry) {
        super.move(map, perry);

        // At 10 HP the Golem changes permanently into two rocks.
        if (health <= 10 && !secondPhaseStarted) {
            startSecondPhase();
            return;
        }

        if (secondPhaseStarted) {
            // Remain stationary during the two-second split animation.
            xVelocity = 0;
            yVelocity = 0;
            if (secondPhaseDelay > 0) {
                secondPhaseDelay--;
                return;
            }
            if (secondPhaseDelay == 0) {
                explodeIntoRocks(map);
            }
            return;
        }

        if (slamCooldown > 0) {
            slamCooldown--;
        }

        if (punchCooldown > 0) {
            punchCooldown--;
        }

        if (isSlamming) {
            updateSlam(perry);
            return;
        }
        if (isPunching) {
            updatePunch(map, perry);
            return;
        }

        // Keep contact damage active while the Golem is pursuing the player.
        if (intersects(perry)) {
            perry.damage(CONTACT_DAMAGE);
        }

        // Return to the spawn position while Perry is outside detection range.
        if (!isPlayerInDetectionRange(perry)) {
            moveTowardOriginalPosition(X_ACCELERATION);
            return;
        }

        // Slam only when Perry is at the Golem's ground level and within range.
        boolean isAtSameLevel = Math.abs((y + height) - (perry.y + perry.height)) <= SAME_LEVEL_TOLERANCE;
        boolean isInSlamRange = Math.abs(perry.getCenterX() - getCenterX()) <= SLAM_RANGE;

        if (isAtSameLevel && isInSlamRange && slamCooldown == 0) {
            startSlam(perry);
            return;
        }

        boolean isInPunchRange = Math.abs(perry.getCenterX() - getCenterX()) <= PUNCH_RANGE;
        boolean isPlayerWithinGolemHeight = perry.y + perry.height >= y
            && perry.y <= y + height;
        // Punch only when the player is within range and vertically overlaps the Golem.
        if (isInPunchRange && isPlayerWithinGolemHeight && punchCooldown == 0) {
            startPunch(perry);
            return;
        }

        // Accelerate toward Perry, with signum choosing horizontal direction.
        xVelocity += Math.signum(perry.getCenterX() - getCenterX()) * X_ACCELERATION;
    }

    // Stop the Golem and begin the two-second second-phase transition.
    private void startSecondPhase() {
        secondPhaseStarted = true;
        xVelocity = 0;
        yVelocity = 0;
    }

    // Launch two rocks from the Golem toward opposite locations in the map area.
    private void explodeIntoRocks(GameMap map) {
        int launchDistance = 320;
        for (int index = 0; index < 2; index++) {
            int direction = index == 0 ? -1 : 1;
            int destinationX = x + direction * launchDistance;
            int destinationY = y + height / 2 - GolemRock.ROCK_SIZE.height / 2;
            destinationX = Math.max(0, Math.min(destinationX,
                map.getWorldWidth() - GolemRock.ROCK_SIZE.width));
            destinationY = Math.max(0, Math.min(destinationY,
                map.getWorldHeight() - GolemRock.ROCK_SIZE.height));
            pendingRocks.add(new GolemRock(x + width / 2 - GolemRock.ROCK_SIZE.width / 2,
                y + height / 2 - GolemRock.ROCK_SIZE.height / 2,
                destinationX, destinationY, this, isArena));
        }
        secondPhaseDelay = -1;
    }

    // Reduce the shared boss health once for each successful rock hit.
    public void damageBossHealth() {
        health = Math.max(0, health - 1);
    }

    // GamePanel adds these rocks to the live enemy list after Golem movement.
    public GolemRock[] takePendingRocks() {
        GolemRock[] rocks = pendingRocks.toArray(new GolemRock[0]);
        pendingRocks.clear();
        return rocks;
    }

    // Apply slam damage through the player's existing invulnerability system.
    public void attack(Player perry) {
        perry.damage(SLAM_DAMAGE);
    }

    // Begin a slam and place the arm on the side containing Perry.
    private void startSlam(Player perry) {
        isSlamming = true;
        slamHasHit = false;
        xVelocity = 0;
        yVelocity = 0;

        int armY = y;
        int armX = perryIsLeftOfGolem(perry)
            ? x - ARM_WIDTH / 2
            : x + width - ARM_WIDTH / 2;
        activeArm.setBounds(armX, armY, ARM_WIDTH, ARM_HEIGHT);
    }

    private boolean perryIsLeftOfGolem(Player perry) {
        return perry.getCenterX() < getCenterX();
    }

    // Move the selected arm down; damage Perry once if it intersects.
    private void updateSlam(Player perry) {
        xVelocity = 0;
        activeArm.y += ARM_DROP_SPEED;

        if (!slamHasHit && activeArm.intersects(perry)) {
            attack(perry);
            slamHasHit = true;
        }

        int groundY = y + height - ARM_HEIGHT;
        if (activeArm.y >= groundY) {
            activeArm.y = groundY;
            isSlamming = false;
            slamCooldown = SLAM_COOLDOWN;
        }
    }

    // Begin a horizontal punch toward Perry, independent of Perry's height.
    private void startPunch(Player perry) {
        // Activate punch state and reset one-use hit and retraction flags.
        isPunching = true;
        isPunchRetracting = false;
        punchHasHit = false;
        // Store the target direction once so the Golem does not change direction mid-punch.
        punchDirection = perry.getCenterX() < getCenterX() ? -1 : 1;
        xVelocity = 0;
        yVelocity = 0;

        // Align the punch with Perry's vertical center, but keep the arm within the Golem.
        int punchY = perry.y + perry.height / 2 - PUNCH_HEIGHT / 2;
        int maximumPunchY = y + height - PUNCH_HEIGHT;
        punchY = Math.max(y, Math.min(punchY, maximumPunchY));
        int punchX = punchDirection < 0 ? x : x + width;
        activeArm.setBounds(punchX, punchY, 0, PUNCH_HEIGHT);
    }

    // Extend the punch until it reaches range or a solid tile, then retract it.
    private void updatePunch(GameMap map, Player perry) {
        xVelocity = 0;

        // Calculate the next extension/retraction position and size for this frame.
        int nextLength = activeArm.width + PUNCH_STEP;
        int nextX = punchDirection < 0
            ? activeArm.x - PUNCH_STEP
            : activeArm.x;

        if (!isPunchRetracting) {
            // Test the proposed punch rectangle against solid tiles before moving it.
            Rectangle nextPunch = new Rectangle(nextX, activeArm.y, nextLength, activeArm.height);
            boolean hitsWall = false;
            for (Rectangle tile : map.nearbyTileBoxes(nextPunch, Tile.Type.SOLID)) {
                if (nextPunch.intersects(tile)) {
                    hitsWall = true;
                    break;
                }
            }

            if (hitsWall) {
                // Stop extending if the punch would enter solid terrain.
                isPunchRetracting = true;
            } else if (nextLength >= PUNCH_RANGE) {
                // Cap the punch at its configured maximum range.
                activeArm.setBounds(nextX, activeArm.y, PUNCH_RANGE, activeArm.height);
                isPunchRetracting = true;
            } else {
                // Otherwise, extend the active arm by PUNCH_STEP pixels.
                activeArm.setBounds(nextX, activeArm.y, nextLength, activeArm.height);
            }
        } else {
            // Once fully extended or blocked, shrink the arm back toward the Golem.
            nextLength = activeArm.width - PUNCH_STEP;
            if (nextLength <= 0) {
                // End the punch only after the arm has fully returned.
                activeArm.width = 0;
                isPunching = false;
                punchCooldown = PUNCH_COOLDOWN;
                return;
            }
            nextX = punchDirection < 0
                ? activeArm.x + PUNCH_STEP
                : activeArm.x;
            activeArm.setBounds(nextX, activeArm.y, nextLength, activeArm.height);
        }

        // Damage Perry at most once per punch if the active arm intersects.
        if (!punchHasHit && activeArm.intersects(perry)) {
            perry.damage(PUNCH_DAMAGE);
            punchHasHit = true;
        }
    }

    // Draw the Golem with Enemy, then draw the active slam arms in world-screen coordinates.
    @Override
    public void draw(Graphics g, Player perry) {
        // Hide the Golem once the phase-two rocks have been released.
        if (secondPhaseDelay == -1) {
            return;
        }
        super.draw(g, perry);

        if (!isSlamming && !isPunching) {
            return;
        }

        Point topLeft = new Point(
            perry.x + perry.width / 2 - GamePanel.GAME_WIDTH / 2,
            perry.y + perry.height / 2 - GamePanel.GAME_HEIGHT / 2
        );
        g.setColor(Color.red);
        g.fillRect(activeArm.x - topLeft.x, activeArm.y - topLeft.y,
            activeArm.width, activeArm.height);
    }

    public void specialAbility() {}

    public Projectile[] shootProjectiles() {
        return new Projectile[0];
    }
}
