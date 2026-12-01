package Puzzles;

import Engine.Config;
import Engine.GraphicsHandler;
import Engine.ImageLoader;
import Engine.Jumpscare;
import Engine.SoundPlayer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Random;

// The Shattered Stained Glass: a church window of the crucifix -- the same crucifix Grace carries -- lies in pieces.
// The player puts the panes back: pick a pane up from the tray, set it into the window, and (on medium and hard)
// turn it the right way up with ROTATE. SET THE GLASS checks the window: panes that are right lock into the lead
// and glow, and a wrong window cracks the frame. Moving and turning panes never costs anything, and setting the
// glass with empty spots isn't counted either. When the frame has cracked too many times the window shatters,
// a silhouette is waiting behind it (the WINDOW jumpscare), and it stays broken until it's closed and opened again.
// EASY: 6 panes (3x2), no turning, every spot shows the outline of its pane, 2 cracks allowed.
// MEDIUM: 9 panes (3x3), panes must be turned, the corner spots show their outlines, 3 cracks.
// HARD: 12 panes (4x3), panes must be turned, no outlines, 4 cracks.
// The "?" plaque opens the help page (instructions, a picture of the finished window and a hint).
public class StainedGlassMinigame implements PuzzleMinigame {

    public static final int IN_TRAY = -1;
    public static final int NONE = -1;

    private static final int CELL = 50;          // a pane in the window
    private static final int TRAY_CELL = 40;     // a pane in the tray
    private static final int TRAY_GAP = 6;
    private static final int MESSAGE_FRAMES = 100;
    private static final int FLASH_FRAMES = 45;
    private static final int SHATTER_FRAMES = 50;

    // sounds (in Resources/Audios); placeholders until the window's own sounds are added
    private static final String PLACE_SOUND = "NotePickupEffect.wav";
    private static final String CRACK_SOUND = "ghostAttackSound.wav";
    private static final String SHATTER_SOUND = "DefensiveItemUse.wav";

    // the final artwork for the window, if it's been added: one image, cropped to the window's shape and cut into panes
    private static final String WINDOW_IMAGE = "Puzzles/StainedGlass/stained_glass_window.png";

    // the panel PuzzleUI opens the puzzle in (500x350 at 150, 100)
    private static final int PANEL_X = 150;
    private static final int PANEL_Y = 100;
    private static final int PANEL_W = 500;
    private static final int PANEL_H = 350;
    private static final int CENTER_X = 400;

    // the window (left) and the tray of loose panes (right)
    private static final int WINDOW_CENTER_X = 285;
    private static final int WINDOW_CENTER_Y = 258;
    private static final int TRAY_LEFT = 420;
    private static final int TRAY_TOP = 184;

    // buttons, bottom right
    private static final int ROTATE_X = 440;
    private static final int ROTATE_Y = 382;
    private static final int ROTATE_W = 86;
    private static final int ROTATE_H = 36;
    private static final int SET_X = 536;
    private static final int SET_Y = 382;
    private static final int SET_W = 100;
    private static final int SET_H = 36;

    // the "?" plaque: the same click area and look as the other puzzles' hint plaques
    private static final int HINT_X = 110;
    private static final int HINT_Y = 365;
    private static final int HINT_WIDTH = 121;
    private static final int HINT_HEIGHT = 80;
    private static final int PLAQUE_X = 162;
    private static final int PLAQUE_Y = 378;

    private static final int HELP_X = 172;
    private static final int HELP_Y = 160;
    private static final int HELP_W = 456;
    private static final int HELP_H = 212;

    private static final Color BACKGROUND = new Color(35, 30, 35);
    private static final Color BORDER = new Color(165, 135, 90);
    private static final Color GOLD = new Color(215, 177, 108);
    private static final Color DARK = new Color(38, 26, 35);
    private static final Color INNER = new Color(76, 48, 54);
    private static final Color LIGHT = new Color(245, 221, 175);
    private static final Color WRONG = new Color(200, 50, 50);
    private static final Color LEAD = new Color(22, 18, 20);
    private static final Color STONE = new Color(92, 80, 78);

    private enum State { PLAYING, SHATTERING, SHATTERED }

    private final PuzzleDifficulty difficulty;
    private final Random random;
    private final int columns;
    private final int rows;
    private final boolean rotation;
    private final int maxCracks;

    private final int paneCount;
    private final int[] placement;   // where each pane is: a window spot, or IN_TRAY (pane p belongs in spot p)
    private final int[] turns;       // how many quarter turns each pane is off (0 = upright)
    private final int[] trayOrder;   // which tray slot each pane goes back to
    private final boolean[] locked;  // panes already set correctly
    private final boolean[] flashing;
    private BufferedImage window;    // the finished window
    private BufferedImage[] panes;

