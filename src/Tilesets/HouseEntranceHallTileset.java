package Tilesets;

// The entrance hall of the house: 15 x 13 tiles (see RoomTileset for what the layout characters mean).
// Two great staircases climb the side walls to a gallery along the top of the room.
//   gallery (upstairs)     rows 1-2, wood floor and a long runner; the door to the upstairs hall is in the top wall at (7, 0)
//   balustrade             row 3, x 5-9, along the edge of the gallery, with corner posts at (4, 3) and (10, 3)
//   left staircase         x 1-3, rows 3-8, banister down its inner side at x 4 (newel post at the foot, (4, 8))
//   right staircase        x 11-13, rows 3-8, banister down its inner side at x 10 (newel post at (10, 8))
//   under the gallery      the front of the gallery floor along row 4 (x 5-9), with a locked door in it at (7, 4)
//                          (the cellar door Grace came up through), and dead potted plants at (5, 4) and (9, 4)
//   middle of the hall     round table with a candelabra at (7, 6), on a big rug, with a runner down to the front doors
//   bottom corners         coat stand (1, 11), umbrella stand (13, 11)
// Doors (tiles the map gives a script):
//   (0, 10)  left wall,   to the den
//   (14, 10) right wall,  to the study
//   (7, 4)   the locked cellar door under the gallery that Grace came up through
//   (7, 12)  bottom wall, the front doors (chained from outside), with a tall window either side
//   (7, 0)   top wall,    upstairs
public class HouseEntranceHallTileset extends RoomTileset {

    private static final String[] LAYOUT = {
        "+^^^^^^^^^^^^^+",
        "<.............>",
        "<.............>",
        "<...#^^^^^#...>",
        "<...<#^#^#>...>",
        "<...<.....>...>",
        "<...<..#..>...>",
        "<...<.....>...>",
        "<...<.....>...>",
        "<.............>",
        "<.............>",
        "<#...........#>",
        "+vvvvvvvvvvvvv+",
    };

    public HouseEntranceHallTileset() {
        super("HouseEntranceHallTileset.png");
    }

    @Override
    protected String[] getLayout() {
        return LAYOUT;
    }
}
