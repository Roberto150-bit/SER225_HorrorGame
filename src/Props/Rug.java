package Props;

import Builders.FrameBuilder;
import GameObject.GameObject;
import Level.EnhancedMapTile;
import Level.Map;
import Level.TileType;
import Utils.Point;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.Random;

// A rug or carpet runner of any size, drawn in the same style as the house rooms' rugs (RugStyle has the colours).
// The player walks over it, and it's drawn under the props, so furniture can stand on it whatever order they're added in.
//     enhancedMapTiles.add(Rug.atTile(this, 2, 3, 6, 4, RugStyle.GREEN));        // 6 x 4 tiles, from tile (2, 3)
//     enhancedMapTiles.add(Rug.atTile(this, 7, 8, 2, 5, RugStyle.RUNNER_RED));   // a runner 2 tiles wide, 5 long
// A rug has a border, a diamond in the middle, worn patches and a fringe on its short ends.
// A runner has a gold stripe down each long side, and open ends.
public class Rug extends EnhancedMapTile {
    // picture pixels to a tile (drawn at Prop.SCALE, like the props)
    private static final int TILE = 32;
    private static final int FRINGE_LENGTH = 3;

    private final RugStyle style;

    // location is the top-left corner; sizes are in tiles (of a house/dungeon map, which are 64px on screen)
    public Rug(Point location, float widthInTiles, float heightInTiles, RugStyle style) {
        this(location, draw(Math.max(1, Math.round(widthInTiles * TILE)), Math.max(1, Math.round(heightInTiles * TILE)), style), style);
    }

    private Rug(Point location, BufferedImage picture, RugStyle style) {
        super(location.x, location.y, new GameObject(location.x, location.y,
                new FrameBuilder(picture).withScale(Prop.SCALE).build()), null, TileType.PASSABLE);
        this.style = style;
    }

    // a rug covering exactly the tiles from (tileX, tileY), widthInTiles across and heightInTiles down
    // (all can be fractions, e.g. 0.5f to start half way into a tile)
    public static Rug atTile(Map map, float tileX, float tileY, float widthInTiles, float heightInTiles, RugStyle style) {
        int tileWidth = map.getTileset().getScaledSpriteWidth();
        int tileHeight = map.getTileset().getScaledSpriteHeight();
        Point origin = map.getPositionByTileIndex(0, 0);
        Point location = new Point(Math.round(origin.x + tileX * tileWidth), Math.round(origin.y + tileY * tileHeight));
        int pictureWidth = Math.max(1, Math.round(widthInTiles * tileWidth / Prop.SCALE));
        int pictureHeight = Math.max(1, Math.round(heightInTiles * tileHeight / Prop.SCALE));
        return new Rug(location, draw(pictureWidth, pictureHeight, style), style);
    }

    public RugStyle getStyle() {
        return style;
    }

    @Override
    public boolean isOnFloor() {
        return true;
    }