    private State state;
    private int stateFrame;
    private int animationFrame;
    private int heldPane;
    private int cracksLeft;
    private boolean hintVisible;
    private boolean solved;
    private String message;
    private Color messageColor;
    private int messageTimer;
    private int flashTimer;
    private double[][] shards;       // the shattering: x, y, x speed, y speed, spin per pane

    public StainedGlassMinigame(PuzzleConfig config) {
        this(config, new Random());
    }

    StainedGlassMinigame(PuzzleConfig config, Random random) {
        this.difficulty = config.getDifficulty();
        this.random = random;
        switch (difficulty) {
            case EASY:
                columns = 3; rows = 2; rotation = false; maxCracks = 2;
                break;
            case MEDIUM:
                columns = 3; rows = 3; rotation = true; maxCracks = 3;
                break;
            case HARD:
                columns = 4; rows = 3; rotation = true; maxCracks = 4;
                break;
            default:
                throw new IllegalArgumentException("Unknown difficulty");
        }
        paneCount = columns * rows;
        placement = new int[paneCount];
        turns = new int[paneCount];
        trayOrder = new int[paneCount];
        locked = new boolean[paneCount];
        flashing = new boolean[paneCount];
        buildWindow();
        reset();
    }

    // ---------------------------------------------------------------- the window picture

    private void buildWindow() {
        int width = columns * CELL;
        int height = rows * CELL;
        window = null;
        if (new File(Config.RESOURCES_PATH + WINDOW_IMAGE).exists()) {
            window = cropToWindow(ImageLoader.loadWithAlpha(WINDOW_IMAGE), width, height);
        }
        if (window == null) {
            window = drawPlaceholderWindow(width, height);
        }
        panes = new BufferedImage[paneCount];
        for (int p = 0; p < paneCount; p++) {
            panes[p] = window.getSubimage((p % columns) * CELL, (p / columns) * CELL, CELL, CELL);
        }
    }

    // the middle of the artwork, cut to this window's shape and size
    private static BufferedImage cropToWindow(BufferedImage art, int width, int height) {
        double scale = Math.max(width / (double) art.getWidth(), height / (double) art.getHeight());
        int drawW = (int) Math.ceil(art.getWidth() * scale);
        int drawH = (int) Math.ceil(art.getHeight() * scale);
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(art, (width - drawW) / 2, (height - drawH) / 2, drawW, drawH, null);
        g.dispose();
        return out;
    }

    // placeholder glass: diamond quarries, a gold halo and the crucifix, a little different in every corner
    // so each pane can be told apart (and told which way up it goes)
    private static BufferedImage drawPlaceholderWindow(int width, int height) {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g.setPaint(new GradientPaint(0, 0, new Color(40, 70, 150), 0, height, new Color(90, 30, 90)));
        g.fillRect(0, 0, width, height);

        // quarries
        int q = 22;
        for (int y = -q; y < height + q; y += q) {
            for (int x = -q; x < width + q; x += q) {
                int shade = ((x / q + y / q) & 1) == 0 ? 25 : -15;
                g.setColor(new Color(clamp(60 + shade + x * 40 / width), clamp(60 + shade), clamp(150 + shade - y * 30 / height), 150));
                g.fillPolygon(new int[] {x, x + q / 2, x + q, x + q / 2}, new int[] {y + q / 2, y, y + q / 2, y + q}, 4);
            }
        }

        // rays from the top-left, a rose bottom-right, a dove top-right: every corner looks different
        g.setColor(new Color(255, 230, 150, 70));
        for (int i = 0; i < 6; i++) {
            g.fillPolygon(new int[] {0, width * (i + 1) / 6, width * (i + 1) / 6 + 12}, new int[] {0, height, height}, 3);
        }
        g.setColor(new Color(170, 20, 35));
        g.fillOval(width - 42, height - 40, 26, 26);
        g.setColor(new Color(40, 120, 50));
        g.fillRect(width - 31, height - 16, 4, 16);
        g.setColor(new Color(240, 240, 235));
        g.fillOval(width - 50, 12, 26, 13);
        g.fillPolygon(new int[] {width - 40, width - 30, width - 22}, new int[] {16, 2, 16}, 3);

        // the halo and the crucifix
        int cx = width / 2;
        int cy = height / 2 - 4;
        int halo = Math.min(width, height) / 2 - 6;
        g.setColor(new Color(240, 200, 90, 200));
        g.setStroke(new BasicStroke(6f));
        g.drawOval(cx - halo, cy - halo, halo * 2, halo * 2);
        int armW = 12;
        g.setColor(new Color(225, 175, 70));
        g.fillRect(cx - armW / 2, cy - halo + 4, armW, halo * 2 + 8);
        g.fillRect(cx - halo * 2 / 3, cy - halo / 2 - armW / 2, halo * 4 / 3, armW);
        g.setColor(new Color(120, 20, 25));
        g.fillOval(cx - 4, cy - halo / 2 - 4, 8, 8);

        // lead lines between the colours
        g.setColor(LEAD);
        g.setStroke(new BasicStroke(1.5f));
        for (int x = 0; x < width; x += q) {
            g.drawLine(x, 0, x + height, height);
        }
        g.dispose();
        return img;
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }

