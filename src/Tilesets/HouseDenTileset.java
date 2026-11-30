package Tilesets;

// The den (living room) of the house: 11 x 9 tiles (see RoomTileset for what the layout characters mean).
//   top wall             fireplace built into the wall in the middle (x 4-6), its stone hearth on the floor in front
//                        (walkable), a portrait either side
//   top corners          grandfather clock (1, 1) and radio cabinet (9, 1), standing against the wall
//   around the fire      armchairs at (3, 3) and (7, 3) facing the coffee table (5, 3), on a big rug
//                        sofa (4-6, 5) facing the fire
//   left wall            bookshelf (1, 4-5)
//   bottom corners       upright piano (1-2, 7), side table with a lamp (8, 7)
//   bottom wall          two curtained windows
// Doors (wall tiles the map gives a script):
//   (10, 6)  right wall, back to the entrance hall
public class HouseDenTileset extends RoomTileset {

    private static final String[] LAYOUT = {
        "+^^^^^^^^^+",
        "<^.......^>",
        "<.........>",
        "<..#.#.#..>",
        "<#........>",
        "<#..###...>",
        "<.........>",
        "<##.....#.>",
        "+vvvvvvvvv+",
    };

    public HouseDenTileset() {
        super("HouseDenTileset.png");
    }

    @Override
    protected String[] getLayout() {
        return LAYOUT;
    }
}
