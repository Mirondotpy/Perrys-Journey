/*
Author: Miron Attard
Date modified: 2026/12/28
Description: Map class loads the world from a text tilemap, and handles collision code and map drawing.
*/

package map;

import java.awt.*;
import java.nio.file.*; // nio is a file reading package, implementation from GitHub Copilot
import java.util.List;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import enemy.*;
import gamelogic.GamePanel;

public class GameMap {
    public static final int TILE_SIZE = 32; // Tile size in pixels

    private Tile[][] tilemap;
    private int columns;
    private int rows;
    private Point startPoint;

    // Arena data is discovered from the tilemap when GameMap is constructed.
    // Only one arena can be active at a time.
    private final ArrayList<Arena> arenas = new ArrayList<Arena>();
    private Arena activeArena;
    private final ArrayList<Enemy> pendingArenaEnemies = new ArrayList<Enemy>();
    private int activeArenaEnemyCount;
    // Identity set is used because Enemy inherits from Rectangle, whose equality
    // is based on mutable position data rather than a stable enemy identity.
    private final Set<Enemy> defeatedArenaEnemies = Collections.newSetFromMap(new IdentityHashMap<Enemy, Boolean>());

    // Stores the two wall groups and the enemy markers associated with one arena.
    private static class Arena {
        private final Point[] entranceWall;
        private final Point[] exitWall;
        private final Rectangle tileBounds;
        private final ArrayList<EnemySpawn> enemySpawns = new ArrayList<EnemySpawn>();

        // Creates an arena definition from its entrance wall, exit wall, and
        // the rectangular area between those walls.
        private Arena(Point[] entranceWall, Point[] exitWall, Rectangle tileBounds) {
            this.entranceWall = entranceWall;
            this.exitWall = exitWall;
            this.tileBounds = tileBounds;
        }
    }

    private static class EnemySpawn {
        private final Tile enemyType;
        private final Point tilePosition;

        // Stores a deferred enemy type and its tilemap position until activation.
        private EnemySpawn(Tile enemyType, Point tilePosition) {
            this.enemyType = enemyType;
            this.tilePosition = tilePosition;
        }
    }

    // Constructs the map, loads every tile from tilemap.txt, and discovers arena
    // wall and enemy-marker definitions before the game loop starts.
    public GameMap() {
        loadTilemap(); // Populate the tilemap with the data in the file
        // Build arena definitions after the map is loaded so walls and enemy
        // markers can be discovered directly from tilemap.txt.
        configureArenas();
    }

    // Checks the tile coordinates covered by an entity's bounds and returns
    // the first ARENASTART tile found, or null if the entity is not touching one.
    public Point getArenaTriggerTouching(Rectangle bounds) {
        int startColumn = Math.max(0, bounds.x / TILE_SIZE);
        int endColumn = Math.min(columns - 1, (bounds.x + bounds.width - 1) / TILE_SIZE);
        int startRow = Math.max(0, bounds.y / TILE_SIZE);
        int endRow = Math.min(rows - 1, (bounds.y + bounds.height - 1) / TILE_SIZE);

        for (int row = startRow; row <= endRow; row++) {
            for (int column = startColumn; column <= endColumn; column++) {
                if (tilemap[row][column] == Tile.ARENASTART) {
                    return new Point(column, row);
                }
            }
        }
        return null;
    }

    // Activates the arena containing triggerTile. It ignores the trigger if
    // another arena is already active or if the arena has no configured enemies.
    public void activateArena(Point triggerTile) {
        if (activeArena != null) {
            return;
        }

        for (Arena arena : arenas) {
            if (!containsPoint(arena.entranceWall, triggerTile)) {
                continue;
            }

            if (arena.enemySpawns.isEmpty()) {
                System.out.println("Arena ignored because it has no enemy spawn tiles.");
                return;
            }

            // Closing both walls prevents Perry and enemies from leaving the arena.
            closeArenaWalls(arena);
            activeArena = arena;
            pendingArenaEnemies.clear();
            activeArenaEnemyCount = 0;
            defeatedArenaEnemies.clear();
            // Convert deferred enemy markers into live enemies.
            for (EnemySpawn spawn : arena.enemySpawns) {
                pendingArenaEnemies.add(createArenaEnemy(spawn));
                activeArenaEnemyCount++;
            }
            System.out.println("Arena enemies spawned: " + activeArenaEnemyCount);
            return;
        }
    }

    // Reports whether an arena is currently in progress.
    public boolean isArenaActive() {
        return activeArena != null;
    }