    // ---------------------------------------------------------------- the player's moves

    // sets a pane into a window spot (or back into the tray); a pane already in that spot goes to where this one was
    public void placePane(int pane, int spot) {
        if (state != State.PLAYING || solved || pane < 0 || pane >= paneCount || locked[pane]
                || spot < IN_TRAY || spot >= paneCount) {
            return;
        }
        int from = placement[pane];
        if (spot != IN_TRAY) {
            int occupant = getPaneAt(spot);
            if (occupant != NONE) {
                if (locked[occupant]) {
                    return; // a pane set correctly can't be pushed out
                }
                placement[occupant] = from;
            }
        }
        placement[pane] = spot;
        flashTimer = 0;
    }

    // turns a pane a quarter turn clockwise
    public void rotatePane(int pane) {
        if (state != State.PLAYING || solved || !rotation || pane < 0 || pane >= paneCount || locked[pane]) {
            return;
        }
        turns[pane] = (turns[pane] + 1) % 4;
    }

    // SET THE GLASS
    public void setGlass() {
        if (state != State.PLAYING || solved) {
            return;
        }
        for (int p = 0; p < paneCount; p++) {
            if (placement[p] == IN_TRAY) {
                showMessage("Every pane must be in the window.", LIGHT);
                return;
            }
        }

        heldPane = NONE;
        int wrong = 0;
        for (int p = 0; p < paneCount; p++) {
            boolean right = isPaneCorrect(p);
            if (right) {
                locked[p] = true;
            } else {
                wrong++;
            }
            flashing[p] = !right;
        }

        if (wrong == 0) {
            solved = true;
            showMessage("The light comes through whole again.", GOLD);
            return;
        }

        cracksLeft--;
        SoundPlayer.play(CRACK_SOUND);
        if (cracksLeft <= 0) {
            cracksLeft = 0;
            startShatter();
            return;
        }

        flashTimer = FLASH_FRAMES;
        if (difficulty == PuzzleDifficulty.EASY) {
            // the wrong panes fall back into the tray
            for (int p = 0; p < paneCount; p++) {
                if (flashing[p]) {
                    placement[p] = IN_TRAY;
                    turns[p] = 0;
                }
            }
            showMessage("The frame cracks. The wrong panes fall out.", WRONG);
        } else if (difficulty == PuzzleDifficulty.MEDIUM) {
            showMessage("The frame cracks. " + wrong + (wrong == 1 ? " pane is" : " panes are") + " wrong.", WRONG);
        } else {
            showMessage("The frame cracks.", WRONG);
        }
    }

    public boolean isPaneCorrect(int pane) {
        return placement[pane] == pane && turns[pane] == 0;
    }

    private void startShatter() {
        state = State.SHATTERING;
        stateFrame = 0;
        hintVisible = false;
        heldPane = NONE;
        messageTimer = 0;
        SoundPlayer.play(SHATTER_SOUND);
        shards = new double[paneCount][];
        for (int p = 0; p < paneCount; p++) {
            int[] pos = getPaneScreenPosition(p);
            double angle = Math.atan2(pos[1] - WINDOW_CENTER_Y, pos[0] - WINDOW_CENTER_X + 0.01);
            double speed = 2 + random.nextDouble() * 3;
            shards[p] = new double[] {pos[0], pos[1], Math.cos(angle) * speed, Math.sin(angle) * speed - 2,
                    (random.nextDouble() - 0.5) * 0.3, 0};
        }
    }

    private void showMessage(String text, Color color) {
        message = text;
        messageColor = color;
        messageTimer = MESSAGE_FRAMES;
    }

    private int getPaneAt(int spot) {
        for (int p = 0; p < paneCount; p++) {
            if (placement[p] == spot) {
                return p;
            }
        }
        return NONE;
    }

    // ---------------------------------------------------------------- PuzzleMinigame

    @Override
    public void update() {
        if (hintVisible) {
            return; // the help page pauses the window's animations
        }
        animationFrame++;
        if (messageTimer > 0) {
            messageTimer--;
        }
        if (flashTimer > 0) {
            flashTimer--;
        }
        if (state == State.SHATTERING) {
            stateFrame++;
            for (double[] s : shards) {
                s[0] += s[2];
                s[1] += s[3];
                s[3] += 0.35;
                s[5] += s[4];
            }
            if (stateFrame >= SHATTER_FRAMES) {
                state = State.SHATTERED;
                Jumpscare.play(Jumpscare.Type.WINDOW);
            }
        }
    }

