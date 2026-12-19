/*
Authors: Vishwa Theivendirarajah, Miron Attard
Date modified: 2026/12/18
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
    public static final double GRAVITY = 9.8; // Measured in pixels per tick squared
    public static final double AIR_DRAG = 0.98;
    public static final double LAND_DRAG = 0.8;

    // Game objects
    public Thread gameThread;
    public Image image;
    public Graphics graphics;
    public Player perry;


    public GamePanel(){
        perry = new Player(GAME_WIDTH/2, GAME_HEIGHT/2); // Create Perry, set start location to middle of screen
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

    //paint is a method in java.awt library that we are overriding. It is a special method - it is called automatically in the background in order to update what appears in the window. You NEVER call paint() yourself
    public void paint(Graphics g){
        //we are using "double buffering" here - if we draw images directly onto the screen, it takes time and the human eye can actually notice flashes of lag as each pixel on the screen is drawn one at a time. Instead, we are going to draw images OFF the screen, then simply move the image on screen as needed. 
        image = createImage(GAME_WIDTH, GAME_HEIGHT); //draw off screen
        graphics = image.getGraphics();
        draw(graphics);//update the positions of everything on the screen 
        g.drawImage(image, 0, 0, this); //move the image on the screen

    }

    //call the draw methods in each class to update positions as things move
    public void draw(Graphics g){
        perry.draw(g);
    }

    //call the move methods in other classes to update positions
    //this method is constantly called from run(). By doing this, movements appear fluid and natural. If we take this out the movements appear sluggish and laggy
    public void move(){
        perry.move();
    }

    //handles all collision detection and responds accordingly
    public void checkCollision(){
        
        //force player to remain on screen
        if(perry.y<= 0){
            perry.y = 0;
        }
        if(perry.y >= GAME_HEIGHT - Player.PLAYER_WIDTH){
            perry.y = GAME_HEIGHT-Player.PLAYER_WIDTH;
        }
        if(perry.x <= 0){
            perry.x = 0;
        }
        if(perry.x + Player.PLAYER_WIDTH >= GAME_WIDTH){
            perry.x = GAME_WIDTH-Player.PLAYER_WIDTH;
        }
    }

    //run() method is what makes the game continue running without end. It calls other methods to move objects,  check for collision, and update the screen
    public void run(){
        //the CPU runs our game code too quickly - we need to slow it down! The following lines of code "force" the computer to get stuck in a loop for short intervals between calling other methods to update the screen. 
        long lastTime = System.nanoTime();
        double amountOfTicks = 60;
        double ns = 1000000000/amountOfTicks;
        double delta = 0;
        long now;

        while(true){ //this is the infinite game loop
            now = System.nanoTime();
            delta = delta + (now-lastTime)/ns;
            lastTime = now;

            //only move objects around and update screen if enough time has passed
            if(delta >= 1){
                move();
                checkCollision();
                repaint();
                delta--;
            }
        }
    }

    //if a key is pressed, we'll send it over to the PlayerBall class for processing
    public void keyPressed(KeyEvent e){
        perry.keyPressed(e);
    }

    //if a key is released, we'll send it over to the PlayerBall class for processing
    public void keyReleased(KeyEvent e){
        perry.keyReleased(e);
    }

    //left empty because we don't need it; must be here because it is required to be overridded by the KeyListener interface
    public void keyTyped(KeyEvent e){

    }
}