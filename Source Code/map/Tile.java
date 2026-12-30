package map;
/*
Author: Miron Attard
Date modified: 2026/12/28
Description: Tile enum stores different types of tiles with their properties.
*/

import java.awt.*;

// Enum structure and syntax from https://www.w3schools.com/java/java_enums.asp
public enum Tile {
    // Define types of tile
    TERRAIN('#', Type.SOLID, Color.black),
    WATER('~', Type.LIQUID, new Color(161, 217, 255)),
    VOID('v', Type.VOID, new Color(32, 32, 32)),
    AIR(' ', Type.PASSABLE, Color.white),

    STARTPOINT('@', Type.PASSABLE, Color.green),
    MAJORCHECKPOINT('!', Type.PASSABLE, Color.green),
    MINORCHECKPOINT('?', Type.PASSABLE, new Color(0, 255, 170)),

    // Arena entrance and exit walls are configured in the tilemap.
    // They are passable until the arena activates, when they become solid.
    ARENASTART('$', Type.PASSABLE, Color.white),
    ARENAEXIT('%', Type.PASSABLE, Color.white),

    SLIME('s', Type.SPAWN, Color.black),
    BAT('b', Type.SPAWN, Color.black),
    GOBLIN('g', Type.SPAWN, Color.black);

    // Define tile properties
    private char code; // The tile's representation in the tilemap
    public enum Type{ // Collision behaviour
        SOLID,
        LIQUID,
        PASSABLE,
        VOID,
        SPAWN
    };
    private Type type;
    private Color colour; // Temporary, will be replaced with image later

    // Enum constructor from https://www.w3schools.com/java/java_enum_constructor.asp
    private Tile(char code, Type type, Color colour) {
        // End citation
        this.code = code;
        this.type = type;
        this.colour = colour;
    }

    // Small getters to check states
    public Type getType() {
        return type;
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
