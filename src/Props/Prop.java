package Props;

import Builders.FrameBuilder;
import GameObject.GameObject;
import GameObject.ImageEffect;
import GameObject.Rectangle;
import Level.EnhancedMapTile;
import Level.Map;
import Level.TileType;
import Utils.Point;

// A piece of furniture or decoration (see PropType for the list) placed in a map.
// Add props in a map's loadEnhancedMapTiles(), e.g.
//     enhancedMapTiles.add(Prop.atTile(this, PropType.PIANO, 1, 7));
// Furniture blocks the player; give a prop an interact script (a door's DoorScript, a textbox) like any map tile.
// See src/Props/README.md for more.
public class Prop extends EnhancedMapTile {
    // props are drawn at 2x, the same as the room tilesets, so a 32px picture fills a 64px tile
    public static final int SCALE = 2;

    private final PropType type;

    // location is where the top-left corner of the picture goes
    public Prop(PropType type, Point location) {
        this(type, location, ImageEffect.NONE);
    }

    // flip is ImageEffect.FLIP_HORIZONTAL, FLIP_VERTICAL or FLIP_H_AND_V to mirror the picture
    // (e.g. ARMCHAIR_GREEN_FACING_LEFT flipped horizontally faces right)
    public Prop(PropType type, Point location, ImageEffect flip) {
        super(location.x, location.y, buildPicture(type, location, flip), null,
                type.blocksPlayer() ? TileType.NOT_PASSABLE : TileType.PASSABLE);
        this.type = type;
    }

    // puts a prop on the map's tile grid, centred on the tiles it covers: the block of tiles starting at
    // (tileX, tileY) that's as big as the prop, rounded to whole tiles (so a 1-tile lamp table sits in the middle
    // of its tile, and a 3-tile sofa lines up with the 3 tiles from tileX).
    // tileX and tileY can be fractions (4.5f is half way across tile 4) to nudge a prop off the grid.
    public static Prop atTile(Map map, PropType type, float tileX, float tileY) {
        return atTile(map, type, tileX, tileY, ImageEffect.NONE);
    }

    public static Prop atTile(Map map, PropType type, float tileX, float tileY, ImageEffect flip) {
        return new Prop(type, tileGridLocation(map, tileX, tileY, type.getWidth(), type.getHeight()), flip);
    }

    public PropType getType() {
        return type;
    }

    @Override
    public boolean isOnFloor() {
        return type.isOnFloor();
    }

    // where a picture of the given size (in its own pixels) goes to sit centred on its tiles from (tileX, tileY)
    static Point tileGridLocation(Map map, float tileX, float tileY, int pictureWidth, int pictureHeight) {
        int tileWidth = map.getTileset().getScaledSpriteWidth();
        int tileHeight = map.getTileset().getScaledSpriteHeight();
        Point origin = map.getPositionByTileIndex(0, 0);
        int drawnWidth = pictureWidth * SCALE;
        int drawnHeight = pictureHeight * SCALE;
        int tilesAcross = Math.max(1, Math.round((float) drawnWidth / tileWidth));
        int tilesDown = Math.max(1, Math.round((float) drawnHeight / tileHeight));
        float x = origin.x + tileX * tileWidth + (tilesAcross * tileWidth - drawnWidth) / 2f;
        float y = origin.y + tileY * tileHeight + (tilesDown * tileHeight - drawnHeight) / 2f;
        return new Point(Math.round(x), Math.round(y));
    }

    private static GameObject buildPicture(PropType type, Point location, ImageEffect flip) {
        Rectangle solid = type.getSolidArea();
        int x = Math.round(solid.getX());
        int y = Math.round(solid.getY());
        // a mirrored picture has its solid area mirrored too
        if (flip == ImageEffect.FLIP_HORIZONTAL || flip == ImageEffect.FLIP_H_AND_V) {
            x = type.getWidth() - x - solid.getWidth();
        }
        if (flip == ImageEffect.FLIP_VERTICAL || flip == ImageEffect.FLIP_H_AND_V) {
            y = type.getHeight() - y - solid.getHeight();
        }
        return new GameObject(location.x, location.y, new FrameBuilder(type.getImage())
                .withScale(SCALE)
                .withImageEffect(flip)
                .withBounds(x, y, solid.getWidth(), solid.getHeight())
                .build());
    }
}
