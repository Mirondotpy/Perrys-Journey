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
    private int enemiesLeft = 0;

    // Constructor loads arenas from JSON
    public ArenaManager() {
        loadArenas();
    }

    public static class Arena {
        private final int id;
        private final Point[] walls;
        private final Rectangle tileBounds;
        private final ArrayList<Enemy> enemySpawns = new ArrayList<Enemy>();

        // Creates an arena definition from its entrance wall, exit wall, and
        // the rectangular area between those walls.
        private Arena(int id, Point[] walls, Rectangle tileBounds) {
            this.id = id;
            this.walls = walls;
            this.tileBounds = tileBounds;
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
                Arena arena = new Arena(data.id(), data.walls(), data.bounds());

                for (EnemySpawn spawn : data.enemySpawns()) {
                    arena.enemySpawns.add(createEnemy(spawn));
                }

                if (arenas.put(data.id(), arena) != null) {
                    throw new IllegalStateException("Duplicate arena id: " + data.id());
                }
                if (activeArena == null) {
                    activeArena = arena;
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
            Point[] walls) {}

    private record EnemySpawn(int x, int y, String type) {}
    // End citation from GitHub Copilot

    private Enemy createEnemy(EnemySpawn spawn) {
        return switch (spawn.type().toUpperCase()) {
            case "SLIME" -> new Slime(spawn.x(), spawn.y(), true);
            case "BAT" -> new Bat(spawn.x(), spawn.y(), true);
            case "GOBLIN" -> new Goblin(spawn.x(), spawn.y(), true);
            default -> throw new IllegalArgumentException("Unknown enemy type: " + spawn.type());
        };
    }

    public void startArena(int id, GameMap map) {
        Arena arena = arenas.get(id);
        if (arena == null) {
            throw new IllegalArgumentException("Unknown arena id: " + id);
        }
        activeArena = arena;
        closeArenaExits(map);
    }

    public void endArena(GameMap map) {
        openArenaExits(map);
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
        return new Enemy[0];
    }

    public boolean enemyDefeated() {
        enemiesLeft--;
        if (enemiesLeft == 0) {
            return true;
        }
        return false;
    }
}
