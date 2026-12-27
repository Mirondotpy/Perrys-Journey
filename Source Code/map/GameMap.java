/*
Author: Miron Attard
Date modified: 2026/12/26
Description: Map class loads the world from a text tilemap, and handles collision code and map drawing.
*/

package map;

import java.awt.*;
import java.nio.file.*; // nio is a file reading package, implementation from GitHub Copilot
import java.util.List;

import enemy.*;
import gamelogic.GamePanel;
import player.*;

public class GameMap {
    public static final int TILE_SIZE = 32; // Tile size in pixels

    private Tile[][] tilemap;
    private int columns;
    private int rows;
    private Point startPoint;

    public GameMap() {
        loadTilemap(); // Populate the tilemap with the data in the file 
    }

    // file i/o code written by GitHub Copilot using prompt
    // "Please change this implementation based on a list of Rectangles to a boolean tilemap that reads from a text file.
    // # represents a tile and space represents air. Make sure to catch any errors in input or file path."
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

    // Small getters for GamePanel to access the size of the world in pixels
    public int getWorldWidth() {
        return columns * TILE_SIZE;
    }

    public int getWorldHeight() {
        return rows * TILE_SIZE;
    }

    // Returns the start point in tile coordinates
    public Point getStartPoint() {
        return new Point(startPoint);
    }

    // Returns the coordinates of a start/checkpoint tile overlapping bounds.
    public Point getSpawnPointTouching(Rectangle bounds) {
        // Find the tile coordinates of the bounds
        int startColumn = Math.max(0, bounds.x / TILE_SIZE);
        int endColumn = Math.min(columns - 1, (bounds.x + bounds.width - 1) / TILE_SIZE);
        int startRow = Math.max(0, bounds.y / TILE_SIZE);
        int endRow = Math.min(rows - 1, (bounds.y + bounds.height - 1) / TILE_SIZE);

        // Return the first spawn point that is found
        for (int row = startRow; row <= endRow; row++) {
            for (int column = startColumn; column <= endColumn; column++) {
                Tile tile = tilemap[row][column];
                if (tile == Tile.STARTPOINT || tile == Tile.CHECKPOINT) {
                    return new Point(column, row);
                }
            }
        }
        return null;
    }

    // Draws the tiles which are in view of the camera to the screen
    public void draw(Graphics g, Player perry) {
        // Define the top left corner of the screen in relation to the world origin
        Point topLeft = new Point(
            perry.x + perry.width / 2 - GamePanel.GAME_WIDTH / 2,
            perry.y + perry.height / 2 - GamePanel.GAME_HEIGHT / 2
        );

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

        // Iterate over all tiles in the viewport
        for (int row = startRow; row <= endRow; row++) {
            for (int column = startColumn; column <= endColumn; column++) {
                // Get the tile at the current location
                currentTile = tilemap[row][column];
                
                // Find the location of the current tile on the screen
                screenX = column * TILE_SIZE - topLeft.x;
                screenY = row * TILE_SIZE - topLeft.y;

                // Set the graphics colour to the tile's colour, and draw it to the screen
                g.setColor(currentTile.getColour());
                g.fillRect(screenX, screenY, TILE_SIZE, TILE_SIZE);
            }
        }
    }

    // Checks whether the player is standing on a collidable tile
    public boolean isStandingOnTerrain(Player player) {
        // Create a hitbox for the player's feet, starting at the bottom of the hitbox and going down 2 pixels
        Rectangle feet = new Rectangle(player.x, player.y + player.height, player.width, 2);
        for (Rectangle tile : nearbyTileBoxes(feet, Tile.Type.SOLID)) {
            if (feet.intersects(tile)) {
                return true;
            }
        }
        return false;
    }

    // Checks whether an enemy is standing on a collidable tile
    public boolean isStandingOnTerrain(Enemy enemy) {
        // Create a hitbox for the enemy's feet, starting at the bottom of the hitbox and going down 2 pixels
        Rectangle feet = new Rectangle(enemy.x, enemy.y + enemy.height, enemy.width, 2);
        for (Rectangle tile : nearbyTileBoxes(feet, Tile.Type.SOLID)) {
            if (feet.intersects(tile)) {
                return true;
            }
        }
        return false;
    }

    // Checks whether the player is standing in a liquid
    public boolean isInLiquid(Player player) {
        // Create a hitbox for the player's legs: the bottom half of the hitbox
        Rectangle legs = new Rectangle(player.x, player.y + player.height/2, player.width, player.height/2);
        for (Rectangle tile : nearbyTileBoxes(legs, Tile.Type.LIQUID)) {
            if (legs.intersects(tile)) {
                return true;
            }
        }
        return false;
    }

    // Checks whether an enemy is standing in a liquid
    public boolean isInLiquid(Enemy enemy) {
        // Create a hitbox for the enemy's legs: the bottom half of the hitbox
        Rectangle legs = new Rectangle(enemy.x, enemy.y + enemy.height/2, enemy.width, enemy.height/2);
        for (Rectangle tile : nearbyTileBoxes(legs, Tile.Type.LIQUID)) {
            if (legs.intersects(tile)) {
                return true;
            }
        }
        return false;
    }

    // Checks whether the player is in the void
    public boolean isInVoid(Player player) {
        // Create a hitbox for the player's head: the top of the hitbox
        Rectangle head = new Rectangle(player.x, player.y - 2, player.width, 2);
        for (Rectangle tile : nearbyTileBoxes(head, Tile.Type.VOID)) {
            if (head.intersects(tile)) {
                return true;
            }
        }
        return false;
    }

    // Checks whether an enemy is in the void
    public boolean isInVoid(Enemy enemy) {
        // Create a hitbox for the enemy's head: the top of the hitbox
        Rectangle head = new Rectangle(enemy.x, enemy.y - 2, enemy.width, 2);
        for (Rectangle tile : nearbyTileBoxes(head, Tile.Type.VOID)) {
            if (head.intersects(tile)) {
                return true;
            }
        }
        return false;
    }

    // Returns an array containing the hitboxes of all collidable tiles near a specified Rectangle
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