    @Override
    public void onClick(int mouseX, int mouseY) {
        if (solved || state != State.PLAYING) {
            return;
        }
        if (isHintClick(mouseX, mouseY)) {
            hintVisible = !hintVisible;
            return;
        }
        if (hintVisible) {
            return;
        }

        if (isInside(mouseX, mouseY, SET_X, SET_Y, SET_W, SET_H)) {
            setGlass();
            return;
        }
        if (rotation && isInside(mouseX, mouseY, ROTATE_X, ROTATE_Y, ROTATE_W, ROTATE_H)) {
            if (heldPane == NONE) {
                showMessage("Pick up a pane first, then turn it.", LIGHT);
            } else {
                rotatePane(heldPane);
            }
            return;
        }

        // a spot in the window
        for (int spot = 0; spot < paneCount; spot++) {
            if (isInside(mouseX, mouseY, getSpotX(spot), getSpotY(spot), CELL, CELL)) {
                clickSpot(spot);
                return;
            }
        }

        // a pane in the tray (or the tray itself, to put a held pane back)
        for (int p = 0; p < paneCount; p++) {
            if (isInside(mouseX, mouseY, getTrayX(p), getTrayY(p), TRAY_CELL, TRAY_CELL)) {
                int paneHere = getTrayPaneInSlot(p);
                if (heldPane != NONE && placement[heldPane] != IN_TRAY) {
                    placePane(heldPane, IN_TRAY);
                    heldPane = NONE;
                } else if (paneHere != NONE) {
                    heldPane = heldPane == paneHere ? NONE : paneHere;
                }
                return;
            }
        }
    }

    private void clickSpot(int spot) {
        int occupant = getPaneAt(spot);
        if (heldPane == NONE) {
            if (occupant != NONE && !locked[occupant]) {
                heldPane = occupant;
            }
            return;
        }
        if (occupant == heldPane) {
            heldPane = NONE;
            return;
        }
        if (occupant != NONE && locked[occupant]) {
            showMessage("That pane is already set.", LIGHT);
            return;
        }
        placePane(heldPane, spot);
        SoundPlayer.play(PLACE_SOUND);
        heldPane = NONE;
    }

    // the pane whose tray slot this is, if it's in the tray
    private int getTrayPaneInSlot(int slot) {
        for (int p = 0; p < paneCount; p++) {
            if (trayOrder[p] == slot && placement[p] == IN_TRAY) {
                return p;
            }
        }
        return NONE;
    }

    public boolean isHintClick(int mouseX, int mouseY) {
        return isInside(mouseX, mouseY, HINT_X, HINT_Y, HINT_WIDTH, HINT_HEIGHT);
    }

    private static boolean isInside(int mouseX, int mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }

    @Override
    public boolean isSolved() {
        return solved;
    }

    @Override
    public void reset() {
        state = State.PLAYING;
        solved = false;
        hintVisible = false;
        heldPane = NONE;
        cracksLeft = maxCracks;
        messageTimer = 0;
        flashTimer = 0;
        stateFrame = 0;
        animationFrame = 0;
        shards = null;
        Arrays.fill(placement, IN_TRAY);
        Arrays.fill(locked, false);
        Arrays.fill(flashing, false);

        ArrayList<Integer> slots = new ArrayList<>();
        for (int i = 0; i < paneCount; i++) {
            slots.add(i);
        }
        Collections.shuffle(slots, random);
        for (int p = 0; p < paneCount; p++) {
            trayOrder[p] = slots.get(p);
            turns[p] = rotation ? random.nextInt(4) : 0;
        }
        // on medium and hard most panes start turned the wrong way
        if (rotation) {
            for (int p = 0; p < paneCount; p++) {
                if (turns[p] == 0 && random.nextInt(3) > 0) {
                    turns[p] = 1 + random.nextInt(3);
                }
            }
        }
    }

    // ---------------------------------------------------------------- getters and positions (used by tests)

    public int getPaneCount() { return paneCount; }
    public int getColumns() { return columns; }
    public int getRows() { return rows; }
    public boolean needsRotation() { return rotation; }
    public int getPlacement(int pane) { return placement[pane]; }
    public int getTurns(int pane) { return turns[pane]; }
    public boolean isLocked(int pane) { return locked[pane]; }
    public int getCracksLeft() { return cracksLeft; }
    public int getHeldPane() { return heldPane; }
    public boolean isHintVisible() { return hintVisible; }
    public boolean isShattering() { return state == State.SHATTERING; }
    public boolean isShattered() { return state == State.SHATTERED; }
    public String getMessage() { return messageTimer > 0 ? message : null; }
    public int getShatterFrames() { return SHATTER_FRAMES; }

