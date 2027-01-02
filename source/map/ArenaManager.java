/*
Author: Miron Attard
Date modified: 2026/12/31
Description: ArenaManager class loads arena data from a JSON file, and handles starting, stopping, and storing arenas.
*/

package map;

import java.awt.*;
// File in/out code by GitHub Copilot
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
// End citation

// Gson is a library that provides framework for Java to read and write JSON files
// From https://repo1.maven.org/maven2/com/google/code/gson/gson/2.15.0/
import com.google.gson.Gson;

import entity.*;

import java.nio.charset.StandardCharsets;

public class ArenaManager {

    public Arena activeArena = null;
    // Hashmap maps each arena to its ID 
    private final HashMap<Integer, Arena> arenas = new HashMap<Integer, Arena>();
    // Store completed arena ID's to prevent replaying them
    // using a set to automatically prevent duplicates and allow for instant lookup
    private final HashSet<Integer> completedArenas = new HashSet<Integer>();
    private int enemiesLeft = 0;
    // Creates a list of spawned arena enemies to pass back to GamePanel
    private final ArrayList<Enemy> pendingArenaEnemies = new ArrayList<Enemy>();
    // The map, set, and list are final since the object itself isn't reassigned

    // Constructor loads arenas from JSON
    public ArenaManager() {
        loadArenas();
    }

    // Static class Arena defines one instance of an active arena
    public static class Arena {
        // Final arena properties aren't modified after creation
        private final int id;
        private final Point origin;
        private final Point[] walls;
        private final Rectangle pixelBounds;
        private final ArrayList<EnemySpawn> enemySpawns;

        // Creates an arena definition from its entrance wall, exit wall, and
        // the rectangular area between those walls.
        private Arena(int id, Point[] walls, Rectangle tileBounds, EnemySpawn[] enemySpawns) {
            this.id = id;
            this.origin = new Point(tileBounds.x, tileBounds.y);
            this.walls = walls;
            this.pixelBounds = new Rectangle(
                    tileBounds.x * GameMap.TILE_SIZE,
                    tileBounds.y * GameMap.TILE_SIZE,
                    tileBounds.width * GameMap.TILE_SIZE,
                    tileBounds.height * GameMap.TILE_SIZE);
            this.enemySpawns = new ArrayList<>(Arrays.asList(enemySpawns));
        }
    }