    // draws the rug's picture, width x height pixels
    static BufferedImage draw(int width, int height, RugStyle style) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        if (style.isRunner()) {
            drawRunner(g, width, height, style);
        } else {
            drawRug(g, width, height, style);
        }
        g.dispose();
        return image;
    }

    private static void drawRug(Graphics2D g, int width, int height, RugStyle style) {
        // the fringe goes on the short ends
        boolean wide = width >= height;
        int x = wide ? FRINGE_LENGTH : 0;
        int y = wide ? 0 : FRINGE_LENGTH;
        int w = wide ? width - 2 * FRINGE_LENGTH : width;
        int h = wide ? height : height - 2 * FRINGE_LENGTH;

        g.setColor(RugStyle.FRINGE);
        if (wide) {
            for (int ty = y + 3; ty < y + h - 3; ty += 2) {
                g.fillRect(0, ty, FRINGE_LENGTH, 1);
                g.fillRect(width - FRINGE_LENGTH, ty, FRINGE_LENGTH, 1);
            }
        } else {
            for (int tx = x + 3; tx < x + w - 3; tx += 2) {
                g.fillRect(tx, 0, 1, FRINGE_LENGTH);
                g.fillRect(tx, height - FRINGE_LENGTH, 1, FRINGE_LENGTH);
            }
        }

        // outline, dark edge, gold band, then the field inside
        fillInset(g, style.outline, x, y, w, h, 0);
        fillInset(g, style.edge, x, y, w, h, 1);
        fillInset(g, style.gold, x, y, w, h, 3);
        fillInset(g, style.field, x, y, w, h, 5);

        int fieldX = x + 5;
        int fieldY = y + 5;
        int fieldW = w - 10;
        int fieldH = h - 10;
        if (fieldW > 0 && fieldH > 0) {
            Shape oldClip = g.getClip();
            g.clipRect(fieldX, fieldY, fieldW, fieldH);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // the diamond in the middle
            double centreX = fieldX + fieldW / 2.0;
            double centreY = fieldY + fieldH / 2.0;
            double halfW = fieldW * 0.2;
            double halfH = fieldH * 0.28;
            g.setColor(style.gold);
            g.fill(diamond(centreX, centreY, halfW, halfH));
            g.setColor(style.diamondCentre);
            g.fill(diamond(centreX, centreY, halfW * 0.6, halfH * 0.6));

            // worn, stained patches: seeded by the size, so a rug looks the same every time the room loads
            Random random = new Random(31L * width + height);
            g.setColor(new Color(0, 0, 0, 50));
            int patches = Math.max(2, fieldW * fieldH / 160);
            for (int i = 0; i < patches; i++) {
                double radiusX = 1.5 + random.nextDouble() * 4;
                double radiusY = radiusX * (0.6 + random.nextDouble() * 0.4);
                double patchX = fieldX + random.nextDouble() * fieldW;
                double patchY = fieldY + random.nextDouble() * fieldH;
                g.fill(new Ellipse2D.Double(patchX - radiusX, patchY - radiusY, radiusX * 2, radiusY * 2));
            }

            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
            g.setClip(oldClip);
        }

        // small dark studs along the gold band on the long sides
        g.setColor(style.edge);
        if (wide) {
            for (int sx = x + 8; sx < x + w - 6; sx += 10) {
                g.fillRect(sx - 1, y + 3, 3, 2);
                g.fillRect(sx, y + 2, 1, 4);
                g.fillRect(sx - 1, y + h - 5, 3, 2);
                g.fillRect(sx, y + h - 6, 1, 4);
            }
        } else {
            for (int sy = y + 8; sy < y + h - 6; sy += 10) {
                g.fillRect(x + 3, sy - 1, 2, 3);
                g.fillRect(x + 2, sy, 4, 1);
                g.fillRect(x + w - 5, sy - 1, 2, 3);
                g.fillRect(x + w - 6, sy, 4, 1);
            }
        }
    }

    private static void drawRunner(Graphics2D g, int width, int height, RugStyle style) {
        // outline and gold stripe down the long sides only, so the ends join up with whatever they run into
        boolean wide = width >= height;
        g.setColor(style.outline);
        g.fillRect(0, 0, width, height);
        g.setColor(style.gold);
        if (wide) {
            g.fillRect(0, 1, width, height - 2);
        } else {
            g.fillRect(1, 0, width - 2, height);
        }
        g.setColor(style.field);
        if (wide) {
            g.fillRect(0, 3, width, height - 6);
        } else {
            g.fillRect(3, 0, width - 6, height);
        }
    }

    private static void fillInset(Graphics2D g, Color color, int x, int y, int w, int h, int inset) {
        if (w - 2 * inset > 0 && h - 2 * inset > 0) {
            g.setColor(color);
            g.fillRect(x + inset, y + inset, w - 2 * inset, h - 2 * inset);
        }
    }

    private static Shape diamond(double centreX, double centreY, double halfWidth, double halfHeight) {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(centreX, centreY - halfHeight);
        path.lineTo(centreX + halfWidth, centreY);
        path.lineTo(centreX, centreY + halfHeight);
        path.lineTo(centreX - halfWidth, centreY);
        path.closePath();
        return path;
    }
}
