/*
Authors: Miron Attard
Date modified: 2026/12/30
Description: Projectile abstract class contains shared code for all projectiles.
    Child of Rectangle to allow for easy drawing and collision detection.
*/

package projectile;

import gamelogic.GamePanel;

import java.awt.*;

import entity.Player;

public abstract class Projectile extends Rectangle {
    protected double speed;
    protected double direction;
    
    private double xRemainder = 0;
    private double yRemainder = 0;

    protected Projectile(int x, int y, Dimension size, double dir) {
        super(x, y, size.width, size.height);

        this.direction = dir;
    }

    public void draw(Graphics g, Point topLeft) {
        // Calculate the projectile's location on the screen
        int screenX = this.x - topLeft.x;
        int screenY = this.y - topLeft.y;

        if (screenX < - this.width || screenX > GamePanel.GAME_WIDTH || screenY < - this.height || screenY > GamePanel.GAME_HEIGHT) {
            return; // Don't draw the projectile if it's off-screen
        }

        g.setColor(Color.lightGray);
        g.fillRect(screenX, screenY, width, height);
    }

    public void move(Player perry) {
        // Convert movement to int
        xRemainder += speed * Math.cos(direction);
        yRemainder += speed * Math.sin(direction);
        int xMovement = (int) xRemainder;
        int yMovement = (int) yRemainder;

        // Move that many pixels, and subtract off from remainder (leaving an amount from -1 to 1)
        x += xMovement;
        y += yMovement;
        xRemainder -= xMovement;
        yRemainder -= yMovement;

        // Move according to speed and direction
        x += xMovement;
        y += yMovement;
    }
}
