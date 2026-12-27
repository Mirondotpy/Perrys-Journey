package enemy;

import player.Player;
import gamelogic.GamePanel;

import java.awt.*;

public class Slime extends Enemy {

    // Dimensions of a slime
    private static final Dimension SLIME_SIZE = new Dimension(30, 30);

    // Motion stats
    private static final double JUMP_STRENGTH = 10;
    private static final double JUMP_CHANCE = 0.02; // Chance per tick
    private static final double X_ACCELERATION_LAND = 0.5;
    // Top speed in air is 20% faster than on land, this formula takes into account the difference between air and land drag
    private static final double X_ACCELERATION_AIR = 1.2 * X_ACCELERATION_LAND * (1 - GamePanel.AIR_DRAG)/(1 - GamePanel.LAND_DRAG);

    public Slime(int x, int y) {
        super(x, y, SLIME_SIZE);
    }

    public void move(Player perry) {
        super.move(perry);

        double xAcceleration;
        if (perry.x < this.x) { // Player is to slime's left
            xAcceleration = -1;
        } else {
            xAcceleration = 1;
        }
        if (inAir && !isSwimming) {
            xAcceleration *= X_ACCELERATION_AIR;
        } else {
            xAcceleration *= X_ACCELERATION_LAND;
        }
        if (isSwimming) {
            xAcceleration *= GamePanel.WATER_DRAG;
        }
        xVelocity += xAcceleration;

        // Try to jump if stuck horizontally, and randomly on every tick
        if (!inAir && (previousX == x || Math.random() < JUMP_CHANCE)) {
            
            inAir = true;
            yVelocity = -JUMP_STRENGTH;
        }
    }

    public void attack(Player perry) {

    }

    public void specialAbility() {

    }
}
