package Engine;

import Utils.Colors;

import java.awt.*;
import java.io.File;

/*
 * This class holds some constants like window width/height and resource folder locations
 * Tweak these as needed prior to running the application
 */
public class Config {
    public static final String GAME_TITLE = "Sleeping Hollow";
    public static final int TARGET_FPS = 60;

    // the folder that holds Resources/ and MapFiles/: the project folder when run from an IDE,
    // or the folder the executable JAR sits in (they're shipped next to it)
    public static final String GAME_DIRECTORY = findGameDirectory();
    public static final String RESOURCES_PATH = GAME_DIRECTORY + "Resources/";
    public static final String MAP_FILES_PATH = GAME_DIRECTORY + "MapFiles/";
    public static final String FONTS_PATH = RESOURCES_PATH + "Fonts/";
    public static final int GAME_WINDOW_WIDTH = 800;
    public static final int GAME_WINDOW_HEIGHT = 605;
    public static final Color TRANSPARENT_COLOR = Colors.MAGENTA;

    // POWER_SAVER does not hog CPU as much, but can potentially stutter/lag on lower end computers if they cannot handle reaching the target FPS
    // MAX_PERFORMANCE will have the game do whatever it takes to reach the target FPS, even if that means hogging the CPU
    public static final GameLoopType GAME_LOOP_TYPE = GameLoopType.POWER_SAVER;

    // prevents Config from being instantiated
    private Config() { }

    // The working directory is used when it has the Resources folder (running from an IDE, or `java -jar` from the
    // game's folder). Otherwise, e.g. double-clicking the JAR on a Mac where the working directory is the home folder,
    // the game looks next to the JAR (or the compiled classes) and a few folders above it.
    private static String findGameDirectory() {
        if (new File("Resources").isDirectory()) {
            return "";
        }
        try {
            File location = new File(Config.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            File folder = location.isDirectory() ? location : location.getParentFile();
            for (int i = 0; i < 4 && folder != null; i++, folder = folder.getParentFile()) {
                if (new File(folder, "Resources").isDirectory()) {
                    return folder.getAbsolutePath() + File.separator;
                }
            }
        } catch (Exception e) {
            // fall through to the working directory
        }
        return "";
    }
}
