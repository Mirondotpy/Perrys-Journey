/*
Authors: Miron Attard
Date modified: 2026/12/30
Description: DryadProjectile class defines the projectiles that Dryad enemies create.
    Child of Projectile to inherit all shared projectile properties.
*/

package projectile;

import java.awt.*;

import entity.Player;

public class DryadProjectile extends Projectile {

    private static final int DRYAD_PROJ_SIZE = 10;
    private static final double DRYAD_PROJ_SPEED = 5;

    public DryadProjectile(int x, int y, double dir) {
        super(x, y, new Dimension(DRYAD_PROJ_SIZE, DRYAD_PROJ_SIZE), dir);
        speed = DRYAD_PROJ_SPEED;
    }

    public void move(Player perry) {
        super.move(perry);
        if (this.intersects(perry)) {
            perry.damage(1);
        }
    }
}
