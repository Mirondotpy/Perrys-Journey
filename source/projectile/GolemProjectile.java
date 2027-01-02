/*
Authors: Vishwa Theivendirarajah
Date modified: 2026/12/30
Description: GolemProjectile class defines the projectiles that the Golem's second phase creates.
    Child of Projectile to inherit all shared projectile properties.
*/

package projectile;

import java.awt.Dimension;
import entity.Player;

public class GolemProjectile extends Projectile {
    // Projectile properties
    public static final int SIZE = 28;
    private static final double SPEED = 3.5;
    private static final double DAMAGE = 1;

    public GolemProjectile(int x, int y, double direction) {
        super(x, y, new Dimension(SIZE, SIZE), direction);
        speed = SPEED;
    }

    // Damage Perry
    @Override
    public void move(Player perry) {
        super.move(perry);
        if (intersects(perry)) {
            perry.damage(DAMAGE);
        }
    }
}
