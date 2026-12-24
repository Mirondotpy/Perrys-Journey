/*
Author: Miron Attard
Date modified: 2026/12/23
Description: Map class loads the world from a text tilemap, and handles collision code and map drawing.
*/

import java.awt.*;
import java.nio.file.*; // nio is a file reading package, implementation from GitHub Copilot
import java.util.List;

public class Map {
    public static final int TILE_SIZE = 32; // Tile size in pixels

    private boolean[][] tilemap;
    private int columns;
    private int rows;

    public Map() {
        loadTilemap(); // Populate the tilemap with the data in the file 
    }

    // loadTilemap function written mostly by GitHub Copilot
    private void loadTilemap() {
        String tilemapFile = "tilemap.txt";
        Path mapPath = Paths.get("World Data", tilemapFile);

        // Catch invalid path if the file is moved or renamed
        if (mapPath == null) {
            throw new IllegalStateException("Could not find " + tilemapFile);
        }

        // Written by GitHub Copilot using prompt
        // "Please change this implementation based on a list of Rectangles to a tilemap that reads from a text file.
        // # represents a tile and space represents air. Make sure to catch any errors in input or file path."
        try {
            // readAllLines returns a List wrapper
            List<String> lines = Files.readAllLines(mapPath);
            // Catch if the tilemap file is empty
            if (lines.isEmpty()) {
                throw new IllegalStateException("Map file is empty: " + mapPath);
            }

            // Find the number of rows and columns
            rows = lines.size();
            columns = 0;
            for (String line : lines) {
                columns = Math.max(columns, line.length());
            }

            // Set the tile boolean array to the correct size
            tilemap = new boolean[rows][columns];
            // Cycle through all the tiles to assign them
            for (int row = 0; row < rows; row++) {
                String line = lines.get(row);
                for (int column = 0; column < columns; column++) {
                    // Grab the current character, or a space if it's past the written line in the file
                    char tile = column < line.length() ? line.charAt(column) : ' ';

                    // Assign the tile based on the character at the corresponding location
                    if (tile == '#') {
                        tilemap[row][column] = true;
                    } else if (tile == ' ') {
                        tilemap[row][column] = false;
                    } else {
                        // File contains an invalid character
                        throw new IllegalStateException(
                            "Invalid tile '" + tile + "' in " + mapPath
                            + " at row " + (row + 1) + ", column " + (column + 1)
                        );
                    }
                }
            }
        }
        catch (Exception exception) {
            throw new IllegalStateException("Could not load map tilemap: " + mapPath, exception);
        }
        // End citation
    }

    public int getWorldWidth() {
        return columns * TILE_SIZE;
    }

    public int getWorldHeight() {
        return rows * TILE_SIZE;
    }

    public void draw(Graphics g, Player player) {
        g.setColor(Color.black);

        int screenCentreX = GamePanel.GAME_WIDTH / 2; // Define the centres of the screen and Perry
        int screenCentreY = GamePanel.GAME_HEIGHT / 2;
        int playerCentreX = player.x + player.width / 2;
        int playerCentreY = player.y + player.height / 2;
        Rectangle visibleWorld = new Rectangle(
            playerCentreX - screenCentreX, // Location is the top right corner of the screen
            playerCentreY - screenCentreY,
            GamePanel.GAME_WIDTH, // Uses the bounds of the screen
            GamePanel.GAME_HEIGHT
        );

        // Fill a rectangle with the dimensions and location of each tile
        for (Rectangle tile : nearbyTerrain(visibleWorld)) {
            // Find the screen location of the tile
            int screenX = tile.x - playerCentreX + screenCentreX;
            int screenY = tile.y - playerCentreY + screenCentreY;

            g.fillRect(screenX, screenY, TILE_SIZE, TILE_SIZE);
        }
    }

    public boolean isStandingOnTerrain(Player player) {
        // Create a hitbox for Perry's feet, starting at the bottom of the hitbox and going down 2 pixels
        Rectangle feet = new Rectangle(player.x, player.y + player.height, player.width, 2);
        for (Rectangle tile : nearbyTerrain(feet)) {
            if (feet.intersects(tile)) {
                return true;
            }
        }
        return false;
    }

    // Iterate over potentially overlapping tiles instead of every tile on the map
    public Rectangle[] nearbyTerrain(Rectangle bounds) {
        // Define the bounds to check, rounding up in every direction to check past the bounds
        int startColumn = Math.max(0, bounds.x / TILE_SIZE - 1);
        int endColumn = Math.min(columns - 1, (bounds.x + bounds.width) / TILE_SIZE + 1);
        int startRow = Math.max(0, bounds.y / TILE_SIZE - 1);
        int endRow = Math.min(rows - 1, (bounds.y + bounds.height) / TILE_SIZE + 1);

        // Create a new list of all the tiles nearby which have collision
        java.util.ArrayList<Rectangle> terrain = new java.util.ArrayList<Rectangle>();
        for (int row = startRow; row <= endRow; row++) {
            for (int column = startColumn; column <= endColumn; column++) {
                if (tilemap[row][column]) { // If current tile has collision
                    terrain.add(new Rectangle(column * TILE_SIZE, row * TILE_SIZE,
                        TILE_SIZE, TILE_SIZE));
                }
            }
        }

        // Return an array since it doesn't need to be modified further
        return terrain.toArray(new Rectangle[terrain.size()]);
    }
}