    public int getWindowX() { return WINDOW_CENTER_X - columns * CELL / 2; }
    public int getWindowY() { return WINDOW_CENTER_Y - rows * CELL / 2; }
    public int getSpotX(int spot) { return getWindowX() + (spot % columns) * CELL; }
    public int getSpotY(int spot) { return getWindowY() + (spot / columns) * CELL; }

    private int getTrayColumns() { return columns; }
    public int getTrayX(int slot) { return TRAY_LEFT + (slot % getTrayColumns()) * (TRAY_CELL + TRAY_GAP); }
    public int getTrayY(int slot) { return TRAY_TOP + (slot / getTrayColumns()) * (TRAY_CELL + TRAY_GAP); }
    public int getTraySlot(int pane) { return trayOrder[pane]; }

    // where a pane is drawn (its top-left)
    private int[] getPaneScreenPosition(int pane) {
        if (placement[pane] == IN_TRAY) {
            return new int[] {getTrayX(trayOrder[pane]), getTrayY(trayOrder[pane])};
        }
        return new int[] {getSpotX(placement[pane]), getSpotY(placement[pane])};
    }

    // ---------------------------------------------------------------- hints

    public String getHintMessage() {
        int inTray = 0, misplaced = 0, turned = 0;
        for (int p = 0; p < paneCount; p++) {
            if (placement[p] == IN_TRAY) {
                inTray++;
            } else if (placement[p] != p) {
                misplaced++;
            } else if (turns[p] != 0) {
                turned++;
            }
        }
        if (inTray == 0 && misplaced == 0 && turned == 0) {
            return "HINT: THE WINDOW IS WHOLE - SET THE GLASS";
        }
        if (inTray == paneCount) {
            // nothing placed yet: where to begin
            switch (difficulty) {
                case EASY:
                    return "HINT: MATCH EACH PANE TO THE OUTLINE IN ITS SPOT";
                case MEDIUM:
                    return "HINT: START WITH THE FOUR CORNERS - THEIR OUTLINES SHOW";
                default:
                    return "HINT: THE CROSS RUNS DOWN THE MIDDLE OF THE WINDOW";
            }
        }
        switch (difficulty) {
            case EASY:
                return "HINT: " + (paneCount - inTray - misplaced) + " OF " + paneCount + " PANES ARE IN THE RIGHT SPOT";
            case MEDIUM:
                return "HINT: " + misplaced + " IN THE WRONG SPOT, " + turned + " TURNED THE WRONG WAY";
            default:
                return "HINT: " + (misplaced + turned) + " PANES IN THE WINDOW ARE WRONG";
        }
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void draw(GraphicsHandler graphicsHandler) {
        Graphics2D g = graphicsHandler.getGraphics();
        Object previousAntialiasing = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        Stroke previousStroke = g.getStroke();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // no panel artwork yet, so it paints its own over PuzzleUI's plain one (and its generic "PUZZLE" title)
        graphicsHandler.drawFilledRectangle(PANEL_X, PANEL_Y, PANEL_W, PANEL_H, BACKGROUND);
        graphicsHandler.drawRectangle(PANEL_X, PANEL_Y, PANEL_W, PANEL_H, BORDER, 2);

        drawCentered(graphicsHandler, "THE SHATTERED WINDOW", CENTER_X, 130, new Font("Serif", Font.BOLD, 19), GOLD);
        if (messageTimer > 0) {
            drawCentered(graphicsHandler, message, CENTER_X, 148, new Font("Serif", Font.BOLD | Font.ITALIC, 12), messageColor);
        } else {
            drawCentered(graphicsHandler, "Put the crucifix back together, pane by pane", CENTER_X, 148,
                    new Font("Serif", Font.ITALIC, 12), LIGHT);
        }

        drawWindow(graphicsHandler, g);
        drawTray(graphicsHandler, g);
        drawCracks(graphicsHandler, g);
        drawButtons(graphicsHandler);
        drawPlaque(graphicsHandler);

        if (hintVisible) {
            drawHelp(graphicsHandler, g);
        }
        if (state == State.SHATTERED) {
            drawFailed(graphicsHandler);
        }

        g.setStroke(previousStroke);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, previousAntialiasing);
    }

