package MapEditor;

import Engine.Config;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

// Turns a picture of a whole room (e.g. a PNG exported from deepnight's RPG Map editor, https://deepnight.net/tools/rpg-map/)
// into the two files a RoomTileset map uses:
//   Resources/<tileset image>  the picture shrunk to 32x32 px per tile, with a 1px magenta line between tiles
//                              (the tileset skips those lines, and magenta is the game's transparent colour anyway)
//   MapFiles/<map file>        the map file, numbering the tiles in order
// Crop the export to the outside edge of the room's walls first, so the picture is exactly <columns> x <rows> tiles.
// Run it from the project folder (the one with Resources/ and MapFiles/ in it), using the classes VS Code builds into bin/:
//   java -cp bin MapEditor.RoomImageImporter <exported.png> <columns> <rows> <tileset image> <map file>
// e.g.
//   java -cp bin MapEditor.RoomImageImporter den_export.png 11 9 HouseDenTileset.png HouseDenMap.txt
// The room's tileset layout (see Tilesets/RoomTileset.java) has to be the same size, and says which tiles are solid.
public class RoomImageImporter {
    private static final int TILE_SIZE = 32;
    private static final int GRID_COLOR = 0xFF00FF;
    // a pixel of the room that happens to be pure magenta would turn invisible in the game, so it's nudged to this
    private static final int ALMOST_MAGENTA = 0xFE00FE;

    public static void main(String[] args) throws IOException {
        if (args.length != 5) {
            System.out.println("usage: java -cp bin MapEditor.RoomImageImporter <exported.png> <columns> <rows> <tileset image> <map file>");
            System.out.println("  e.g. java -cp bin MapEditor.RoomImageImporter den_export.png 11 9 HouseDenTileset.png HouseDenMap.txt");
            System.exit(1);
        }
        BufferedImage export = ImageIO.read(new File(args[0]));
        if (export == null) {
            throw new IOException("Can't read " + args[0] + " as an image");
        }
        int columns = Integer.parseInt(args[1]);
        int rows = Integer.parseInt(args[2]);

        BufferedImage room = resize(export, columns * TILE_SIZE, rows * TILE_SIZE);
        File imageFile = new File(Config.RESOURCES_PATH + args[3]);
        ImageIO.write(addGridLines(room, columns, rows), "png", imageFile);
        File mapFile = new File(Config.MAP_FILES_PATH + args[4]);
        writeMapFile(mapFile, columns, rows);

        System.out.printf("%s is %dx%d px, shrunk to %dx%d tiles%n", args[0], export.getWidth(), export.getHeight(), columns, rows);
        System.out.println("wrote " + imageFile.getPath());
        System.out.println("wrote " + mapFile.getPath());
        double exportRatio = (double) export.getWidth() / export.getHeight();
        double roomRatio = (double) columns / rows;
        if (Math.abs(exportRatio - roomRatio) / roomRatio > 0.05) {
            System.out.println("warning: the export's shape doesn't match " + columns + "x" + rows
                    + " tiles, so the room will look stretched -- check the crop and the tile counts");
        }
    }

    // halves the picture until it's close to the target size and then does the last step, which keeps
    // a big export's detail smooth instead of dropping most of its pixels in one jump
    private static BufferedImage resize(BufferedImage image, int width, int height) {
        BufferedImage current = image;
        do {
            int nextWidth = Math.max(width, current.getWidth() / 2);
            int nextHeight = Math.max(height, current.getHeight() / 2);
            if (current.getWidth() < width) {
                nextWidth = width;
            }
            if (current.getHeight() < height) {
                nextHeight = height;
            }
            BufferedImage next = new BufferedImage(nextWidth, nextHeight, BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = next.createGraphics();
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.drawImage(current, 0, 0, nextWidth, nextHeight, null);
            graphics.dispose();
            current = next;
        } while (current.getWidth() != width || current.getHeight() != height);
        return current;
    }

    // spreads the tiles apart by 1px, the layout every tileset picture in the game uses
    private static BufferedImage addGridLines(BufferedImage room, int columns, int rows) {
        int step = TILE_SIZE + 1;
        BufferedImage result = new BufferedImage(columns * step - 1, rows * step - 1, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < result.getHeight(); y++) {
            for (int x = 0; x < result.getWidth(); x++) {
                result.setRGB(x, y, GRID_COLOR);
            }
        }
        for (int y = 0; y < room.getHeight(); y++) {
            for (int x = 0; x < room.getWidth(); x++) {
                int rgb = room.getRGB(x, y) & 0xFFFFFF;
                if (rgb == GRID_COLOR) {
                    rgb = ALMOST_MAGENTA;
                }
                result.setRGB(x + x / TILE_SIZE, y + y / TILE_SIZE, rgb);
            }
        }
        return result;
    }

    // "<columns> <rows>" then the tile numbers row by row, like the other map files
    private static void writeMapFile(File file, int columns, int rows) throws IOException {
        StringBuilder text = new StringBuilder(columns + " " + rows + "\n");
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < columns; col++) {
                text.append(row * columns + col);
                text.append(col == columns - 1 ? "\n" : " ");
            }
        }
        try (FileWriter writer = new FileWriter(file)) {
            writer.write(text.toString());
        }
    }
}
