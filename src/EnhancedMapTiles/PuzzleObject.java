
package EnhancedMapTiles;

import Builders.FrameBuilder;
import Engine.Config;
import Engine.GraphicsHandler;
import Engine.ImageLoader;
import GameObject.Frame;
import GameObject.GameObject;
import GameObject.SpriteSheet;
import Level.EnhancedMapTile;
import Level.Player;
import Level.TileType;
import Puzzles.PuzzleConfig;
import Puzzles.PuzzleManager;
import Scripts.PuzzleScript;
import Utils.Point;
import java.awt.image.BufferedImage;

public class PuzzleObject extends EnhancedMapTile {
    private static final BufferedImage[] SHINY_FRAMES = ImageLoader.loadGifFrames("ShinyEffect.gif");
    private static final int SHINY_FRAME_DELAY = Math.max(20, ImageLoader.getGifFrameDelay("ShinyEffect.gif"));
    private static final int SHINY_SIZE = 96;

    private final String puzzleInstanceId;
    private int shinyFrameIndex;
    private int shinyFrameTime;

    // Existing constructor: keeps the original rock.
    public PuzzleObject(Point location) {
        super(
            location.x,
            location.y,
            new SpriteSheet(
                ImageLoader.load("Rock.png"),
                16,
                16
            ),
            TileType.NOT_PASSABLE
        );
        // a plain rock isn't tied to a puzzle, so it never sparkles
        puzzleInstanceId = null;
    }

    // Automatically chooses the sprite and interaction.
    public PuzzleObject(Point location, PuzzleConfig config) {
        super(
            location.x,
            location.y,
            createSpriteSheet(config),
            TileType.NOT_PASSABLE
        );

        puzzleInstanceId = config.getInstanceId();
        setInteractScript(new PuzzleScript(config));
    }

    @Override
    public void update(Player player) {
        super.update(player);

        if (puzzleInstanceId != null && !PuzzleManager.isCompleted(puzzleInstanceId)) {
            shinyFrameTime += 1000 / Config.TARGET_FPS;
            while (shinyFrameTime >= SHINY_FRAME_DELAY) {
                shinyFrameTime -= SHINY_FRAME_DELAY;
                shinyFrameIndex = (shinyFrameIndex + 1) % SHINY_FRAMES.length;
            }
        }
    }

    @Override
    public void drawOverlay(GraphicsHandler graphicsHandler) {
        if (puzzleInstanceId == null || PuzzleManager.isCompleted(puzzleInstanceId)) {
            return;
        }

        int x = Math.round(getCalibratedXLocation() + (getWidth() - SHINY_SIZE) / 2f);
        int y = Math.round(getCalibratedYLocation() + (getHeight() - SHINY_SIZE) / 2f);
        graphicsHandler.drawImage(SHINY_FRAMES[shinyFrameIndex], x, y, SHINY_SIZE, SHINY_SIZE);
    }


    private static SpriteSheet createSpriteSheet(PuzzleConfig config) {

        BufferedImage original = ImageLoader.loadWithAlpha(
            getSpriteName(config)
        );

        // The existing FrameBuilder scales sprites by 3.
        // A 16x16 image therefore appears as 48x48 in-game.
        int size = 16;

        // Large artwork is halved a step at a time first, so it doesn't turn muddy shrinking to 16x16 in one go.
        // (The 48x48 sprites are small enough to skip this and are drawn exactly as before.)
        while (original.getWidth() > size * 4 || original.getHeight() > size * 4) {
            original = halve(original);
        }

        BufferedImage resized = new BufferedImage(
            size,
            size,
            BufferedImage.TYPE_INT_ARGB
        );

        java.awt.Graphics2D g = resized.createGraphics();

        g.setRenderingHint(
            java.awt.RenderingHints.KEY_INTERPOLATION,
            java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR
        );

        // Preserve proportions rather than stretching sprites.
        double scale = Math.min(
            (double) size / original.getWidth(),
            (double) size / original.getHeight()
        );

        int width = Math.max(1,
            (int) Math.round(original.getWidth() * scale));

        int height = Math.max(1,
            (int) Math.round(original.getHeight() * scale));

        int x = (size - width) / 2;
        int y = (size - height) / 2;

        g.drawImage(original, x, y, width, height, null);
        g.dispose();

        return new SpriteSheet(resized, size, size);
    }

    // a copy of the image at half its size, keeping its transparency
    private static BufferedImage halve(BufferedImage image) {
        int width = Math.max(1, image.getWidth() / 2);
        int height = Math.max(1, image.getHeight() / 2);

        BufferedImage half = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = half.createGraphics();
        g.setRenderingHint(
            java.awt.RenderingHints.KEY_INTERPOLATION,
            java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR
        );
        g.drawImage(image, 0, 0, width, height, null);
        g.dispose();
        return half;
    }


    private static String getSpriteName(PuzzleConfig config) {
        switch (config.getPuzzleType()) {
            case SYMBOL_LOCK:
                return "Puzzles/SymbolLock/PuzzleLockbox.png";

            case TUNE_RADIO:
                return "Puzzles/TuneRadio/PuzzleRadio.png";

            case HAUNTED_CLOCK:
                return "Puzzles/HauntedClock/PuzzleClock.png";

            case RITUAL_SEQUENCE:
                return "Puzzles/RitualSequence/PuzzleAltar.png";

            case SPIRIT_MIRROR:
                return "Puzzles/SpiritMirror/PuzzleMirror.png";

            // the final seal reuses the lockbox until it gets its own sprite
            case CODE_LOCK:
                return "Puzzles/SymbolLock/PuzzleLockbox.png";

            case JUKEBOX_CIRCLES:
                return "Puzzles/JukeboxCircles/PuzzleJukebox.png";

            case PUPPET_DANCES:
                return "Puzzles/PuppetDances/PuzzleTheater.png";

            // placeholders: these reuse Chapter 1 sprites until they get their own
            case STAINED_GLASS:
                return "Puzzles/SpiritMirror/PuzzleMirror.png";

            case MUSIC_BOX:
                return "Puzzles/HauntedClock/PuzzleClock.png";

            case CONFESSION_BOOTH:
                return "Puzzles/SymbolLock/PuzzleLockbox.png";

            default:
                throw new IllegalArgumentException(
                    "Unsupported puzzle type: " + config.getPuzzleType()
                );
        }
    }

    @Override
    protected GameObject loadBottomLayer(SpriteSheet spriteSheet) {

        BufferedImage image = spriteSheet.getSubImage(0, 0);

        // Original 16x16 rocks use scale 3.
        // New 48x48 puzzle sprites use scale 1.
        int scale = image.getWidth() == 16 ? 3 : 1;

        Frame frame = new FrameBuilder(image)
            .withScale(scale)
            .build();

        return new GameObject(x, y, frame);
    }
}
