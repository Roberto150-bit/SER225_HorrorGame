package Tilesets;

// The study (old office and library) of the house: 11 x 9 tiles (see RoomTileset for what the layout characters mean).
//   top wall             a tall curtained window behind the desk (x 4-6)
//   along the top        tall bookshelves (1-3, 1) and (7-9, 1), standing against the wall
//   middle               big desk (4-6, 3) with a typewriter, papers and a lamp, on a rug; its chair at (5, 2) is walkable
//   right wall           bookshelf (9, 3-6)
//   reading corner       armchair (6, 6) and a side table with a lamp (7, 6)
//   left wall            filing cabinets (1, 6-7), below the door, their drawers facing into the room
//   bottom               a globe (8, 7)
// Doors (wall tiles the map gives a script):
//   (0, 5)  left wall, back to the entrance hall
public class HouseStudyTileset extends RoomTileset {

    private static final String[] LAYOUT = {
        "+^^^^^^^^^+",
        "<^^^...^^^>",
        "<.........>",
        "<...###..#>",
        "<........#>",
        "<........#>",
        "<#....##.#>",
        "<#......#.>",
        "+vvvvvvvvv+",
    };

    public HouseStudyTileset() {
        super("HouseStudyTileset.png");
    }

    @Override
    protected String[] getLayout() {
        return LAYOUT;
    }
}
