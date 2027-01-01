package enemy;

import java.awt.Dimension;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

import map.GameMap;
import map.Tile;
import player.Player;
import projectile.GolemProjectile;
import projectile.Projectile;

/*
 * One of two rocks created when Golem enters its second phase.
 * Uses Enemy movement/collision, jump behavior, and a short-ranged flee state.
 */
public class GolemRock extends Enemy {
    // Rock dimensions, health, movement, range, and projectile timing.
    public static final Dimension ROCK_SIZE = new Dimension(48, 48);
    private static final double ROCK_MAX_HP = 5;
    private static final double X_ACCELERATION = 0.45;
    private static final double JUMP_STRENGTH = 18;
    private static final int PROJECTILE_RANGE = 420;
    private static final int FLEE_RANGE = 72;
    private static final int PROJECTILE_COOLDOWN = 75;
    private static final int SEPARATION_RANGE = 240;
    private static final double SEPARATION_ACCELERATION = 0.25;
    private static final double AIR_X_DRAG = 0.94;
    private static final int JUMP_COOLDOWN = 30;

    // Cooldown prevents a rock from firing every frame; target is refreshed each move.
    private int projectileCooldown;
    private int jumpCooldown;
    private Player target;
    // Launch state sends each rock to a random destination before normal combat starts.
    private boolean isLaunching = true;
    private int launchFrames = 60;
    private int destinationX;
    private int destinationY;
    private Golem owner;
    private List<GolemRock> nearbyRocks = new ArrayList<>();

    public GolemRock(int x, int y, int destinationX, int destinationY,
            Golem owner, boolean isArena) {
        super(x, y, ROCK_SIZE, ROCK_MAX_HP, isArena);
        this.destinationX = destinationX;
        this.destinationY = destinationY;
        this.owner = owner;
    }

    // Apply rock damage once, then subtract the same hit from Golem's shared health.
    @Override
    public void damage(double amount) {
        if (iFrames == 0) {
            super.damage(amount);
            owner.damageBossHealth();
        }
    }

    // Apply inherited gravity/collision, then choose flee, chase, or projectile behavior.
    @Override
    public void move(GameMap map, Player perry) {
        target = perry;

        if (isLaunching) {
            // Move in a straight launch path for one second, then begin normal AI.
            int destinationDeltaX = destinationX - x;
            int destinationDeltaY = destinationY - y;
            x += (int) ((double) destinationDeltaX / launchFrames);
            y += (int) ((double) destinationDeltaY / launchFrames);
            launchFrames--;
            if (launchFrames <= 0) {
                x = destinationX;
                y = destinationY;
                isLaunching = false;
            }
            return;
        }

        super.move(map, perry);

        // Keep rocks separated when they get too close.
        for (GolemRock rock : nearbyRocks) {
            if (rock == this) {
                continue;
            }
            double dx = getCenterX() - rock.getCenterX();
            double dy = getCenterY() - rock.getCenterY();
            double distance = Math.hypot(dx, dy);
            if (distance <= SEPARATION_RANGE && distance > 0) {
                xVelocity += Math.signum(dx) * SEPARATION_ACCELERATION;
            }
        }

        if (projectileCooldown > 0) {
            projectileCooldown--;
        }
        if (jumpCooldown > 0) {
            jumpCooldown--;
        }

        boolean inProjectileRange = isPlayerInDetectionRange(perry)
            && Math.abs(perry.getCenterX() - getCenterX()) <= PROJECTILE_RANGE;
        boolean inFleeRange = Math.abs(perry.getCenterX() - getCenterX()) <= FLEE_RANGE;

        // Rocks deal damage through the player's existing invulnerability system.
        if (intersects(perry)) {
            perry.damage(1);
        }

        // Flee when Perry is close, chase when in firing range, otherwise return to spawn.
        if (inFleeRange) {
            xVelocity += Math.signum(getCenterX() - perry.getCenterX()) * X_ACCELERATION;
        } else if (inProjectileRange) {
            xVelocity += Math.signum(perry.getCenterX() - getCenterX()) * X_ACCELERATION;
        } else {
            moveTowardOriginalPosition(X_ACCELERATION);
        }

        // Jump from a wall instead of randomly jumping. The inherited physics
        // already handles gravity/collision, while this extra drag controls air speed.
        int wallProbeX = xVelocity < 0 ? x - 2 : x + width;
        int wallProbeWidth = 2;
        Rectangle wallProbe = new Rectangle(wallProbeX, y + 2, wallProbeWidth, height - 4);
        boolean hitWall = false;
        for (Rectangle tile : map.nearbyTileBoxes(wallProbe, Tile.Type.SOLID)) {
            if (wallProbe.intersects(tile)) {
                hitWall = true;
                break;
            }
        }
        if (hitWall && !offGround && jumpCooldown == 0) {
            yVelocity = -JUMP_STRENGTH;
            jumpCooldown = JUMP_COOLDOWN;
        }
        if (offGround) {
            xVelocity *= AIR_X_DRAG;
        }
    }

    public void setNearbyRocks(List<GolemRock> rocks) {
        nearbyRocks = rocks;
    }

    @Override
    protected void attack(Player perry) {
        perry.damage(1);
    }

    // The rock uses shootProjectiles for its attack rather than specialAbility.
    @Override
    public void specialAbility() {}

    // Fire one cube toward Perry after the cooldown, outside the flee range.
    @Override
    public Projectile[] shootProjectiles() {
        if (projectileCooldown > 0 || target == null
            || Math.abs(target.getCenterX() - getCenterX()) > PROJECTILE_RANGE
            || Math.abs(target.getCenterX() - getCenterX()) <= FLEE_RANGE) {
            return new Projectile[0];
        }

        projectileCooldown = PROJECTILE_COOLDOWN;
        double direction = Math.atan2(
            target.getCenterY() - getCenterY(),
            target.getCenterX() - getCenterX()
        );
        // Center the projectile on the rock.
        int projectileX = (int) getCenterX() - GolemProjectile.SIZE / 2;
        int projectileY = (int) getCenterY() - GolemProjectile.SIZE / 2;
        return new Projectile[] {
            new GolemProjectile(projectileX, projectileY, direction)
        };
    }
}
