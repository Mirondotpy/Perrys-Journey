/*
Author: Miron Attard
Date modified: 2026/12/24
Description: Tile enum stores different types of tiles with their properties.
*/

// Enum structure and syntax from https://www.w3schools.com/java/java_enums.asp
public enum Tile {
    // Define types of tile
    TERRAIN('#', true, false),
    WATER('~', false, true),
    AIR(' ', false, false);

    // Define tile properties
    private int code; // The tile's representation in the tilemap
    private boolean solid;
    private boolean liquid;

    // Enum constructor from https://www.w3schools.com/java/java_enum_constructor.asp
    private Tile(char code, boolean solid, boolean liquid) {
        this.code = code;
        this.solid = solid;
        this.liquid = liquid;
    }

    // Small getters to check solid and liquid states
    public boolean isSolid() {
        return solid;
    }

    public boolean isLiquid() {
        return liquid;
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
