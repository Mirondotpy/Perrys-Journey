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
    public static final int PLAYER_WIDTH = 30;
    public static final int PLAYER_HEIGHT = 60;
    public static final double X_ACCELERATION_LAND = 1;
    public static final double X_ACCELERATION_AIR = X_ACCELERATION_LAND * (1 - GamePanel.AIR_DRAG)/(1 - GamePanel.LAND_DRAG); // This formula makes the acceleration in land and air the same
    public static final double JUMP_STRENGTH = 12;

    public double yVelocity;
    public double xVelocity;
    // Saves the fractional components of the paddle's position
    private double yRemainder = 0;
    private double xRemainder = 0;
    // Saves the previous position of the player for use in collision detection
    private int previousX = 0;
    private int previousY = 0;

    // Stores the status of the each key
    private boolean[] movementKeys = new boolean[256];
    private boolean inAir = true;

    //constructor creates ball at given location with given dimensions
    public Player(int x, int y){
        super(x, y, PLAYER_WIDTH, PLAYER_HEIGHT);
    }

    // Map collision and GamePanel collision response use these small setters
    // so terrain logic stays in Map rather than exposing Player's private state.
    public void setYVelocity(double yVelocity) {
        this.yVelocity = yVelocity;
    }

    public void setInAir(boolean inAir) {
        this.inAir = inAir;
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
    public void mousePressed(MouseEvent e){

    }

    //called frequently from both PlayerBall class and GamePanel class
    //updates the current location of the ball
    public void move(){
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

        if (inAir) {
            yVelocity += GamePanel.GRAVITY; // Apply gravity in air

            yVelocity *= GamePanel.AIR_DRAG; // Apply drag on both axes
            xVelocity *= GamePanel.AIR_DRAG;

            xVelocity += (X_ACCELERATION_AIR * ((movementKeys[KeyEvent.VK_D] ? 1 : 0) - (movementKeys[KeyEvent.VK_A] ? 1 : 0))); // Accelerate in the x direction based on key input
        }
        else {
            xVelocity *= GamePanel.LAND_DRAG; // We don't need to apply vertical drag on land

            xVelocity += (X_ACCELERATION_LAND * ((movementKeys[KeyEvent.VK_D] ? 1 : 0) - (movementKeys[KeyEvent.VK_A] ? 1 : 0))); // Accelerate in the x direction based on key input

            if (movementKeys[KeyEvent.VK_W]) {
                yVelocity = -JUMP_STRENGTH;
                inAir = true;
            }
        }
    }

    public int getPreviousX() {
        return previousX;
    }

    public int getPreviousY() {
        return previousY;
    }

    //called frequently from the GamePanel class
    //draws the current location of the ball to the screen
    public void draw(Graphics g) {
        g.setColor(Color.blue);
        g.fillRect((GamePanel.GAME_WIDTH-PLAYER_WIDTH)/2, (GamePanel.GAME_HEIGHT-PLAYER_HEIGHT)/2, PLAYER_WIDTH, PLAYER_HEIGHT);
    }
    
}