package GameObject;

//In order to display the book as a GIF I need to cycle through the frames.

import Engine.Config;
import Engine.GraphicsHandler;
import Engine.Key;
import Engine.KeyLocker;
import Engine.Keyboard;
import Engine.SoundPlayer;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;



public class Book {
    private BufferedImage image;
    private boolean isActive = false;
    private Key interactKey = Key.C; // key to open/close the journal (what the intro and the help page tell the player)
    private Key interactKey2 = Key.TAB; // a second key that also opens/closes it
    private Key closeKey = Key.ESC; // key to close the book
    private KeyLocker keyLocker = new KeyLocker();

    //Frame stuff
    // every room has its own Book, so the frames are decoded once and shared (decoding them took most of the time a door took)
    private static List<BufferedImage> sharedFrames;
    private List<BufferedImage> frames;
    private int currentFrame = 0;
    private int frameTimer = 0;
    private int framesPerImage = 12; // lower = faster animation, higher = slower
    private static final int FRAME_COUNT = 7;
    //For reusing same photos, saving resources.
    private List<Integer> playOrder = new ArrayList<>(); 
    private int playOrderIndex = 0;



    public Book() {
        if (sharedFrames == null) {
            sharedFrames = new ArrayList<>();
            loadFrames(sharedFrames, Config.RESOURCES_PATH + "BookFramesPNG/Intensity", FRAME_COUNT);
        }
        frames = sharedFrames;
        buildPingPongOrder();
    }

    // Goes through images 1,2,3,4,5,6,7,6,5,4,3,2,1 for animation
    private void buildPingPongOrder() {
        playOrder.clear();
        for (int i = 0; i < frames.size(); i++) {
            playOrder.add(i);
        }
        for (int i = frames.size() - 2; i > 0; i--) {
            playOrder.add(i);
        }
    }

    private static void loadFrames(List<BufferedImage> frames, String basePath, int frameCount) {
        for (int i = 1; i <= frameCount; i++) {
            File file = new File(basePath + i + ".png");
            try {
                BufferedImage frame = ImageIO.read(file);
                if (frame == null) {
                    System.err.println("Unreadable image: " + file.getPath());
                    continue;
                }
                frames.add(frame);
            } catch (IOException e) {
                System.err.println("Could not load frame: " + file.getPath());
                e.printStackTrace();
            }
        }
    }


    // canToggle is false while something else (like a puzzle) is on screen, so the journal can't open on top of it
    public void update(boolean canToggle) {
        if ((canToggle && Keyboard.isKeyDown(interactKey) && !keyLocker.isKeyLocked(interactKey))) {
            keyLocker.lockKey(interactKey);
            isActive = !isActive; // toggle open/closed
            SoundPlayer.play("bookOpening.wav");
        }
        else if (Keyboard.isKeyUp(interactKey)) {
            keyLocker.unlockKey(interactKey);
        }

        if (canToggle && Keyboard.isKeyDown(interactKey2) && !keyLocker.isKeyLocked(interactKey2)) {
            keyLocker.lockKey(interactKey2);
            isActive = !isActive; // toggle open/closed
            SoundPlayer.play("bookOpening.wav");
        }
        else if (Keyboard.isKeyUp(interactKey2)) {
            keyLocker.unlockKey(interactKey2);
        }

        if (canToggle && Keyboard.isKeyDown(closeKey) && !keyLocker.isKeyLocked(closeKey)) {
            keyLocker.lockKey(closeKey);
            isActive = false; // close the book
            SoundPlayer.play("bookOpening.wav");
        }
        else if (Keyboard.isKeyUp(closeKey)) {
            keyLocker.unlockKey(closeKey);
        }

        if (isActive && !playOrder.isEmpty()) {
            frameTimer++;
            if (frameTimer >= framesPerImage) {
                frameTimer = 0;
                playOrderIndex = (playOrderIndex + 1) % playOrder.size();
            }
        }

    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }

    public BufferedImage getImage() { //Used in the draw method to know which frame to display.
        if (frames.isEmpty() || playOrder.isEmpty()) {
            return null;
        }
        return frames.get(playOrder.get(playOrderIndex));
    }

    public void draw(GraphicsHandler graphicsHandler){
        if (isActive && !frames.isEmpty() && !playOrder.isEmpty()) {
            BufferedImage current = frames.get(playOrder.get(playOrderIndex));
            graphicsHandler.drawImage(current, -155, 50, 1100, 480); // Draws one frame at a time.
        }
    }


}
