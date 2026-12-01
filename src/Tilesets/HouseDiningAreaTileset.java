
package Tilesets;

// The dining area of the house: 15 x 22 tiles.
//
//   upper wall           rows 1-3, wooden wall with shelves and decorations
//   bar counter          rows 4-5, long counter along the upper portion
//   bar stools           row 6, four stools in front of the counter
//   central carpet       rows 7-20, long red carpet running vertically
//   upper dining area    tables at (2, 8) and (10, 8)
//   lower dining area    tables at (2, 14) and (10, 14)
//   bottom left          fireplace and red armchair
//   bottom right         piano
//
// Doors (tiles the map gives a script):
//   (7, 21) bottom wall, double entrance doors
//
// Furniture marked with # is completely impassable.
// The carpet and open floor areas remain walkable.

public class HouseDiningAreaTileset extends RoomTileset {

    private static final String[] LAYOUT = {
        "+^^^^^^^^^^^^^+",
        "<#############>",
        "<.............>",
        "<.............>",
        "<##########...>",
        "<##########...>",
        "<.#.#.#..#....>",
        "<.............>",
        "<.#.......#...>",
        "<###.....###..>",
        "<.###.....###.>",
        "<..#.......#..>",
        "<#...........#>",
        "<##.......#..#>",
        "<###.....###..>",
        "<.###.....###.>",
        "<..#.......#..>",
        "<.............>",
        "<#.#........##>",
        "<#..........##>",
        "<.............>",
        "+vvvvvvvvvvvvv+",
    };

    public HouseDiningAreaTileset() {
        super("HouseDiningAreaTileset.png");
    }

    @Override
    protected String[] getLayout() {
        return LAYOUT;
    }
}
