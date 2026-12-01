package Tilesets;

import Builders.FrameBuilder;
import Builders.MapTileBuilder;
import Engine.ImageLoader;
import Level.TileType;
import Level.Tileset;
import java.util.ArrayList;

// A tileset made from one picture of a whole room (for example a room drawn in deepnight's RPG Map editor and
// brought in with MapEditor.RoomImageImporter), cut into 32x32 tiles with a 1px grid line between them.
// Which tiles block the player comes from a text layout of the room, one character per tile:
//   .  floor, walkable
//   #  solid all the way through (furniture, posts...)
//   ^  solid along the top 3/4 (the top wall, a railing along the top of a tile)
//   v  solid along the bottom 5/8 (the bottom wall)
//   <  solid along the left 5/8 (the left wall, a banister on the left of a tile)
//   >  solid along the right 5/8 (the right wall, a banister on the right of a tile)
//   +  solid corner
// the partial ones let the player walk right up to a wall instead of stopping a tile short of it
// doors are ordinary wall tiles: the room's Map class gives them a DoorScript
// the room's map file just numbers the tiles in order (0, 1, 2... across each row), so tile n is the nth tile of the picture
public abstract class RoomTileset extends Tileset {
    private static final int TILE_SIZE = 32;
    private static final int SCALE = 2;

    protected RoomTileset(String imageFileName) {
        super(ImageLoader.load(imageFileName), TILE_SIZE, TILE_SIZE, SCALE);
    }

    // the room's layout, one string per row of tiles (see the key above)
    // return a static field: this is called while the Tileset constructor is still running, before instance fields are set
    protected abstract String[] getLayout();

    @Override
    public ArrayList<MapTileBuilder> defineTiles() {
        String[] layout = getLayout();
        checkLayoutMatchesImage(layout);

        ArrayList<MapTileBuilder> tiles = new ArrayList<>();
        for (int row = 0; row < layout.length; row++) {
            for (int col = 0; col < layout[row].length(); col++) {
                tiles.add(buildTile(layout[row].charAt(col), row, col));
            }
        }
        return tiles;
    }

    private MapTileBuilder buildTile(char type, int row, int col) {
        FrameBuilder frame = new FrameBuilder(getSubImage(row, col)).withScale(tileScale);
        switch (type) {
            case '.':
                return new MapTileBuilder(frame.build());
            case '^':
                frame.withBounds(0, 0, 32, 24);
                break;
            case 'v':
                frame.withBounds(0, 12, 32, 20);
                break;
            case '<':
                frame.withBounds(0, 0, 20, 32);
                break;
            case '>':
                frame.withBounds(12, 0, 20, 32);
                break;
            case '#':
            case '+':
                break;
            default:
                throw new IllegalStateException(getClass().getSimpleName() + ": unknown tile '" + type
                        + "' at column " + col + ", row " + row + " of the layout");
        }
        return new MapTileBuilder(frame.build()).withTileType(TileType.NOT_PASSABLE);
    }

    // a mismatch here means the room's picture was redrawn at a different size without updating the layout (or the other way round)
    private void checkLayoutMatchesImage(String[] layout) {
        int columns = layout[0].length();
        for (String row : layout) {
            if (row.length() != columns) {
                throw new IllegalStateException(getClass().getSimpleName() + ": every row of the layout needs "
                        + columns + " tiles, but this one has " + row.length() + ": \"" + row + "\"");
            }
        }
        int expectedWidth = columns * (TILE_SIZE + 1) - 1;
        int expectedHeight = layout.length * (TILE_SIZE + 1) - 1;
        if (image.getWidth() != expectedWidth || image.getHeight() != expectedHeight) {
            throw new IllegalStateException(String.format(
                    "%s: the room picture is %dx%d px, but the layout is %dx%d tiles, which needs a %dx%d px picture"
                            + " (32px tiles with a 1px line between them)",
                    getClass().getSimpleName(), image.getWidth(), image.getHeight(),
                    columns, layout.length, expectedWidth, expectedHeight));
        }
    }
}
