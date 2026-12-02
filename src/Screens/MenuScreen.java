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

// This is the class for the main menu screen
public class MenuScreen extends Screen {
    protected ScreenCoordinator screenCoordinator;
    protected int currentMenuItemHovered = 0; // current menu item being "hovered" over
    protected int menuItemSelected = -1;
    protected SpriteFont playGame;
    protected SpriteFont settings;
    protected SpriteFont credits;
    protected Map background;
    protected int keyPressTimer;
    protected int pointerLocationX, pointerLocationY;
    protected KeyLocker keyLocker = new KeyLocker(); 
    protected BufferedImage menuImage;
    protected MusicPlayer music;

    public MenuScreen(ScreenCoordinator screenCoordinator) {
        this.screenCoordinator = screenCoordinator;
    }

    @Override
    public void initialize() {
        menuImage = ImageLoader.loadWithAlpha("TitleScreenImage.png");
        try {
            Font secretSolver = Font.createFont(Font.TRUETYPE_FONT, new FileInputStream(new File(Config.FONTS_PATH + "secret_solver.ttf"))).deriveFont(50f);
            GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
            ge.registerFont(secretSolver);
            playGame = new SpriteFont("PLAY GAME", 200, 123, secretSolver, new Color(49, 207, 240));
            settings = new SpriteFont("SETTINGS", 200, 223, secretSolver, new Color(49, 207, 240));
            credits = new SpriteFont("CREDITS", 200, 323, secretSolver, new Color(49, 207, 240));
        } catch (IOException | FontFormatException | NullPointerException e) {
            System.out.println("ERROR: TEXT FILE NOT FOUND");
        }
        
        playGame.setOutlineColor(Color.black);
        playGame.setOutlineThickness(3);

        settings.setOutlineColor(Color.black);
        settings.setOutlineThickness(3);
        
        credits.setOutlineColor(Color.black);
        credits.setOutlineThickness(3);
        
        background = new TitleScreenMap();
        background.setAdjustCamera(false);
        keyPressTimer = 0;
        menuItemSelected = -1;
        keyLocker.lockKey(Key.SPACE);
        keyLocker.lockKey(Key.ENTER);
        //keyLocker.lockKey(Key.ESC);

        // Play music here
        MusicManager.play(Config.RESOURCES_PATH + "Audios/Music/BackgroundHorror.wav", 0.6f, true);
    }

    public void update() {
        // update background map (to play tile animations)
        background.update(null);

        // if down or up is pressed, change menu item "hovered" over (blue square in front of text will move along with currentMenuItemHovered changing)
        if (Keyboard.isKeyDown(Key.DOWN) && keyPressTimer == 0) {
            keyPressTimer = 14;
            currentMenuItemHovered++;
        } else if (Keyboard.isKeyDown(Key.UP) && keyPressTimer == 0) {
            keyPressTimer = 14;
            currentMenuItemHovered--;
        } else {
            if (keyPressTimer > 0) {
                keyPressTimer--;
            }
        }

        // if down is pressed on last menu item or up is pressed on first menu item, "loop" the selection back around to the beginning/end
        if (currentMenuItemHovered > 2) {
            currentMenuItemHovered = 0;
        } else if (currentMenuItemHovered < 0) {
            currentMenuItemHovered = 2;
        }

        // sets location for blue square in front of text (pointerLocation) and also sets color of spritefont text based on which menu item is being hovered
        // Original coler values
        if (currentMenuItemHovered == 0) {
            playGame.setColor(new Color(255, 0, 0));
            settings.setColor(new Color(255, 255, 255));
            credits.setColor(new Color(255, 255, 255));
            pointerLocationX = 170;
            pointerLocationY = 130;
        } else if (currentMenuItemHovered == 1) {
            playGame.setColor(new Color(255, 255, 255));
            settings.setColor(new Color(255, 0, 0));
            credits.setColor(new Color(255, 255, 255));
            pointerLocationX = 170;
            pointerLocationY = 230;
        } else if (currentMenuItemHovered == 2) {
            playGame.setColor(new Color(255, 255, 255));
            settings.setColor(new Color(255, 255, 255));
            credits.setColor(new Color(255, 0, 0));
            pointerLocationX = 170;
            pointerLocationY = 330;
        }

        // if space is pressed on menu item, change to appropriate screen based on which menu item was chosen
        if (Keyboard.isKeyUp(Key.SPACE)) {
            keyLocker.unlockKey(Key.SPACE);
        }
        if (Keyboard.isKeyUp(Key.ENTER)) {
            keyLocker.unlockKey(Key.ENTER);
        }
        if ((!keyLocker.isKeyLocked(Key.SPACE) && Keyboard.isKeyDown(Key.SPACE)) || (!keyLocker.isKeyLocked(Key.ENTER) && Keyboard.isKeyDown(Key.ENTER))) {
            menuItemSelected = currentMenuItemHovered;
            if (menuItemSelected == 0) {
                MusicManager.stop();
                screenCoordinator.setGameState(GameState.LEVEL);
            } else if (menuItemSelected == 1) {
                screenCoordinator.setGameState(GameState.SETTINGS);
            } else if (menuItemSelected == 2) {
                screenCoordinator.setGameState(GameState.CREDITS);
            }
        }
    }

    @Override
    public void draw(GraphicsHandler graphicsHandler) {

        // Draw background map.
        background.draw(graphicsHandler);

        // Draw menu image without distorting it.
        if (menuImage != null) {

            int screenWidth = 800;
            int screenHeight = 605;

            double scale = Math.max(
                (double) screenWidth / menuImage.getWidth(),
                (double) screenHeight / menuImage.getHeight()
            );

            int scaledWidth = (int) (menuImage.getWidth() * scale);
            int scaledHeight = (int) (menuImage.getHeight() * scale);

            // Center image and crop excess.
            int x = (screenWidth - scaledWidth) / 2;
            int y = (screenHeight - scaledHeight) / 2;

            graphicsHandler.drawImage(
                menuImage,
                x, y,
                scaledWidth, scaledHeight
            );
        }

        // Draw menu options.
        playGame.draw(graphicsHandler);
        settings.draw(graphicsHandler);
        credits.draw(graphicsHandler);

        // Draw selection pointer.
        graphicsHandler.drawFilledRectangleWithBorder(
            pointerLocationX,
            pointerLocationY,
            20,
            20,
            new Color(255, 0, 0),
            Color.black,
            2
        );
    }
}
