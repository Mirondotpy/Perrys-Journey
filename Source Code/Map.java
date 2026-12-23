/*
Author: Miron
Date modified: 2026/12/22
Description: Loads the world from a text tilemap and draws/collides with solid tiles.
*/

import java.awt.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

public class Map {
    public static final int TILE_SIZE = 32; // Tile size in pixels

    private boolean[][] tiles;
    private int columns;
    private int rows;

    public Map() {
        loadTilemap();
    }

    private void loadTilemap() {
        Path mapPath = Paths.get("Source Code", "map.txt");

        if (mapPath == null) {
            throw new IllegalStateException("Could not find map.txt in 'Source Code/map.txt' or 'map.txt'");
        }

        try {
            List<String> lines = Files.readAllLines(mapPath);
            if (lines.isEmpty()) {
                throw new IllegalStateException("Map file is empty: " + mapPath);
            }

            rows = lines.size();
            columns = 0;
            for (String line : lines) {
                columns = Math.max(columns, line.length());
            }

            tiles = new boolean[rows][columns];
            for (int row = 0; row < rows; row++) {
                String line = lines.get(row);
                for (int column = 0; column < columns; column++) {
                    char tile = column < line.length() ? line.charAt(column) : ' ';
                    if (tile == '#') {
                        tiles[row][column] = true;
                    } else if (tile == ' ') {
                        tiles[row][column] = false;
                    } else {
                        throw new IllegalStateException(
                            "Invalid tile '" + tile + "' in " + mapPath
                            + " at row " + (row + 1) + ", column " + (column + 1)
                        );
                    }
                }
            }
        } catch (Exception exception) {
            throw new IllegalStateException("Could not load map tilemap: " + mapPath, exception);
        }
    }

    public int getWorldWidth() {
        return columns * TILE_SIZE;
    }

    public int getWorldHeight() {
        return rows * TILE_SIZE;
    }

    public void draw(Graphics g, Player perry) {
        g.setColor(Color.black);

        int screenCentreX = GamePanel.GAME_WIDTH / 2; // Define the centre of the screen
        int screenCentreY = GamePanel.GAME_HEIGHT / 2;
        int playerCentreX = perry.x + perry.width / 2;
        int playerCentreY = perry.y + perry.height / 2;
        Rectangle visibleWorld = new Rectangle(
            playerCentreX - screenCentreX + 100,
            playerCentreY - screenCentreY + 100,
            GamePanel.GAME_WIDTH - 200,
            GamePanel.GAME_HEIGHT - 200
        );

        for (Rectangle terrain : nearbyTerrain(visibleWorld)) {
            int screenX = terrain.x - playerCentreX + screenCentreX;
            int screenY = terrain.y - playerCentreY + screenCentreY;


            g.fillRect(screenX, screenY, terrain.width, terrain.height);
        }
    }

    // Resolve collision on the two axes separately. This prevents a diagonal
    // move from tunneling through a wall or floor and lets the previous position
    // identify whether the player arrived from above, below, left, or right.
    public void resolveCollisions(Player perry, int previousX, int previousY) {
        Rectangle playerBounds = new Rectangle(perry.x, perry.y, perry.width, perry.height);

        for (Rectangle tile : nearbyTerrain(playerBounds)) {
            if (playerBounds.intersects(tile)) {
                if (previousX + perry.width <= tile.x) {
                    perry.x = tile.x - perry.width;
                } else if (previousX >= tile.x + tile.width) {
                    perry.x = tile.x + tile.width;
                }
                playerBounds.setLocation(perry.x, perry.y);
            }
        }

        playerBounds.setLocation(perry.x, perry.y);
        for (Rectangle terrain : nearbyTerrain(playerBounds)) {
            if (playerBounds.intersects(terrain)) {
                if (previousY + perry.height <= terrain.y) {
                    perry.y = terrain.y - perry.height;
                    perry.setYVelocity(0);
                } else if (previousY >= terrain.y + terrain.height) {
                    perry.y = terrain.y + terrain.height;
                    perry.setYVelocity(0);
                }
                playerBounds.setLocation(perry.x, perry.y);
            }
        }

        // Check whether Perry is standing on terrain and set inAir status accordingly
        perry.setInAir(!isStandingOnTerrain(perry));
    }

    public boolean isStandingOnTerrain(Player player) {
        // Create a hitbox for Perry's feet, starting at the bottom of the hitbox and going down 2 pixels
        Rectangle feet = new Rectangle(player.x + 2, player.y + player.height, Math.max(1, player.width - 4), 2);
        for (Rectangle tile : nearbyTerrain(feet)) {
            if (feet.intersects(tile)) {
                return true;
            }
        }
        return false;
    }

    // Iterate only potentially overlapping tile cells instead of every tile on the map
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
                if (tiles[row][column]) { // If current tile has collision
                    terrain.add(new Rectangle(column * TILE_SIZE, row * TILE_SIZE,
                        TILE_SIZE, TILE_SIZE));
                }
            }
        }
        return terrain.toArray(new Rectangle[terrain.size()]);
    }
}