    private void drawWindow(GraphicsHandler graphicsHandler, Graphics2D g) {
        int wx = getWindowX();
        int wy = getWindowY();
        int ww = columns * CELL;
        int wh = rows * CELL;

        // stone frame with a pointed arch
        g.setColor(STONE);
        g.fillRect(wx - 10, wy - 10, ww + 20, wh + 20);
        g.fillPolygon(new int[] {wx - 10, wx + ww / 2, wx + ww + 10}, new int[] {wy - 10, wy - 28, wy - 10}, 3);
        g.setColor(BORDER);
        g.setStroke(new BasicStroke(2f));
        g.drawRect(wx - 10, wy - 10, ww + 20, wh + 20);

        // what's behind the glass: darkness, and once it shatters, something standing there
        graphicsHandler.drawFilledRectangle(wx, wy, ww, wh, new Color(8, 6, 10));
        if (state != State.PLAYING) {
            drawSilhouette(g, wx + ww / 2, wy + wh, wh);
        }

        // the spots, with the outline of their pane where this difficulty shows them
        for (int spot = 0; spot < paneCount; spot++) {
            int x = getSpotX(spot);
            int y = getSpotY(spot);
            if (showsOutline(spot) && state == State.PLAYING) {
                drawPaneImage(g, panes[spot], x, y, CELL, 0, 0.18f);
            }
            g.setColor(new Color(60, 50, 55));
            g.setStroke(new BasicStroke(1f));
            g.drawRect(x, y, CELL, CELL);
        }

        // the panes set into the window
        if (state == State.PLAYING) {
            for (int p = 0; p < paneCount; p++) {
                if (placement[p] != IN_TRAY) {
                    drawPane(g, p, getSpotX(placement[p]), getSpotY(placement[p]), CELL);
                }
            }
        } else if (shards != null) {
            // the shards fly out across the puzzle, but never outside it
            java.awt.Shape previousClip = g.getClip();
            g.clipRect(PANEL_X + 2, PANEL_Y + 2, PANEL_W - 4, PANEL_H - 4);
            for (int p = 0; p < paneCount; p++) {
                double[] s = shards[p];
                AffineTransform before = g.getTransform();
                g.rotate(s[5], s[0] + CELL / 2.0, s[1] + CELL / 2.0);
                drawPaneImage(g, panes[p], (int) s[0], (int) s[1], CELL, turns[p], 1f);
                g.setTransform(before);
            }
            g.setClip(previousClip);
        }

        // lead between the spots
        g.setColor(LEAD);
        g.setStroke(new BasicStroke(3f));
        if (state == State.PLAYING) {
            for (int c = 0; c <= columns; c++) {
                g.drawLine(wx + c * CELL, wy, wx + c * CELL, wy + wh);
            }
            for (int r = 0; r <= rows; r++) {
                g.drawLine(wx, wy + r * CELL, wx + ww, wy + r * CELL);
            }
        }
    }

    private boolean showsOutline(int spot) {
        if (difficulty == PuzzleDifficulty.EASY) {
            return true;
        }
        if (difficulty == PuzzleDifficulty.MEDIUM) {
            int c = spot % columns;
            int r = spot / columns;
            return (c == 0 || c == columns - 1) && (r == 0 || r == rows - 1);
        }
        return false;
    }

    // a dark figure standing behind the window, with two pale eyes
    private void drawSilhouette(Graphics2D g, int centerX, int bottomY, int height) {
        float rise = state == State.SHATTERING ? Math.min(1f, stateFrame / (float) SHATTER_FRAMES) : 1f;
        int h = (int) (height * (0.6f + 0.4f * rise));
        g.setColor(new Color(0, 0, 0));
        g.fillOval(centerX - 16, bottomY - h, 32, 34);
        g.fillRect(centerX - 24, bottomY - h + 28, 48, h - 28);
        g.setColor(new Color(230, 225, 210, (int) (220 * rise)));
        g.fillOval(centerX - 9, bottomY - h + 12, 5, 4);
        g.fillOval(centerX + 4, bottomY - h + 12, 5, 4);
    }

    private void drawPane(Graphics2D g, int pane, int x, int y, int size) {
        boolean red = flashTimer > 0 && flashing[pane];
        drawPaneImage(g, panes[pane], x, y, size, turns[pane], 1f);
        if (locked[pane]) {
            // set correctly: glowing gold lead
            g.setColor(new Color(255, 220, 130, 60 + (int) (30 * Math.sin(animationFrame / 12.0))));
            g.fillRect(x, y, size, size);
            g.setColor(GOLD);
            g.setStroke(new BasicStroke(2f));
            g.drawRect(x + 1, y + 1, size - 2, size - 2);
        }
        if (red) {
            g.setColor(new Color(200, 30, 30, 110));
            g.fillRect(x, y, size, size);
            g.setColor(WRONG);
            g.setStroke(new BasicStroke(1.5f));
            g.drawLine(x + 4, y + 6, x + size / 2, y + size / 2);
            g.drawLine(x + size / 2, y + size / 2, x + size - 6, y + size / 3);
            g.drawLine(x + size / 2, y + size / 2, x + size / 3, y + size - 4);
        }
        if (pane == heldPane) {
            g.setColor(LIGHT);
            g.setStroke(new BasicStroke(2.5f));
            g.drawRect(x - 1, y - 1, size + 2, size + 2);
        }
    }

