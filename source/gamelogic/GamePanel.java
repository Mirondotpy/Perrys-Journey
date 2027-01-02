/*
Authors: Vishwa Theivendirarajah, Miron Attard
Date modified: 2027/1/1
Description: GamePanel class runs the main game loop.
    Child of JPanel because JPanel contains methods for drawing to the screen.
    Implements KeyListener interface to listen for keyboard input.
    Implements Runnable interface to use threading.
*/ 

package gamelogic;

import map.*;
import projectile.*;

import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;

import javax.swing.*;

import entity.*;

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
    public ArrayList<Projectile> projectiles = new ArrayList<Projectile>();
    public ArenaManager arenaManager;
    public GameMap map;
    
    // Boss health-bar dimensions and the Golem's 20-point maximum health.
    private static final int BOSS_BAR_WIDTH = 560;
    private static final int BOSS_BAR_HEIGHT = 28;
    private static final int BOSS_BAR_TOP = 18;
    private static final double GOLEM_MAX_HEALTH = 20;

    public GamePanel() {
        map = new GameMap(); // Create the map before determining the player's spawn point
        arenaManager = new ArenaManager(); // Initialise the arena manager

        // Initialise player
        perry = new Player(0,0);
        perry.setMajorSpawnPoint(map.getStartPoint());
        perry.respawnAtMinor();

        this.setFocusable(true); // Make everything in this class appear on the screen
        this.addKeyListener(this); // Start listening for keyboard input
        this.setPreferredSize(new Dimension(GAME_WIDTH, GAME_HEIGHT));

        // I'm making the mouse listener here to avoid making many empty overridden methods
        addMouseListener(new MouseAdapter() {
            public void mousePressed(MouseEvent e) {
                perry.mousePressed(e);
            }
        });
        addMouseListener(new MouseAdapter() {
            public void mouseReleased(MouseEvent e) {
                perry.mouseReleased(e);
            }
        });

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
    private void draw(Graphics g) {
        // Define the top left corner of the screen in relation to the world origin
        Point topLeft = new Point(
            (int)perry.getCenterX() - GamePanel.GAME_WIDTH / 2,
            (int)perry.getCenterY() - GamePanel.GAME_HEIGHT / 2
        );

        // Drawing the map returns newly-spawned enemies
        Enemy[] newEnemies = map.draw(g, topLeft);
        // Add new enemies to the list
        for (Enemy enemy : newEnemies) {
            enemies.add(enemy);
        }

        for (Enemy enemy : enemies) {
            enemy.draw(g, topLeft);
        }
        for (Projectile projectile : projectiles) {
            projectile.draw(g, topLeft);
        }
        perry.draw(g, topLeft);
        drawGolemHealthBar(g);
    }

    // Draw the Golem's shared health bar across both phases.
    private void drawGolemHealthBar(Graphics g) {
        Golem golem = null;
        for (Enemy enemy : enemies) {
            if (enemy instanceof Golem currentGolem) {
                golem = currentGolem;
                break;
            }
        }

        if (golem == null) {
            return;
        }

        int barX = (GAME_WIDTH - BOSS_BAR_WIDTH) / 2;
        int barY = BOSS_BAR_TOP;
        double healthRatio = Math.max(0, golem.getHealth()) / GOLEM_MAX_HEALTH;
        int fillWidth = (int) (BOSS_BAR_WIDTH * healthRatio);

        g.setColor(Color.darkGray);
        g.fillRect(barX, barY, BOSS_BAR_WIDTH, BOSS_BAR_HEIGHT);
        g.setColor(Color.red);
        g.fillRect(barX, barY, fillWidth, BOSS_BAR_HEIGHT);
        g.setColor(Color.black);
        g.drawRect(barX, barY, BOSS_BAR_WIDTH, BOSS_BAR_HEIGHT);

        g.setFont(g.getFont().deriveFont(Font.BOLD, 18f));
        FontMetrics metrics = g.getFontMetrics();
        String title = "Golem";
        int titleX = barX + (BOSS_BAR_WIDTH - metrics.stringWidth(title)) / 2;
        int titleY = barY + (BOSS_BAR_HEIGHT + metrics.getAscent() - metrics.getDescent()) / 2;
        g.drawString(title, titleX, titleY);
    }

    // Called every frame from run, calls the move methods in the player and enemies
    private void moveEntities() {
        perry.move(map);
        arenaManager.startArenaIfPlayerEnters(perry, map);

        for (Enemy enemy : arenaManager.takePendingArenaEnemies()) {
            enemies.add(enemy);
        }

        for (Enemy enemy : enemies) {
            enemy.move(map, perry);
        }

        ArrayList<GolemRock> activeRocks = new ArrayList<>();
        for (Enemy enemy : enemies) {
            if (enemy instanceof GolemRock rock) {
                activeRocks.add(rock);
            }
        }
        for (GolemRock rock : activeRocks) {
            rock.setNearbyRocks(activeRocks);
        }

        // Collect spawned phase-two enemies before modifying enemies.
        ArrayList<Enemy> phaseTwoEnemies = new ArrayList<>();
        // Golem phase two queues rocks during move; add them once all moves finish.
        for (Enemy enemy : enemies) {
            if (enemy instanceof Golem golem) {
                for (Enemy rock : golem.takePendingRocks()) {
                    phaseTwoEnemies.add(rock);
                }
            }
        }
        enemies.addAll(phaseTwoEnemies);

        for (Projectile projectile : projectiles) {
            projectile.move(perry);
        }
    }

    // Removes dead enemies and collided projectiles from their respective lists
    private void removeDeadEntities() {
        // If Perry just died, end the current arena and delete all projectiles
        if (perry.consumeRespawnedFromDeath()) {
            projectiles.clear();    
            arenaManager.endArena(map);
            enemies.removeIf(enemy -> enemy.isFromArena());
        }

        // Register dead arena enemies 
        for (Enemy enemy : enemies) {
            if (enemy.getHealth() <= 0 && enemy.isFromArena()) {
                boolean arenaIsOver = arenaManager.enemyDefeated();
                // If that was the last enemy, end the arena
                if (arenaIsOver) {
                    arenaManager.endArena(map);
                }
                // Give Perry the double jump ability when the Golem is defeated
                if (enemy instanceof Golem) {
                    perry.setSword(Sword.GOLEM_SWORD);
                    perry.activateDoubleJump();
                }
            }
        }
        
        // Remove all dead enemies from the list
        enemies.removeIf(enemy -> enemy.getHealth() <= 0);

        projectiles.removeIf(projectile -> {
            for (Rectangle tile : map.nearbyTileBoxes(projectile, Tile.Type.SOLID)) {
                if (projectile.intersects(tile)) {
                    return true;
                }
            }
            return false;
        });
    }

    // Shoots enemy projectiles and activates special abilities
    private void updateEnemyAbilities() {
        for (Enemy enemy : enemies) {
            enemy.specialAbility();
            Projectile[] newProjectiles = enemy.shootProjectiles(perry);

            for (Projectile projectile: newProjectiles) {
                projectiles.add(projectile);
            }
        }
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
                removeDeadEntities();
                updateEnemyAbilities();
                perry.handlePlayerInput();
                perry.tryToAttack(enemies);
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