package projectile;

import java.awt.Dimension;
import player.Player;

/*
 * Projectile used by Golem phase-two rocks.
 * It inherits movement and drawing from Projectile.
 */
public class GolemProjectile extends Projectile {
    // Projectile appearance, travel speed, and damage.
    public static final int SIZE = 28;
    private static final double SPEED = 3.5;
    private static final double DAMAGE = 1;

    public GolemProjectile(int x, int y, double direction) {
        super(x, y, new Dimension(SIZE, SIZE), direction);
        speed = SPEED;
    }

    // Use inherited straight-line movement, then damage Perry on intersection.
    @Override
    public void move(Player perry) {
        super.move(perry);
        if (intersects(perry)) {
            perry.damage(DAMAGE);
        }
    }
}