    private static void drawPaneImage(Graphics2D g, BufferedImage image, int x, int y, int size, int quarterTurns, float alpha) {
        AffineTransform before = g.getTransform();
        java.awt.Composite beforeComposite = g.getComposite();
        if (alpha < 1f) {
            g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, alpha));
        }
        g.rotate(Math.toRadians(90 * quarterTurns), x + size / 2.0, y + size / 2.0);
        g.drawImage(image, x, y, size, size, null);
        g.setComposite(beforeComposite);
        g.setTransform(before);
    }

    private void drawTray(GraphicsHandler graphicsHandler, Graphics2D g) {
        int trayW = getTrayColumns() * (TRAY_CELL + TRAY_GAP) - TRAY_GAP;
        int trayRows = (paneCount + getTrayColumns() - 1) / getTrayColumns();
        int trayH = trayRows * (TRAY_CELL + TRAY_GAP) - TRAY_GAP;
        graphicsHandler.drawFilledRectangleWithBorder(TRAY_LEFT - 8, TRAY_TOP - 22, trayW + 16, trayH + 30, DARK, GOLD, 2);
        drawCentered(graphicsHandler, "LOOSE PANES", TRAY_LEFT + trayW / 2, TRAY_TOP - 8, new Font("Serif", Font.BOLD, 11), GOLD);

        for (int slot = 0; slot < paneCount; slot++) {
            g.setColor(new Color(55, 40, 48));
            g.fillRect(getTrayX(slot), getTrayY(slot), TRAY_CELL, TRAY_CELL);
        }
        if (state != State.PLAYING) {
            return;
        }
        for (int p = 0; p < paneCount; p++) {
            if (placement[p] == IN_TRAY) {
                drawPane(g, p, getTrayX(trayOrder[p]), getTrayY(trayOrder[p]), TRAY_CELL);
            }
        }
    }

    // the frame's cracks left, under the window
    private void drawCracks(GraphicsHandler graphicsHandler, Graphics2D g) {
        int y = 355;
        drawCentered(graphicsHandler, "FRAME", WINDOW_CENTER_X - 50, y + 4, new Font("Serif", Font.BOLD, 11), GOLD);
        for (int i = 0; i < maxCracks; i++) {
            int x = WINDOW_CENTER_X - 20 + i * 18;
            boolean whole = i < cracksLeft;
            g.setColor(whole ? new Color(150, 190, 230) : WRONG);
            g.fillPolygon(new int[] {x, x + 6, x + 12, x + 6}, new int[] {y, y - 7, y, y + 7}, 4);
            if (!whole) {
                g.setColor(LEAD);
                g.setStroke(new BasicStroke(1.5f));
                g.drawLine(x + 2, y - 3, x + 10, y + 3);
            }
        }
    }

    private void drawButtons(GraphicsHandler graphicsHandler) {
        boolean active = state == State.PLAYING && !solved;
        if (rotation) {
            boolean canTurn = active && heldPane != NONE;
            graphicsHandler.drawFilledRectangleWithBorder(ROTATE_X, ROTATE_Y, ROTATE_W, ROTATE_H,
                    canTurn ? INNER : DARK, canTurn ? GOLD : BORDER, 2);
            drawCentered(graphicsHandler, "ROTATE", ROTATE_X + ROTATE_W / 2, ROTATE_Y + 24, new Font("Serif", Font.BOLD, 15),
                    canTurn ? LIGHT : BORDER);
        }
        graphicsHandler.drawFilledRectangleWithBorder(SET_X, SET_Y, SET_W, SET_H, active ? INNER : DARK, active ? GOLD : BORDER, 2);
        drawCentered(graphicsHandler, "SET GLASS", SET_X + SET_W / 2, SET_Y + 24, new Font("Serif", Font.BOLD, 15),
                active ? LIGHT : BORDER);
    }

    private void drawPlaque(GraphicsHandler graphicsHandler) {
        graphicsHandler.drawFilledRectangleWithBorder(PLAQUE_X, PLAQUE_Y, 62, 56, INNER, GOLD, 2);
        Font plaqueFont = new Font("Serif", Font.BOLD, 34);
        int questionWidth = graphicsHandler.getGraphics().getFontMetrics(plaqueFont).stringWidth("?");
        graphicsHandler.drawString("?", PLAQUE_X + (62 - questionWidth) / 2, PLAQUE_Y + 41, plaqueFont, LIGHT);
    }

    private void drawHelp(GraphicsHandler graphicsHandler, Graphics2D g) {
        graphicsHandler.drawFilledRectangleWithBorder(HELP_X, HELP_Y, HELP_W, HELP_H, DARK, GOLD, 2);
        int left = HELP_X + 16;
        Font text = new Font("Serif", Font.PLAIN, 12);

        drawCentered(graphicsHandler, "THE SHATTERED WINDOW", CENTER_X, HELP_Y + 24, new Font("Serif", Font.BOLD, 17), GOLD);
        graphicsHandler.drawString("The same crucifix Grace carries, broken in the glass.",
                left, HELP_Y + 44, new Font("Serif", Font.ITALIC, 12), LIGHT);
        graphicsHandler.drawString("Click a loose pane, then click a spot in the window.", left, HELP_Y + 66, text, LIGHT);
        graphicsHandler.drawString(rotation ? "ROTATE turns the pane you're holding. Every pane" : "Every pane goes upright -",
                left, HELP_Y + 82, text, LIGHT);
        graphicsHandler.drawString(rotation ? "must be upright. Press SET GLASS when it's whole." : "press SET GLASS when it's whole.",
                left, HELP_Y + 98, text, LIGHT);
        graphicsHandler.drawString("Right panes lock in gold. A wrong window cracks", left, HELP_Y + 114, text, LIGHT);
        graphicsHandler.drawString("the frame - " + maxCracks + " cracks and it shatters.", left, HELP_Y + 130, text, LIGHT);

        // a picture of the finished window: in colour on easy, faded on medium, only the cross's outline on hard
        int previewH = 92;
        int previewW = previewH * columns / rows;
        int px = HELP_X + HELP_W - previewW - 18;
        int py = HELP_Y + 46;
        graphicsHandler.drawFilledRectangle(px - 3, py - 3, previewW + 6, previewH + 6, STONE);
        if (difficulty == PuzzleDifficulty.HARD) {
            graphicsHandler.drawFilledRectangle(px, py, previewW, previewH, new Color(30, 30, 45));
            g.setColor(GOLD);
            g.setStroke(new BasicStroke(2f));
            int cx = px + previewW / 2;
            int arm = previewH / 2 - 6;
            g.drawLine(cx, py + 6, cx, py + previewH - 6);
            g.drawLine(cx - arm * 2 / 3, py + previewH / 2 - arm / 2, cx + arm * 2 / 3, py + previewH / 2 - arm / 2);
        } else {
            drawPreview(g, px, py, previewW, previewH, difficulty == PuzzleDifficulty.EASY ? 1f : 0.45f);
        }
        drawCentered(graphicsHandler, "the window, whole", px + previewW / 2, py + previewH + 14,
                new Font("Serif", Font.ITALIC, 10), BORDER);

        drawCentered(graphicsHandler, getHintMessage(), CENTER_X, HELP_Y + 172, new Font("Serif", Font.BOLD, 13), GOLD);
        drawCentered(graphicsHandler, "Click ? to return.", CENTER_X, HELP_Y + 198, new Font("Serif", Font.ITALIC, 12), BORDER);
    }

    private void drawPreview(Graphics2D g, int x, int y, int w, int h, float alpha) {
        java.awt.Composite before = g.getComposite();
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, alpha));
        g.drawImage(window, x, y, w, h, null);
        g.setComposite(before);
    }

    private void drawFailed(GraphicsHandler graphicsHandler) {
        graphicsHandler.drawFilledRectangle(PANEL_X + 2, PANEL_Y + 2, PANEL_W - 4, PANEL_H - 4, new Color(20, 0, 0, 185));
        int boxX = PANEL_X + 55;
        int boxY = PANEL_Y + 115;
        graphicsHandler.drawFilledRectangleWithBorder(boxX, boxY, PANEL_W - 110, 125, new Color(30, 25, 30), WRONG, 2);
        drawCentered(graphicsHandler, "THE WINDOW IS BROKEN", CENTER_X, boxY + 52, new Font("Serif", Font.BOLD, 23), WRONG);
        drawCentered(graphicsHandler, "Something was standing behind the glass.", CENTER_X, boxY + 78,
                new Font("Serif", Font.ITALIC, 15), LIGHT);
        drawCentered(graphicsHandler, "Close the window and try again.", CENTER_X, boxY + 102,
                new Font("Serif", Font.ITALIC, 15), new Color(185, 175, 160));
    }

    private void drawCentered(GraphicsHandler graphicsHandler, String text, int centerX, int y, Font font, Color color) {
        int textWidth = graphicsHandler.getGraphics().getFontMetrics(font).stringWidth(text);
        graphicsHandler.drawString(text, centerX - textWidth / 2, y, font, color);
    }
}
