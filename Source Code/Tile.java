/*
Author: Miron Attard
Date modified: 2026/12/24
Description: Tile enum stores different types of tiles with their properties.
*/

import java.awt.*;

// Enum structure and syntax from https://www.w3schools.com/java/java_enums.asp
public enum Tile {
    // Define types of tile
    TERRAIN('#', true, false, Color.black),
    WATER('~', false, true, new Color(161, 217, 255)),
    STARTPOINT('!', false, false, Color.green),
    AIR(' ', false, false, Color.white);

    // Define tile properties
    private char code; // The tile's representation in the tilemap
    private boolean solid;
    private boolean liquid;
    private Color colour; // Temporary, will be replaced with image later

    // Enum constructor from https://www.w3schools.com/java/java_enum_constructor.asp
    private Tile(char code, boolean solid, boolean liquid, Color colour) {
        // End citation
        this.code = code;
        this.solid = solid;
        this.liquid = liquid;
        this.colour = colour;
    }

    // Small getters to check states
    public boolean isSolid() {
        return solid;
    }

    public boolean isLiquid() {
        return liquid;
    }

    public Color getColour() {
        return colour;
    }

    public static Tile fromCode(char code) {
        // Loop through all the values using values() function
        // values() from https://www.w3schools.com/java/java_enums.asp
        for (Tile tile : Tile.values()) {
            // End citation
            if (tile.code == code) {
                // Return the tile if a match is found
                return tile;
            }
        }

        return AIR; // Default to air if a code isn't found
    }
}
