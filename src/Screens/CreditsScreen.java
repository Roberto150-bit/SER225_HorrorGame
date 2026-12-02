package Screens;

import Engine.*;
import Game.GameState;
import Game.ScreenCoordinator;
import Level.Map;
import Maps.TitleScreenMap;
import SpriteFont.SpriteFont;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;

// This class is for the credits screen
public class CreditsScreen extends Screen {
    // the team, then the story credit
    private static final String DEVELOPERS = "Griffin  -  Hernest  -  Lauren  -  Roberto";
    private static final String STORY_WRITERS = "Paul  -  Griffin";

    // CC-BY-4.0 requires crediting the 3D models used in the jumpscares: a title line, then its author and source
    private static final String[][] MODEL_CREDITS = {
        {"\"Specimen 11 Rig\" by NO DONT EAT ME CASEOH (Ferris wheel)",
            "sketchfab.com/3d-models/specimen-11-rig-d4543214b37e4c6e9ef5526844c377de"},
        {"\"tall figure in dark\" by nano nova",
            "sketchfab.com/3d-models/tall-figure-in-dark-93cee5d144e14e5babbdafd5dcf0a411"},
        {"\"Slasher (The LAST thing you'd SEE.)\" by The WarVet",
            "sketchfab.com/3d-models/slasher-the-last-thing-youd-see-31cb3c3865234ecf9f8e1bf28ca227ab"},
        {"\"Wendigo - inspired by Until Dawn\" by marc3_C",
            "sketchfab.com/3d-models/wendigo-inspired-by-until-dawn-d46093a707a24444af1ed7d10aa7198f"},
        {"\"Black Demon\" by simonemaccari",
            "sketchfab.com/3d-models/black-demon-46e2b97deeb7471696c66274eea7e824"},
    };

    private static final int SCREEN_WIDTH = 800;
    // the dark panel behind the model credits, so the small text stays readable over the art
    private static final int PANEL_TOP = 262;
    private static final int PANEL_BOTTOM = 522;

    protected ScreenCoordinator screenCoordinator;
    protected Map background;
    protected KeyLocker keyLocker = new KeyLocker();
    protected final ArrayList<SpriteFont> lines = new ArrayList<>();
    protected BufferedImage menuImage;
    // only used to measure text, so each line can be centred
    private final Graphics2D measure = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();

    public CreditsScreen(ScreenCoordinator screenCoordinator) {
        this.screenCoordinator = screenCoordinator;
    }

    @Override
    public void initialize() {
        // setup graphics on screen (background map, spritefont text)
        menuImage = ImageLoader.loadWithAlpha("TitleScreenImage.png");
        background = new TitleScreenMap();
        background.setAdjustCamera(false);
        lines.clear();

        Font title;
        try {
            Font secretSolver = Font.createFont(Font.TRUETYPE_FONT, new FileInputStream(new File(Config.FONTS_PATH + "secret_solver.ttf")));
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(secretSolver);
            title = secretSolver;
        } catch (IOException | FontFormatException e) {
            System.out.println("ERROR: CREDITS FONT FILE NOT FOUND");
            title = new Font("Serif", Font.BOLD, 1);
        }
        Font heading = title.deriveFont(50f);
        Font subheading = title.deriveFont(34f);
        Font names = new Font("Serif", Font.BOLD, 26);
        Font modelTitle = new Font("Arial", Font.BOLD, 13);
        Font modelSource = new Font("Arial", Font.PLAIN, 12);

        addCentered("Credits", heading, 12, Color.white);
        addCentered("Developed by", subheading, 72, Color.white);
        addCentered(DEVELOPERS, names, 112, Color.white);
        addCentered("Story by", subheading, 160, Color.white);
        addCentered(STORY_WRITERS, names, 200, Color.white);

        addCentered("3D models used in the jumpscares (licensed under CC-BY-4.0)", new Font("Arial", Font.BOLD, 15), PANEL_TOP + 10, new Color(230, 200, 140));
        int y = PANEL_TOP + 40;
        for (String[] credit : MODEL_CREDITS) {
            addCentered(credit[0], modelTitle, y, Color.white);
            addCentered(credit[1], modelSource, y + 17, Color.lightGray);
            y += 44;
        }

        addCentered("Press [ESC] to return to the menu", title.deriveFont(36f), 535, Color.white);
        keyLocker.lockKey(Key.SPACE);
    }

    private void addCentered(String text, Font font, int y, Color color) {
        int width = measure.getFontMetrics(font).stringWidth(text);
        lines.add(new SpriteFont(text, (SCREEN_WIDTH - width) / 2f, y, font, color));
    }

    public void update() {
        background.update(null);

        if (Keyboard.isKeyUp(Key.SPACE)) {
            keyLocker.unlockKey(Key.SPACE);
        }

        // if ESC is pressed, go back to main menu
        if (!keyLocker.isKeyLocked(Key.ESC) && Keyboard.isKeyDown(Key.ESC)) {
            screenCoordinator.setGameState(GameState.MENU);
        }
    }

    public void draw(GraphicsHandler graphicsHandler) {
        background.draw(graphicsHandler);
        graphicsHandler.drawImage(menuImage, 0, 0, 800, 1000);
        graphicsHandler.drawFilledRectangle(40, PANEL_TOP, SCREEN_WIDTH - 80, PANEL_BOTTOM - PANEL_TOP, new Color(0, 0, 0, 170));
        for (SpriteFont line : lines) {
            line.draw(graphicsHandler);
        }
    }
}
