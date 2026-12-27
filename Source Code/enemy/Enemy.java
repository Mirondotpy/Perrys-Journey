/*
Authors: Miron Attard
Date modified: 2026/12/26
Description: Enemy abstract class contains shared code for all enemies.
    Child of Rectangle to allow for easy drawing and collision detection.
*/

package enemy;

import gamelogic.GamePanel;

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

    protected Enemy(int x, int y, Dimension size) {
        this.ENEMY_SIZE = size;
        
        super(x, y, size.width, size.height);
    }

    public void draw(Graphics g) {
        g.setColor(Color.red);
        g.fillRect((GamePanel.GAME_WIDTH-width)/2, (GamePanel.GAME_HEIGHT-height)/2, width, height);
    }
}
