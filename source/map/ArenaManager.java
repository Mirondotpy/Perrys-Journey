package map;

import java.awt.*;
// File in/out code by GitHub Copilot
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
// End citation

import enemy.*;

// Gson is a library that provides framework for Java to read and write JSON files
// From https://repo1.maven.org/maven2/com/google/code/gson/gson/2.15.0/
import com.google.gson.Gson;

import java.nio.charset.StandardCharsets;

public class ArenaManager {

    public Arena activeArena = null;
    private final HashMap<Integer, Arena> arenas = new HashMap<Integer, Arena>();
    // Store completed arena ID's to prevent replaying them
    private final ArrayList<Integer> completedArenas = new ArrayList<Integer>();
    private int enemiesLeft = 0;
    private final ArrayList<Enemy> pendingArenaEnemies = new ArrayList<Enemy>();

    // Constructor loads arenas from JSON
    public ArenaManager() {
        loadArenas();
    }

    public static class Arena {
        private final int id;
        private final Point[] walls;
        private final Rectangle pixelBounds;
        private final ArrayList<Enemy> enemySpawns = new ArrayList<Enemy>();

        // Creates an arena definition from its entrance wall, exit wall, and
        // the rectangular area between those walls.
        private Arena(int id, Point[] walls, Rectangle tileBounds) {
            this.id = id;
            this.walls = walls;
            this.pixelBounds = new Rectangle(
                    tileBounds.x * GameMap.TILE_SIZE,
                    tileBounds.y * GameMap.TILE_SIZE,
                    tileBounds.width * GameMap.TILE_SIZE,
                    tileBounds.height * GameMap.TILE_SIZE);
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

            for (ArenaData data : config.arenas()) {
                Arena arena = new Arena(data.id(), createPoints(data.walls()), data.bounds());

                for (EnemySpawn spawn : data.enemySpawns()) {
                    arena.enemySpawns.add(createEnemy(spawn));
                }

                if (arenas.put(data.id(), arena) != null) {
                    throw new IllegalStateException("Duplicate arena id: " + data.id());
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Could not load arena data: " + arenaFile, e);
        }
    }

    // Records for storing arena data, modeling the structure of the JSON file
    private record ArenaConfig(ArenaData[] arenas) {}

    private record ArenaData(
            int id,
            Rectangle bounds,
            EnemySpawn[] enemySpawns,
            int[][] walls) {}

    private record EnemySpawn(int x, int y, String type) {}
    // End citation from GitHub Copilot

    private Point[] createPoints(int[][] coordinates) {
        if (coordinates == null) {
            return new Point[0];
        }

        Point[] points = new Point[coordinates.length];
        for (int i = 0; i < coordinates.length; i++) {
            int[] coordinate = coordinates[i];
            if (coordinate.length != 2) {
                throw new IllegalArgumentException("Each wall coordinate must contain x and y");
            }
            points[i] = new Point(coordinate[0], coordinate[1]);
        }
        return points;
    }

    private Enemy createEnemy(EnemySpawn spawn) {
        int pixelX = spawn.x() * GameMap.TILE_SIZE;
        int pixelY = spawn.y() * GameMap.TILE_SIZE;

        return switch (spawn.type().toUpperCase()) {
            case "SLIME" -> new Slime(pixelX, pixelY, true);
            case "BAT" -> new Bat(pixelX, pixelY, true);
            case "GOBLIN" -> new Goblin(pixelX, pixelY, true);
            default -> throw new IllegalArgumentException("Unknown enemy type: " + spawn.type());
        };
    }

    // Starts an arena with the specified id
    public void startArena(int id, GameMap map) {
        Arena arena = arenas.get(id);
        activeArena = arena;
        // Sets the enemies left to the number of arena enemies
        enemiesLeft = arena.enemySpawns.size();
        pendingArenaEnemies.clear();
        pendingArenaEnemies.addAll(arena.enemySpawns);
        closeArenaExits(map);
    }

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

    public void endArena(GameMap map) {
        if (activeArena != null) {
            completedArenas.add(activeArena.id);
            openArenaExits(map);
            activeArena = null;
            enemiesLeft = 0;
            pendingArenaEnemies.clear();
        }
    }

    private void openArenaExits(GameMap map) {
        for (Point tile : activeArena.walls) {
            map.changeTile(tile, Tile.AIR);
        }
    }

    private void closeArenaExits(GameMap map) {
        for (Point tile : activeArena.walls) {
            map.changeTile(tile, Tile.TERRAIN);
        }
    }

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

    public boolean enemyDefeated() {
        enemiesLeft = Math.max(0, enemiesLeft - 1);
        return enemiesLeft == 0;
    }
}