    // Returns enemies waiting to be instantiated in GamePanel and clears the
    // pending queue so the same enemies are not added more than once.
    public Enemy[] takePendingArenaEnemies() {
        Enemy[] enemies = pendingArenaEnemies.toArray(new Enemy[pendingArenaEnemies.size()]);
        pendingArenaEnemies.clear();
        return enemies;
    }

    // Records a defeated arena enemy by exact object identity. This prevents
    // ordinary map enemies and reused/equal Rectangle values from counting.
    public void registerDefeatedArenaEnemy(Enemy enemy) {
        defeatedArenaEnemies.add(enemy);
        System.out.println("Arena enemy defeated: " + defeatedArenaEnemies.size()
            + "/" + activeArenaEnemyCount);
    }

    // An arena is complete when it has enemies and every configured enemy
    // instance has been registered as defeated.
    public boolean isActiveArenaComplete() {
        return activeArena != null
            && activeArenaEnemyCount > 0
            && defeatedArenaEnemies.size() >= activeArenaEnemyCount;
    }

    // Opens both walls and resets all state belonging to the active arena.
    public void completeArena() {
        if (activeArena == null) {
            return;
        }

        // Restore both wall groups to passable tiles.
        openArenaExits(activeArena);
        activeArena = null;
        activeArenaEnemyCount = 0;
        defeatedArenaEnemies.clear();
    }

    // Converts every coordinate in both arena wall groups to solid terrain.
    // This closes the only route through the arena while combat is active.
    private void closeArenaWalls(Arena arena) {
        for (Point tile : arena.entranceWall) {
            tilemap[tile.y][tile.x] = Tile.TERRAIN;
        }
        for (Point tile : arena.exitWall) {
            tilemap[tile.y][tile.x] = Tile.TERRAIN;
        }
        System.out.println("Arena activated; closed " + arena.entranceWall.length
            + " entrance and " + arena.exitWall.length + " exit tiles.");
    }

    // Converts every coordinate in both arena wall groups back to passable air.
    // Called after all configured arena enemies have been defeated.
    private void openArenaExits(Arena arena) {
        for (Point tile : arena.entranceWall) {
            tilemap[tile.y][tile.x] = Tile.AIR;
        }
        for (Point tile : arena.exitWall) {
            tilemap[tile.y][tile.x] = Tile.AIR;
        }
        System.out.println("Arena complete; opened " + arena.entranceWall.length
            + " entrance and " + arena.exitWall.length + " exit tiles.");
    }

    // Checks whether a tile coordinate belongs to a wall group.
    private boolean containsPoint(Point[] points, Point point) {
        for (Point candidate : points) {
            if (candidate.equals(point)) {
                return true;
            }
        }
        return false;
    }

    // Creates the concrete enemy instance represented by a deferred arena marker.
    // Converts an enemy marker into the concrete Slime, Bat, or Goblin object
    // that will be spawned when the arena activates.
    private Enemy createArenaEnemy(EnemySpawn spawn) {
        int x = spawn.tilePosition.x * TILE_SIZE;
        int y = spawn.tilePosition.y * TILE_SIZE;
        switch (spawn.enemyType) {
            case SLIME -> {
                return new Slime(x, y);
            }
            case BAT -> {
                return new Bat(x, y);
            }
            case GOBLIN -> {
                return new Goblin(x, y);
            }
            default -> throw new IllegalArgumentException("Unsupported arena enemy type: " + spawn.enemyType);
        }
    }

    // Discovers every entrance/exit wall pair in the loaded tilemap and creates
    // Arena objects containing their wall coordinates and deferred enemies.
    private void configureArenas() {
        // Find connected groups of $ and % tiles. Orthogonally adjacent tiles
        // belonging to the same symbol form one wall.
        ArrayList<ArrayList<Point>> entranceComponents = findWallComponents(Tile.ARENASTART);
        ArrayList<ArrayList<Point>> exitComponents = findWallComponents(Tile.ARENAEXIT);

        // Pair each entrance wall with the nearest exit wall.
        while (!entranceComponents.isEmpty() && !exitComponents.isEmpty()) {
            ArrayList<Point> entrance = entranceComponents.remove(0);
            int closestExitIndex = findClosestWallIndex(entrance, exitComponents);
            ArrayList<Point> exit = exitComponents.remove(closestExitIndex);
            Arena arena = new Arena(
                entrance.toArray(new Point[entrance.size()]),
                exit.toArray(new Point[exit.size()]),
                findArenaBounds(entrance, exit)
            );
            findEnemySpawns(arena);
            arenas.add(arena);
        }
    }