    // Loads the arena data from a JSON file, written by GitHub Copilot using prompt:
    // "Can you please make the arena JSON loader?
    // It should get the data for each arena from the JSON and store it in records"
    private void loadArenas() {
        // Create a GSON instance
        Gson gson = new Gson();

        // Define the path to the arena data JSON file
        String arenaFile = "/world-data/arenas.json";

        try (InputStream input = ArenaManager.class.getResourceAsStream(arenaFile)) {
            if (input == null) {
                throw new IllegalStateException("Could not find " + arenaFile);
            }

            // Creates an ArenaConfig record from the JSON file data
            ArenaConfig config = gson.fromJson(
                    new InputStreamReader(input, StandardCharsets.UTF_8),
                    ArenaConfig.class);

            if (config == null || config.arenas() == null) {
                // No need to process arenas if the file is empty or contains no arena data
                return;
            }

            // Create a new Arena object for each arena in the data
            for (ArenaData data : config.arenas()) {
                Arena arena = new Arena(
                        data.id(),
                        createPoints(data.walls(), new Point(data.bounds().x, data.bounds().y)),
                        data.bounds(),
                        data.enemySpawnsOrEmpty()
                    );

                if (arenas.put(data.id(), arena) != null) {
                    throw new IllegalStateException("Duplicate arena id: " + data.id());
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Could not load arena data: " + arenaFile, e);
        }
    }

    // Records for storing arena data, mirroring the structure of the JSON file
    private record ArenaConfig(ArenaData[] arenas) {}

    private record ArenaData(int id, Rectangle bounds, EnemySpawn[] enemySpawns, int[][] walls) {
        EnemySpawn[] enemySpawnsOrEmpty() {
            return enemySpawns == null ? new EnemySpawn[0] : enemySpawns;
        }
    }

    private record EnemySpawn(int x, int y, String type) {}
    // End citation from GitHub Copilot

    // Converts relative JSON coordinates into world tile coordinates.
    private Point[] createPoints(int[][] coordinates, Point origin) {
        if (coordinates == null) {
            return new Point[0];
        }
        
        Point[] points = new Point[coordinates.length];
        for (int i = 0; i < coordinates.length; i++) {
            int[] coordinate = coordinates[i];
            // Coordinate must be an x,y pair
            if (coordinate.length != 2) {
                throw new IllegalArgumentException("Each wall coordinate must contain x and y");
            }
            points[i] = new Point(
                    origin.x + coordinate[0],
                    origin.y + coordinate[1]);
        }
        return points;
    }

    // Creates an Enemy object based on an arena's EnemySpawn record 
    private Enemy createEnemy(EnemySpawn spawn, Point origin) {
        int pixelX = (spawn.x() + origin.x) * GameMap.TILE_SIZE;
        int pixelY = (spawn.y() + origin.y) * GameMap.TILE_SIZE;

        return switch (spawn.type().toUpperCase()) {
            case "SLIME" -> new Slime(pixelX, pixelY, true);
            case "BAT" -> new Bat(pixelX, pixelY, true);
            case "GOBLIN" -> new Goblin(pixelX, pixelY, true);
            case "GOLEM" -> new Golem(pixelX, pixelY - GameMap.TILE_SIZE, true);
            default -> throw new IllegalArgumentException("Unknown enemy type: " + spawn.type());
        };
    }

    // Starts an arena with the specified id
    public void startArena(int id, GameMap map) {
        // Sets the active arena
        Arena arena = arenas.get(id);
        activeArena = arena;

        enemiesLeft = 0;

        // Refreshes the pending enemy spawns and spawns them
        pendingArenaEnemies.clear();
        for (EnemySpawn spawn : arena.enemySpawns) {
            pendingArenaEnemies.add(createEnemy(spawn, arena.origin));
            enemiesLeft++;
            // Take into account the two rocks the Golem later spawns
            if (spawn.type.equals("GOLEM")) {
                enemiesLeft += 2;
            }
        }
        // Closes the arena's exits
        closeArenaExits(map);
    }

    // Checks whether the player is inside an arena's bounds, and starts the arena if it hasn't been completed yet
    public void startArenaIfPlayerEnters(Rectangle playerBounds, GameMap map) {
        if (activeArena != null) {
            return;
        }

        for (Arena arena : arenas.values()) {
            if (!completedArenas.contains(arena.id) && arena.pixelBounds.intersects(playerBounds)) {
                startArena(arena.id, map);
                return;
            }
        }
    }

    // Ends the current arena - happens when the player dies or the arena is completed
    public void endArena(GameMap map) {
        if (activeArena != null) {
            openArenaExits(map);
            activeArena = null;
            enemiesLeft = 0;
            pendingArenaEnemies.clear();
        }
    }

    // Opens all the exits of the arena
    private void openArenaExits(GameMap map) {
        for (Point tile : activeArena.walls) {
            map.changeTile(tile, Tile.AIR);
        }
    }

    // Closes all the exits of hte arena
    private void closeArenaExits(GameMap map) {
        for (Point tile : activeArena.walls) {
            map.changeTile(tile, Tile.TERRAIN);
        }
    }

    // Converts the stored enemy spawns to an array of Enemy objects
    public Enemy[] takePendingArenaEnemies() {
        if (pendingArenaEnemies.isEmpty()) {
            return new Enemy[0];
        }

        // From GitHub Copilot using prompt:
        // "How can I convert the enemySpawns record to an array of Enemy objects?"
        Enemy[] pendingEnemies = pendingArenaEnemies.toArray(Enemy[]::new);
        pendingArenaEnemies.clear();
        return pendingEnemies;
    }

    // Called when an arena enemy is defeated, and completes the arena if it's the last one
    public boolean enemyDefeated() {
        enemiesLeft = Math.max(0, enemiesLeft - 1);
        if (enemiesLeft == 0) { // If this is the last enemy, flag the arena as completed
            completedArenas.add(activeArena.id);
        }
        return enemiesLeft == 0;
    }
}
