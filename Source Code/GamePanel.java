/*
Authors: Vishwa Theivendirarajah, Miron Attard
Date modified: 2026/12/23
Description: GamePanel class runs the main game loop.
    Child of JPanel because JPanel contains methods for drawing to the screen.
    Implements KeyListener interface to listen for keyboard input.
    Implements Runnable interface to use threading.
*/ 

import java.awt.*;
import java.awt.event.*;

import javax.swing.*;

public class GamePanel extends JPanel implements Runnable, KeyListener {

    // Dimensions of window
    public static final int GAME_WIDTH = 1080;
    public static final int GAME_HEIGHT = 720;

    // Physics constants
    public static final double GRAVITY = 0.5; // Measured in pixels per tick squared
    public static final double AIR_DRAG = 0.98; // Multiplier every tick in air
    public static final double LAND_DRAG = 0.8; // Multiplier every tick on land

    // Game objects
    public Thread gameThread;
    public Image image;
    public Graphics graphics;
    public Player perry;
    public Map map;
    // Measured in tiles, the player will spawn on top of this tile
    public static final int PLAYER_SPAWN_X = 10;
    public static final int PLAYER_SPAWN_Y = 10;

    public GamePanel(){
        int spawnXPixels = PLAYER_SPAWN_X * Map.TILE_SIZE + (Map.TILE_SIZE - Player.PLAYER_WIDTH)/2;
        int spawnYPixels = PLAYER_SPAWN_Y * Map.TILE_SIZE - Player.PLAYER_HEIGHT;

        perry = new Player(spawnXPixels, spawnYPixels);
        map = new Map(); // Create the map

        this.setFocusable(true); // Make everything in this class appear on the screen
        this.addKeyListener(this); // Start listening for keyboard input

        //add the MousePressed method from the MouseAdapter - by doing this we can listen for mouse input. We do this differently from the KeyListener because MouseAdapter has SEVEN mandatory methods - we only need one of them, and we don't want to make 6 empty methods
        addMouseListener(new MouseAdapter() {
            public void mousePressed(MouseEvent e) {
                perry.mousePressed(e);
            }
        });
        this.setPreferredSize(new Dimension(GAME_WIDTH, GAME_HEIGHT));

        //make this class run at the same time as other classes (without this each class would "pause" while another class runs). By using threading we can remove lag, and also allows us to do features like display timers in real time!
        gameThread = new Thread(this);
        gameThread.start();
    }

    // From Miron's Pong game, written using GitHub Copilot
    // paintComponent is a built-in method and uses double buffering automatically
    @Override
    protected void paintComponent(Graphics g){
        super.paintComponent(g);
        
        draw(g); // Draw all the objects on the screen after the screen is drawn

    }
    // End citation

    //call the draw methods in each class to update positions as things move
    public void draw(Graphics g){
        perry.draw(g);
        map.draw(g, perry);
    }

    // Called every frame from run, calls the move methods in the player and enemies
    public void move(){
        perry.move();
    }

    // Called every frame from run, calls the checkColliion methods in the player and enemies
    public void checkCollision(){
        perry.checkCollision(map);
    }

    // Runs the game, called automatically by implementing Runnable
    public void run(){
        // These make sure that the frame rate is clamped at 60 fps
        long lastTime = System.nanoTime();
        double amountOfTicks = 60;
        double ns = 1000000000/amountOfTicks;
        double delta = 0;
        long now;

        while(true) { // Game loop 
            now = System.nanoTime();
            delta = delta + (now-lastTime)/ns;
            lastTime = now;

            // Only move objects around and update screen if enough time has passed
            if(delta >= 1){
                move();
                checkCollision();
                perry.handlePlayerInput();
                repaint();
                delta--;
            }
        }
    }

    // Key pressed event - sent over to the player 
    public void keyPressed(KeyEvent e){
        perry.keyPressed(e);
    }

    // Key released event - sent over to the player
    public void keyReleased(KeyEvent e){
        perry.keyReleased(e);
    }

    // Key typed event is empty because it's required by KeyListener but unused
    public void keyTyped(KeyEvent e){}
}