    // Finds connected wall components using a flood fill.
    // Adjacent matching tiles belong to the same wall, and diagonals do not.
    // Performs a flood fill to collect all orthogonally connected tiles of a
    // requested wall type. Each returned list represents one complete wall.
    private ArrayList<ArrayList<Point>> findWallComponents(Tile wallType) {
        boolean[][] visited = new boolean[rows][columns];
        ArrayList<ArrayList<Point>> components = new ArrayList<ArrayList<Point>>();

        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                if (tilemap[row][column] != wallType || visited[row][column]) {
                    continue;
                }

                ArrayList<Point> component = new ArrayList<Point>();
                ArrayList<Point> pending = new ArrayList<Point>();
                pending.add(new Point(column, row));
                visited[row][column] = true;

                while (!pending.isEmpty()) {
                    Point tile = pending.remove(pending.size() - 1);
                    component.add(tile);

                    // Flood-fill orthogonally adjacent matching tiles.
                    int[][] directions = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
                    for (int[] direction : directions) {
                        int nextColumn = tile.x + direction[0];
                        int nextRow = tile.y + direction[1];
                        if (nextColumn >= 0 && nextColumn < columns && nextRow >= 0 && nextRow < rows
                                && !visited[nextRow][nextColumn]
                                && tilemap[nextRow][nextColumn] == wallType) {
                            visited[nextRow][nextColumn] = true;
                            pending.add(new Point(nextColumn, nextRow));
                        }
                    }
                }
                components.add(component);
            }
        }
        return components;
    }

    // Finds the exit-wall component whose center is closest to an entrance wall.
    private int findClosestWallIndex(ArrayList<Point> entrance, ArrayList<ArrayList<Point>> exitComponents) {
        Point entranceCenter = findCenter(entrance);
        int closestIndex = 0;
        double closestDistance = Double.MAX_VALUE;

        for (int index = 0; index < exitComponents.size(); index++) {
            Point exitCenter = findCenter(exitComponents.get(index));
            double distance = entranceCenter.distanceSq(exitCenter);
            if (distance < closestDistance) {
                closestDistance = distance;
                closestIndex = index;
            }
        }
        return closestIndex;
    }

    // Returns the average tile coordinate of a wall component.
    // Computes the average coordinate of a wall component. The result is used
    // only for nearest-wall pairing, not for spawning or collision.
    private Point findCenter(ArrayList<Point> points) {
        long totalX = 0;
        long totalY = 0;
        for (Point point : points) {
            totalX += point.x;
            totalY += point.y;
        }
        return new Point((int)(totalX / points.size()), (int)(totalY / points.size()));
    }

    // Calculates the smallest tile rectangle containing both wall components.
    // Finds the minimum and maximum coordinates covered by both walls, then
    // converts them to an inclusive tile rectangle that represents the arena.
    private Rectangle findArenaBounds(ArrayList<Point> entrance, ArrayList<Point> exit) {
        int left = columns;
        int top = rows;
        int right = 0;
        int bottom = 0;

        for (Point point : entrance) {
            left = Math.min(left, point.x);
            top = Math.min(top, point.y);
            right = Math.max(right, point.x);
            bottom = Math.max(bottom, point.y);
        }
        for (Point point : exit) {
            left = Math.min(left, point.x);
            top = Math.min(top, point.y);
            right = Math.max(right, point.x);
            bottom = Math.max(bottom, point.y);
        }
        return new Rectangle(left, top, right - left + 1, bottom - top + 1);
    }

    // Finds deferred enemy markers associated with an arena and removes them
    // from the normal tilemap spawn pass.
    private void findEnemySpawns(Arena arena) {
        int left = arena.tileBounds.x;
        int top = arena.tileBounds.y;
        int right = left + arena.tileBounds.width - 1;
        int bottom = top + arena.tileBounds.height - 1;

        // Wall orientation determines whether the search is expanded vertically
        // or horizontally; this allows markers near the wall to be included.
        boolean verticalWalls = arena.entranceWall.length > 1
            && arena.entranceWall[0].x == arena.entranceWall[1].x;
        // Expand the search slightly for wall orientations where enemy markers
        // may be adjacent to the vertical/horizontal wall bounds.
        if (verticalWalls) {
            top = Math.max(0, top - 5);
            bottom = Math.min(rows - 1, bottom + 5);
        } else {
            left = Math.max(0, left - 5);
            right = Math.min(columns - 1, right + 5);
        }

        for (int row = top; row <= bottom; row++) {
            for (int column = left; column <= right; column++) {
                Tile tile = tilemap[row][column];
                if (tile == Tile.SLIME || tile == Tile.BAT || tile == Tile.GOBLIN) {
                    // Store the marker as a deferred enemy and replace it with
                    // air so it cannot spawn normally before arena activation.
                    arena.enemySpawns.add(new EnemySpawn(tile, new Point(column, row)));
                    tilemap[row][column] = Tile.AIR;
                }
            }
        }
    }

    // Loads the world from World Data/tilemap.txt and converts each character
    // to a Tile enum value. It also records the required start tile and validates
    // that exactly one start point exists.
    private void loadTilemap() {
        // From GitHub Copilot
        String tilemapFile = "tilemap.txt";
        Path mapPath = Paths.get("World Data", tilemapFile);

        // Catch invalid path if the file is moved or renamed
        if (mapPath == null) {
            throw new IllegalStateException("Could not find " + tilemapFile);
        }
        // End citation

        try {
            // From GitHub Copilot
            List<String> lines = Files.readAllLines(mapPath); // readAllLines returns a List wrapper
            // Catch if the tilemap file is empty
            if (lines.isEmpty()) {
                throw new IllegalStateException("Map file is empty: " + mapPath);
            }
            // End citation

            // Find the number of rows and columns
            rows = lines.size();
            columns = 0;
            for (String line : lines) {
                columns = Math.max(columns, line.length());
            }

            // Set the tile boolean array to the correct size
            tilemap = new Tile[rows][columns];
            // Cycle through all the tiles to assign them
            for (int row = 0; row < rows; row++) {
                String line = lines.get(row);
                for (int column = 0; column < columns; column++) {
                    // Grab the current character, or a space if it's past the written line in the file
                    char tileCode = column < line.length() ? line.charAt(column) : ' ';

                    // Assign the tile based on the character at the corresponding location
                    Tile tile = Tile.fromCode(tileCode);
                    tilemap[row][column] = tile;

                    if (tile == Tile.STARTPOINT) {
                        if (startPoint != null) {
                            throw new IllegalStateException("Tilemap contains more than one start point");
                        }
                        startPoint = new Point(column, row);
                    }
                }
            }

            if (startPoint == null) {
                throw new IllegalStateException("Tilemap does not contain a start point");
            }
        }

        // From Github Copilot
        catch (Exception e) {
            throw new IllegalStateException("Could not load map tilemap: " + mapPath, e);
        }
        // End citation
    }

    // Returns the map width in pixels so entities can be bounded to the loaded world.
    public int getWorldWidth() {
        return columns * TILE_SIZE;
    }

    // Returns the map height in pixels so entities can be bounded to the loaded world.
    public int getWorldHeight() {
        return rows * TILE_SIZE;
    }

    // Returns a copy of the start tile coordinate so callers cannot modify the map's
    // stored start point.
    public Point getStartPoint() {
        return new Point(startPoint);
    }

    // Searches the tile coordinates overlapping bounds for the requested checkpoint
    // tile type and returns the first matching tile coordinate.
    public Point getSpawnPointTouching(Rectangle bounds, Tile checkpointType) {
        // Find the tile coordinates of the bounds
        int startColumn = Math.max(0, bounds.x / TILE_SIZE);
        int endColumn = Math.min(columns - 1, (bounds.x + bounds.width - 1) / TILE_SIZE);
        int startRow = Math.max(0, bounds.y / TILE_SIZE);
        int endRow = Math.min(rows - 1, (bounds.y + bounds.height - 1) / TILE_SIZE);

        // Return the first spawn point that is found
        for (int row = startRow; row <= endRow; row++) {
            for (int column = startColumn; column <= endColumn; column++) {
                Tile tile = tilemap[row][column];
                if (tile == checkpointType) {
                    return new Point(column, row);
                }
            }
        }
        return null;
    }

    // Draws every tile currently visible from cameraObject's top-left world
    // position. Spawn tiles become enemies and are converted to air as they appear.
    public Enemy[] draw(Graphics g, Rectangle cameraObject) {
        // Define the top left corner of the screen in relation to the world origin
        Point topLeft = new Point(
            cameraObject.x + cameraObject.width / 2 - GamePanel.GAME_WIDTH / 2,
            cameraObject.y + cameraObject.height / 2 - GamePanel.GAME_HEIGHT / 2
        );

        ArrayList<Enemy> spawnedEnemies = new ArrayList<Enemy>();

        // Define the bounds to draw, rounding up in every direction to get partial tiles
        int startColumn = Math.max(0, topLeft.x / TILE_SIZE);
        int endColumn = Math.min(columns - 1, (topLeft.x + GamePanel.GAME_WIDTH) / TILE_SIZE);
        int startRow = Math.max(0, topLeft.y / TILE_SIZE);
        int endRow = Math.min(rows - 1, (topLeft.y + GamePanel.GAME_HEIGHT) / TILE_SIZE);

        // Keep track of the current tile for accessing properties
        Tile currentTile;

        // Keep track of the current tile's location on the screen
        int screenX;
        int screenY;

        // Iterate over all tiles on the screen
        for (int row = startRow; row <= endRow; row++) {
            for (int column = startColumn; column <= endColumn; column++) {
                // Get the tile at the current location
                currentTile = tilemap[row][column];

                // Spawn tiles convert to air when drawn and spawn the relevant enemy
                if (currentTile.getType() == Tile.Type.SPAWN) {
                    switch (currentTile) {
                        // Each enemy adds the equivalent enemy type to the list
                        case Tile.SLIME -> {
                            spawnedEnemies.add(new Slime(column * TILE_SIZE, row * TILE_SIZE));
                        }
                        case Tile.BAT -> {
                            spawnedEnemies.add(new Bat(column * TILE_SIZE, row * TILE_SIZE));
                        }
                        case Tile.GOBLIN -> {
                            spawnedEnemies.add(new Goblin(column * TILE_SIZE, row * TILE_SIZE));
                        }
                        default -> {} // Other tile types do nothing
                    }
                    tilemap[row][column] = Tile.AIR;
                }
                
                // Find the location of the current tile on the screen
                screenX = column * TILE_SIZE - topLeft.x;
                screenY = row * TILE_SIZE - topLeft.y;

                // Set the graphics colour to the tile's colour, and draw it to the screen
                g.setColor(currentTile.getColour());
                g.fillRect(screenX, screenY, TILE_SIZE, TILE_SIZE);
            }
        }

        return spawnedEnemies.toArray(new Enemy[spawnedEnemies.size()]);
    }

    // Checks whether an entity's feet overlap a solid tile.
    public boolean isStandingOnTerrain(Rectangle entity) {
        // Create a hitbox for the entity's feet, starting at the bottom of the hitbox and going down 2 pixels
        Rectangle feet = new Rectangle(entity.x, entity.y + entity.height, entity.width, 2);
        for (Rectangle tile : nearbyTileBoxes(feet, Tile.Type.SOLID)) {
            if (feet.intersects(tile)) {
                return true;
            }
        }
        return false;
    }

    // Checks whether the lower half of an entity overlaps a liquid tile.
    public boolean isInLiquid(Rectangle entity) {
        // Create a hitbox for the entity's legs: the bottom half of the hitbox
        Rectangle legs = new Rectangle(entity.x, entity.y + entity.height/2, entity.width, entity.height/2);
        for (Rectangle tile : nearbyTileBoxes(legs, Tile.Type.LIQUID)) {
            if (legs.intersects(tile)) {
                return true;
            }
        }
        return false;
    }

    // Checks whether the upper edge of an entity overlaps a void tile.
    public boolean isInVoid(Rectangle entity) {
        // Create a hitbox for the entity's head: the top of the hitbox
        Rectangle head = new Rectangle(entity.x, entity.y - 2, entity.width, 2);
        for (Rectangle tile : nearbyTileBoxes(head, Tile.Type.VOID)) {
            if (head.intersects(tile)) {
                return true;
            }
        }
        return false;
    }

    // Returns the pixel hitboxes of nearby tiles matching the requested tile type.
    // The extra tile of search padding lets callers resolve collisions at tile edges.
    public Rectangle[] nearbyTileBoxes(Rectangle bounds, Tile.Type type) {
        // Define the bounds to check, rounding up in every direction to check past the bounds
        int startColumn = Math.max(0, bounds.x / TILE_SIZE - 1);
        int endColumn = Math.min(columns - 1, (bounds.x + bounds.width) / TILE_SIZE + 1);
        int startRow = Math.max(0, bounds.y / TILE_SIZE - 1);
        int endRow = Math.min(rows - 1, (bounds.y + bounds.height) / TILE_SIZE + 1);

        // Create a new list to store all the tiles nearby which have collision
        java.util.ArrayList<Rectangle> terrain = new java.util.ArrayList<Rectangle>();
        for (int row = startRow; row <= endRow; row++) {
            for (int column = startColumn; column <= endColumn; column++) {
                
                // Only add the tile if it matches the given type
                if (tilemap[row][column].getType() == type) {
                    terrain.add(new Rectangle(column * TILE_SIZE, row * TILE_SIZE,
                        TILE_SIZE, TILE_SIZE));
                }
            }
        }

        // Return an array since it doesn't need to be modified further
        return terrain.toArray(new Rectangle[terrain.size()]);
    }
}
