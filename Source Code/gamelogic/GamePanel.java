/*
Authors: Vishwa Theivendirarajah, Miron Attard
Date modified: 2026/12/28
Description: GamePanel class runs the main game loop.
    Child of JPanel because JPanel contains methods for drawing to the screen.
    Implements KeyListener interface to listen for keyboard input.
    Implements Runnable interface to use threading.
*/ 

package gamelogic;

import player.*;
import map.*;

import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;

import javax.swing.*;

import enemy.*;

public class GamePanel extends JPanel implements Runnable, KeyListener {

    // Dimensions of window
    public static final int GAME_WIDTH = 1080;
    public static final int GAME_HEIGHT = 720;

    // Physics constants
    public static final double GRAVITY = 0.5; // Measured in pixels per tick squared
    public static final double AIR_DRAG = 0.98; // Multiplier every tick in air
    public static final double LAND_DRAG = 0.8; // Multiplier every tick on land
    public static final double WATER_DRAG = 0.5; // Multiplier every tick in water

    // Game objects
    public Thread gameThread;
    public Image image;
    public Graphics graphics;
    public Player perry;
    public ArrayList<Enemy> enemies = new ArrayList<Enemy>();
    public GameMap map;

    public GamePanel() {
        map = new GameMap(); // Create the map before determining the player's spawn point

        // Initialise player
        perry = new Player(0,0);
        perry.setSpawnPoint(map.getStartPoint());
        perry.respawn();

        this.setFocusable(true); // Make everything in this class appear on the screen
        this.addKeyListener(this); // Start listening for keyboard input

        // I'm making the mouse listener here to avoid making many empty overridden methods
        addMouseListener(new MouseAdapter() {
            public void mousePressed(MouseEvent e) {
                perry.mousePressed(e);
            }
        });
        this.setPreferredSize(new Dimension(GAME_WIDTH, GAME_HEIGHT));

        // Use threading to make the game run more smoothly - this class runs independently of the others
        gameThread = new Thread(this);
        gameThread.start();
    }

    // From Miron's Pong game, written using GitHub Copilot
    // paintComponent is a built-in method and uses double buffering automatically
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        
        draw(g); // Draw all the objects on the screen after the screen is drawn

    }
    // End citation

    // Call the draw methods in each class to update positions as things move
    public void draw(Graphics g) {
        // Drawing the map returns newly-spawned enemies
        Enemy[] newEnemies = map.draw(g, perry);
        // Add new enemies to the list
        for (Enemy enemy : newEnemies) {
            enemies.add(enemy);
        }

        for (Enemy enemy : enemies) {
            enemy.draw(g, perry);
        }
        perry.draw(g);
    }

    // Called every frame from run, calls the move methods in the player and enemies
    public void moveEntities() {
        perry.move(map);

        // Remove all dead enemies from the list
        enemies.removeIf(enemy -> enemy.getHealth() <= 0);

        for (Enemy enemy : enemies) {
            enemy.move(map, perry);
        }
    }

    public static double getDistance(Rectangle r1, Rectangle r2) {
        // Horizontal separation
        double dx = Math.max(0, Math.max(r1.getMinX() - r2.getMaxX(), r2.getMinX() - r1.getMaxX()));
        
        // Vertical separation
        double dy = Math.max(0, Math.max(r1.getMinY() - r2.getMaxY(), r2.getMinY() - r1.getMaxY()));
        
        // Distance between the two closest points on the rectangles
        return Math.hypot(dx, dy);
    }

    // Runs the game, called automatically by implementing Runnable
    public void run() {
        // These make sure that the frame rate is clamped at 60 fps
        long lastTime = System.nanoTime();
        double ticksPerSecond = 60;
        double ns = 1000000000/ticksPerSecond;
        double delta = 0;
        long now;

        while(true) { // Game loop 
            now = System.nanoTime();
            delta = delta + (now-lastTime)/ns;
            lastTime = now;

            // Only move objects around and update screen if enough time has passed
            if(delta >= 1){
                moveEntities();
                perry.handlePlayerInput();
                repaint();
                delta--;
            }
        }
    }

    // Key pressed event - sent over to the player 
    public void keyPressed(KeyEvent e) {
        perry.keyPressed(e);
    }

    // Key released event - sent over to the player
    public void keyReleased(KeyEvent e) {
        perry.keyReleased(e);
    }

    // Key typed event is empty because it's required by KeyListener but unused
    public void keyTyped(KeyEvent e) {}
}