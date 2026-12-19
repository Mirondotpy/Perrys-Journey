/*
Authors: Vishwa Theivendirarajah, Miron Attard
Date modified: 2026/12/18
Description: Player class represents player-controlled Perry.
    Child of Rectangle to allow for easy drawing and collision detection.
*/

import java.awt.*;
import java.awt.event.*;

public class Player extends Rectangle {

    // Define player motion and size paramesters
    public static final int PLAYER_WIDTH = 20;
    public static final int PLAYER_HEIGHT = 60;
    public static final double X_ACCELERATION = 2;

    public double yVelocity;
    public double xVelocity;
    // Saves the fractional components of the paddle's position
    private double yRemainder = 0;
    private double xRemainder = 0;

    // Stores the status of the each key
    private boolean[] movementKeys = new boolean[256];

    //constructor creates ball at given location with given dimensions
    public Player(int x, int y){
        super(x, y, PLAYER_WIDTH, PLAYER_WIDTH);
    }

    // Called from GamePanel when any keyboard input is detected and saves it in the array
    public void keyPressed(KeyEvent e){
        if (e.getKeyCode() < movementKeys.length) {
            movementKeys[e.getKeyCode()] = true;
        }
    }

    // Called from GamePanel when any key is released and saves that key press in the array
    public void keyReleased(KeyEvent e){
        if (e.getKeyCode() < movementKeys.length) {
            movementKeys[e.getKeyCode()] = false;
        }
    }

    //called from GamePanel whenever a mouse click is detected
    //changes the current location of the ball to be wherever the mouse is located on the screen
    public void mousePressed(MouseEvent e){
        x = e.getX();
        y = e.getY();
    }

    //called whenever the movement of the ball changes in the y-direction (up/down)
    public void setYDirection(int yDirection){
        yVelocity = yDirection;
    }

    //called whenever the movement of the ball changes in the x-direction (left/right)
    public void setXDirection(int xDirection){
        xVelocity = xDirection;
    }

    //called frequently from both PlayerBall class and GamePanel class
    //updates the current location of the ball
    public void move(){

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
    }

    //called frequently from the GamePanel class
    //draws the current location of the ball to the screen
    public void draw(Graphics g){
        g.setColor(Color.black);
        g.fillOval(x, y, PLAYER_WIDTH, PLAYER_WIDTH);
    }
    
}