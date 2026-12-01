package Puzzles;

import Engine.GraphicsHandler;
import Engine.Jumpscare;
import Engine.SoundPlayer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Random;

// The Confession Booth: slips of paper about Grace's past have been pushed through the booth's grate out of order.
// The player puts them in the order it happened, using the whispers that come through the grate, and presses CONFESS.
// Every arrangement can be changed for free (click one slip, then another to swap them); only CONFESS counts.
// A wrong confession blows out a candle. When the last one goes out, the whispering rises, the booth shakes and a
// shadow behind the grate lunges (the CONFESSION jumpscare); it stays dark until it's closed and opened again.
// EASY: 3 slips, direct whispers ("First... Last..."), correct slips lock in gold after a confession, 2 candles.
// MEDIUM: 5 slips, indirect whispers, only says how many are right, 3 candles.
// HARD: 7 slips, whispers that need putting together, only says it's wrong, 4 candles.
// All the text is in STATEMENTS and the *_WHISPERS arrays below, so the story can be edited in one place;
// each set of whispers allows exactly one order.
// The "?" plaque opens the help page and a hint.
public class ConfessionBoothMinigame implements PuzzleMinigame {

    // the slips, in the order it happened (third person: written evidence about Grace, not her dialogue)
    public static final String[] STATEMENTS = {
        "Her father was a priest.",
        "He broke his vows to marry her mother.",
        "The Church cast him out.",
        "Even then, he prayed every night.",
        "She grew up believing what he believed.",
        "She stopped going to Sunday Mass.",
        "She fears she will turn her back on God."
    };
    // which slips each difficulty uses (in their right order)
    private static final int[] EASY_SLIPS = {0, 1, 2};
    private static final int[] MEDIUM_SLIPS = {0, 1, 2, 4, 5};
    private static final int[] HARD_SLIPS = {0, 1, 2, 3, 4, 5, 6};

    private static final String[] EASY_WHISPERS = {
        "First: he wore the collar.",
        "Last: the Church cast him out."
    };
    private static final String[] MEDIUM_WHISPERS = {
        "Nothing came before the collar.",
        "The vows broke, then the Church did.",
        "She grew up after he was cast out.",
        "Faith came before the empty pew."
    };
    private static final String[] HARD_WHISPERS = {
        "The collar came first.",
        "A broken vow cost him the Church.",
        "Cast out, he still knelt each night.",
        "She learned faith watching him kneel.",
        "Belief came before the empty pew.",
        "Her fear is confessed last."
    };

    // what the dark says as the last candle goes out
    private static final String[] TAUNTS = {"Hypocrite.", "Just like him.", "Doubter.", "Liar.", "Say it.", "Just like him."};

    public static final int NONE = -1;
    private static final int MESSAGE_FRAMES = 100;
    private static final int FLASH_FRAMES = 50;
    private static final int WHISPER_FRAMES = 80;   // the whispering and shaking before the jumpscare

    private static final String CONFESS_SOUND = "bookOpening.wav";      // the right confession (an existing sound)
    private static final String CANDLE_SOUND = "candleOut.wav";         // a wrong confession blows out a candle
    private static final String WHISPER_SOUND = "confessWhisper.wav";   // the last candle: the whispering rises
    private static final String SWAP_SOUND = "slipSwap.wav";            // two slips swap places

    private static final int PANEL_X = 150;
    private static final int PANEL_Y = 100;
    private static final int PANEL_W = 500;
    private static final int PANEL_H = 350;
    private static final int CENTER_X = 400;

    // everything below sits in the empty frames of the panel artwork (confession_booth_panel.png, 1500x1049,
    // drawn by PuzzleUI at 500x350): screen = 150 + art x / 3, 100 + art y / 3
    private static final int TITLE_Y = 132;
    private static final int SUBTITLE_Y = 144;

    // the slips (big left frame) and the arched grate with the whispers (right)
    private static final int SLIPS_X = 220;
    private static final int SLIPS_Y = 178;
    private static final int SLIPS_W = 214;
    private static final int SLIPS_AREA_H = 152;
    private static final int GRATE_X = 476;
    private static final int GRATE_Y = 184;
    private static final int GRATE_W = 100;
    private static final int GRATE_H = 148;

    // the CONFESS frame (bottom right) and the candle shelf (under the slips)
    private static final int CONFESS_X = 517;
    private static final int CONFESS_Y = 391;
    private static final int CONFESS_W = 115;
    private static final int CONFESS_H = 34;
    private static final int CANDLES_Y = 351;
    private static final int QUESTION_CENTER_X = 190;
    private static final int QUESTION_Y = 413;

    private static final int HINT_X = 110;
    private static final int HINT_Y = 365;
    private static final int HINT_WIDTH = 121;
    private static final int HINT_HEIGHT = 80;

    private static final int HELP_X = 172;
    private static final int HELP_Y = 160;
    private static final int HELP_W = 456;
    private static final int HELP_H = 212;

    private static final Color BORDER = new Color(165, 135, 90);
    private static final Color GOLD = new Color(215, 177, 108);
    private static final Color DARK = new Color(38, 26, 35);
    private static final Color INNER = new Color(76, 48, 54);
    private static final Color LIGHT = new Color(245, 221, 175);
    private static final Color WRONG = new Color(200, 50, 50);
    private static final Color PAPER = new Color(222, 205, 170);
    private static final Color INK = new Color(55, 30, 30);

    private enum State { PLAYING, WHISPERING, DARK }

    private final PuzzleDifficulty difficulty;
    private final Random random;
    private final int[] slips;         // the statements used, in their right order
    private final String[] whispers;
    private final int maxCandles;

    private final int[] order;         // which slip (index into slips) is in each place
    private final boolean[] locked;    // places confirmed correct (easy)
    private final boolean[] flashing;
    private State state;
    private int stateFrame;
    private int animationFrame;
    private int selectedPlace;
    private int candlesLeft;
    private boolean hintVisible;
    private boolean solved;
    private String message;
    private Color messageColor;
    private int messageTimer;
    private int flashTimer;

    public ConfessionBoothMinigame(PuzzleConfig config) {
        this(config, new Random());
    }

    ConfessionBoothMinigame(PuzzleConfig config, Random random) {
        this.difficulty = config.getDifficulty();
        this.random = random;
        switch (difficulty) {
            case EASY:
                slips = EASY_SLIPS; whispers = EASY_WHISPERS; maxCandles = 2;
                break;
            case MEDIUM:
                slips = MEDIUM_SLIPS; whispers = MEDIUM_WHISPERS; maxCandles = 3;
                break;
            case HARD:
                slips = HARD_SLIPS; whispers = HARD_WHISPERS; maxCandles = 4;
                break;
            default:
                throw new IllegalArgumentException("Unknown difficulty");
        }
        order = new int[slips.length];
        locked = new boolean[slips.length];
        flashing = new boolean[slips.length];
        reset();
    }

    // ---------------------------------------------------------------- the player's moves

    // swaps the slips in two places (slips confirmed correct stay put)
    public void swap(int placeA, int placeB) {
        if (state != State.PLAYING || solved || placeA == placeB || placeA < 0 || placeB < 0
                || placeA >= order.length || placeB >= order.length || locked[placeA] || locked[placeB]) {
            return;
        }
        int a = order[placeA];
        order[placeA] = order[placeB];
        order[placeB] = a;
        flashTimer = 0;
    }

    // CONFESS: checks the order
    public void confess() {
        if (state != State.PLAYING || solved) {
            return;
        }
        selectedPlace = NONE;
        int correct = 0;
        for (int place = 0; place < order.length; place++) {
            boolean right = order[place] == place;
            flashing[place] = !right;
            if (right) {
                correct++;
            }
        }
        if (correct == order.length) {
            solved = true;
            SoundPlayer.play(CONFESS_SOUND);
            showMessage("The whispering stops. The booth is quiet.", GOLD);
            return;
        }

        candlesLeft--;
        SoundPlayer.play(CANDLE_SOUND);
        if (candlesLeft <= 0) {
            candlesLeft = 0;
            state = State.WHISPERING;
            stateFrame = 0;
            hintVisible = false;
            messageTimer = 0;
            SoundPlayer.play(WHISPER_SOUND);
            return;
        }

        flashTimer = FLASH_FRAMES;
        switch (difficulty) {
            case EASY:
                for (int place = 0; place < order.length; place++) {
                    if (order[place] == place) {
                        locked[place] = true;
                    }
                }
                showMessage("A candle goes out. The gold slips are right.", WRONG);
                break;
            case MEDIUM:
                showMessage("A candle goes out. " + correct + " of " + order.length + " are in place.", WRONG);
                break;
            default:
                showMessage("A candle goes out. That isn't how it happened.", WRONG);
        }
    }

    private void showMessage(String text, Color color) {
        message = text;
        messageColor = color;
        messageTimer = MESSAGE_FRAMES;
    }

    // ---------------------------------------------------------------- PuzzleMinigame

    @Override
    public void update() {
        if (hintVisible) {
            return;
        }
        animationFrame++;
        if (messageTimer > 0) {
            messageTimer--;
        }
        if (flashTimer > 0) {
            flashTimer--;
        }
        if (state == State.WHISPERING && ++stateFrame >= WHISPER_FRAMES) {
            state = State.DARK;
            Jumpscare.play(Jumpscare.Type.CONFESSION);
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
        if (isInside(mouseX, mouseY, CONFESS_X, CONFESS_Y, CONFESS_W, CONFESS_H)) {
            confess();
            return;
        }
        for (int place = 0; place < order.length; place++) {
            if (isInside(mouseX, mouseY, SLIPS_X, getSlipY(place), SLIPS_W, getSlipHeight())) {
                clickPlace(place);
                return;
            }
        }
    }

    private void clickPlace(int place) {
        if (locked[place]) {
            showMessage("That slip is already where it belongs.", LIGHT);
            return;
        }
        if (selectedPlace == NONE) {
            selectedPlace = place;
        } else if (selectedPlace == place) {
            selectedPlace = NONE;
        } else {
            swap(selectedPlace, place);
            SoundPlayer.play(SWAP_SOUND);
            selectedPlace = NONE;
        }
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
        selectedPlace = NONE;
        candlesLeft = maxCandles;
        messageTimer = 0;
        flashTimer = 0;
        stateFrame = 0;
        animationFrame = 0;
        Arrays.fill(locked, false);
        Arrays.fill(flashing, false);

        // a shuffle where no slip starts in its own place
        ArrayList<Integer> shuffled = new ArrayList<>();
        for (int i = 0; i < order.length; i++) {
            shuffled.add(i);
        }
        boolean anyInPlace;
        do {
            Collections.shuffle(shuffled, random);
            anyInPlace = false;
            for (int i = 0; i < order.length; i++) {
                if (shuffled.get(i) == i) {
                    anyInPlace = true;
                }
            }
        } while (anyInPlace);
        for (int i = 0; i < order.length; i++) {
            order[i] = shuffled.get(i);
        }
    }

    // ---------------------------------------------------------------- getters (used by tests)

    public int getSlipCount() { return order.length; }
    public int getSlipAt(int place) { return order[place]; }
    public String getStatementAt(int place) { return STATEMENTS[slips[order[place]]]; }
    public String[] getWhispers() { return whispers.clone(); }
    public int getCandlesLeft() { return candlesLeft; }
    public int getSelectedPlace() { return selectedPlace; }
    public boolean isLocked(int place) { return locked[place]; }
    public boolean isHintVisible() { return hintVisible; }
    public boolean isWhispering() { return state == State.WHISPERING; }
    public boolean isDark() { return state == State.DARK; }
    public String getMessage() { return messageTimer > 0 ? message : null; }
    public int getWhisperFrames() { return WHISPER_FRAMES; }

    public int getSlipHeight() { return Math.min(30, SLIPS_AREA_H / order.length); }
    public int getSlipY(int place) { return SLIPS_Y + place * getSlipHeight(); }
    public int getSlipCenterX() { return SLIPS_X + SLIPS_W / 2; }

    // ---------------------------------------------------------------- hints

    public String getHintMessage() {
        int firstWrong = NONE;
        int wrong = 0;
        for (int place = 0; place < order.length; place++) {
            if (order[place] != place) {
                wrong++;
                if (firstWrong == NONE) {
                    firstWrong = place;
                }
            }
        }
        if (wrong == 0) {
            return "HINT: THAT IS HOW IT HAPPENED - CONFESS";
        }
        switch (difficulty) {
            case EASY:
                String text = STATEMENTS[slips[firstWrong]];
                if (text.length() > 26) {
                    text = text.substring(0, 24) + "...";
                }
                return "HINT: " + (firstWrong + 1) + " SHOULD BE \"" + text + "\"";
            case MEDIUM:
                return "HINT: SLIP " + (firstWrong + 1) + " IS IN THE WRONG PLACE";
            default:
                return "HINT: " + wrong + " SLIPS ARE OUT OF PLACE";
        }
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void draw(GraphicsHandler graphicsHandler) {
        Graphics2D g = graphicsHandler.getGraphics();
        Object previousAntialiasing = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        Stroke previousStroke = g.getStroke();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // PuzzleUI draws the panel artwork (confession_booth_panel.png) behind this, as it does for the other puzzles

        java.awt.geom.AffineTransform before = g.getTransform();
        if (state == State.WHISPERING) {
            double strength = 1 + stateFrame / 12.0;
            g.translate(Math.sin(stateFrame * 2.1) * strength, Math.cos(stateFrame * 1.7) * strength);
        }

        drawCentered(graphicsHandler, "THE CONFESSION BOOTH", CENTER_X, TITLE_Y, new Font("Serif", Font.BOLD, 16), GOLD);
        if (messageTimer > 0) {
            drawCentered(graphicsHandler, message, CENTER_X, SUBTITLE_Y, new Font("Serif", Font.BOLD | Font.ITALIC, 10), messageColor);
        } else {
            drawCentered(graphicsHandler, "Put her past in the order it happened", CENTER_X, SUBTITLE_Y, new Font("Serif", Font.ITALIC, 11), LIGHT);
        }

        drawSlips(graphicsHandler, g);
        drawGrate(graphicsHandler, g);
        drawCandles(graphicsHandler, g);
        drawConfess(graphicsHandler);
        g.setTransform(before);
        drawQuestionMark(graphicsHandler);

        if (hintVisible) {
            drawHelp(graphicsHandler);
        }
        if (state == State.DARK) {
            drawFailed(graphicsHandler);
        }
        g.setStroke(previousStroke);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, previousAntialiasing);
    }

    private void drawSlips(GraphicsHandler graphicsHandler, Graphics2D g) {
        int h = getSlipHeight();
        Font font = new Font("Serif", Font.PLAIN, order.length > 5 ? 11 : 12);
        for (int place = 0; place < order.length; place++) {
            int y = getSlipY(place);
            boolean selected = place == selectedPlace;
            boolean red = flashTimer > 0 && flashing[place];
            Color paper = locked[place] ? new Color(240, 215, 140) : PAPER;
            if (state != State.PLAYING) {
                paper = paper.darker().darker();
            }
            graphicsHandler.drawFilledRectangle(SLIPS_X + 18, y + 2, SLIPS_W - 18, h - 4, paper);
            Color edge = red ? WRONG : (selected ? LIGHT : (locked[place] ? GOLD : BORDER));
            graphicsHandler.drawRectangle(SLIPS_X + 18, y + 2, SLIPS_W - 18, h - 4, edge, selected || red ? 2 : 1);
            graphicsHandler.drawString((place + 1) + ".", SLIPS_X, y + h / 2 + 5, new Font("Serif", Font.BOLD, 12), GOLD);
            graphicsHandler.drawString(getStatementAt(place), SLIPS_X + 23 + (selected ? 2 : 0), y + h / 2 + 4, font,
                    red ? WRONG : INK);
        }
    }

    // the grate the whispers come through (and, at the end, the shadow behind it)
    private void drawGrate(GraphicsHandler graphicsHandler, Graphics2D g) {
        // the arch is in the artwork; everything inside it stays inside it
        java.awt.Shape previousClip = g.getClip();
        g.clipRect(GRATE_X, GRATE_Y, GRATE_W, GRATE_H);
        if (state == State.PLAYING) {
            drawLattice(g, 60); // faint, behind the whispers so they stay readable
        }

        if (state != State.PLAYING) {
            // a shadow rising behind the lattice, eyes opening
            float rise = state == State.WHISPERING ? Math.min(1f, stateFrame / (float) WHISPER_FRAMES) : 1f;
            int size = (int) (60 + 90 * rise);
            int cx = GRATE_X + GRATE_W / 2;
            int cy = GRATE_Y + GRATE_H / 2 + 10;
            g.setColor(new Color(0, 0, 0));
            g.fillOval(cx - size / 2, cy - size / 2, size, (int) (size * 1.3));
            g.setColor(new Color(230, 30, 30, (int) (255 * rise)));
            g.fillOval(cx - size / 6 - 4, cy - size / 8, 7, 5);
            g.fillOval(cx + size / 6 - 3, cy - size / 8, 7, 5);
            // the dark's words, more and more of them
            int shown = Math.min(TAUNTS.length, stateFrame / 12 + 1);
            for (int i = 0; i < shown && state == State.WHISPERING; i++) {
                int tx = GRATE_X + 4 + (i * 29) % (GRATE_W - 50);
                int ty = GRATE_Y + 22 + (i * 23) % (GRATE_H - 30);
                graphicsHandler.drawString(TAUNTS[i], tx, ty, new Font("Serif", Font.ITALIC, 10 + i), new Color(200, 40, 40));
            }
        } else {
            // the grate is narrow: smaller writing, wrapped, the more whispers there are
            Font font = new Font("Serif", Font.ITALIC, whispers.length > 4 ? 9 : 11);
            FontMetrics metrics = g.getFontMetrics(font);
            int y = GRATE_Y + (whispers.length > 4 ? 16 : 30);
            int lineH = metrics.getHeight() - 3;
            int flicker = (int) (20 * Math.sin(animationFrame / 20.0));
            Color ink = new Color(220, 205, 175, 215 + flicker);
            for (String whisper : whispers) {
                for (String line : wrap(whisper, metrics, GRATE_W - 8)) {
                    graphicsHandler.drawString(line, GRATE_X + 4, y, font, ink);
                    y += lineH;
                }
                y += 3;
            }
        }

        // the shadow is behind the lattice
        if (state != State.PLAYING) {
            drawLattice(g, 255);
        }
        g.setClip(previousClip);
    }

    private void drawLattice(Graphics2D g, int alpha) {
        g.setColor(new Color(90, 60, 40, alpha));
        g.setStroke(new BasicStroke(2f));
        for (int x = GRATE_X + 24; x < GRATE_X + GRATE_W; x += 24) {
            g.drawLine(x, GRATE_Y + 24, x - 20, GRATE_Y + GRATE_H - 2);
        }
    }

    private static ArrayList<String> wrap(String text, FontMetrics metrics, int width) {
        ArrayList<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String attempt = line.length() == 0 ? word : line + " " + word;
            if (metrics.stringWidth(attempt) > width && line.length() > 0) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(attempt);
            }
        }
        lines.add(line.toString());
        return lines;
    }

    // one candle per wrong confession allowed
    private void drawCandles(GraphicsHandler graphicsHandler, Graphics2D g) {
        graphicsHandler.drawString("CANDLES", 252, CANDLES_Y + 4, new Font("Serif", Font.BOLD, 11), GOLD);
        for (int i = 0; i < maxCandles; i++) {
            int x = 320 + i * 22;
            g.setColor(new Color(225, 215, 195));
            g.fillRect(x, CANDLES_Y - 6, 8, 16);
            if (i < candlesLeft) {
                int flick = (int) (2 * Math.sin((animationFrame + i * 13) / 5.0));
                g.setColor(new Color(255, 190, 80));
                g.fillOval(x + 1, CANDLES_Y - 17 + flick, 6, 10);
            } else {
                g.setColor(new Color(120, 120, 120, 150));
                g.drawLine(x + 4, CANDLES_Y - 8, x + 6, CANDLES_Y - 18);
            }
        }
    }

    private void drawConfess(GraphicsHandler graphicsHandler) {
        // the frame is in the artwork
        boolean active = state == State.PLAYING && !solved;
        drawCentered(graphicsHandler, "CONFESS", CONFESS_X + CONFESS_W / 2, CONFESS_Y + 23, new Font("Serif", Font.BOLD, 16),
                active ? GOLD : BORDER);
    }

    // the "?" in the artwork's bottom-left frame, where the other puzzles' panels have their hint plaque
    private void drawQuestionMark(GraphicsHandler graphicsHandler) {
        drawCentered(graphicsHandler, "?", QUESTION_CENTER_X, QUESTION_Y, new Font("Serif", Font.BOLD, 32),
                hintVisible ? LIGHT : GOLD);
    }

    private void drawHelp(GraphicsHandler graphicsHandler) {
        graphicsHandler.drawFilledRectangleWithBorder(HELP_X, HELP_Y, HELP_W, HELP_H, DARK, GOLD, 2);
        int left = HELP_X + 18;
        Font text = new Font("Serif", Font.PLAIN, 13);
        drawCentered(graphicsHandler, "THE CONFESSION BOOTH", CENTER_X, HELP_Y + 26, new Font("Serif", Font.BOLD, 18), GOLD);
        graphicsHandler.drawString("Someone has been keeping a record of her sins.",
                left, HELP_Y + 50, new Font("Serif", Font.ITALIC, 13), LIGHT);
        graphicsHandler.drawString("Put the slips in the order it all happened, using the whispers", left, HELP_Y + 74, text, LIGHT);
        graphicsHandler.drawString("from the grate. Click one slip, then another, to swap them.", left, HELP_Y + 90, text, LIGHT);
        graphicsHandler.drawString("Moving slips is free. CONFESS checks the order - a wrong one", left, HELP_Y + 106, text, LIGHT);
        graphicsHandler.drawString("blows out a candle. When all " + maxCandles + " are out, the dark answers.", left, HELP_Y + 122, text, LIGHT);
        drawCentered(graphicsHandler, getHintMessage(), CENTER_X, HELP_Y + 160, new Font("Serif", Font.BOLD, 13), GOLD);
        drawCentered(graphicsHandler, "Click ? to return.", CENTER_X, HELP_Y + 194, new Font("Serif", Font.ITALIC, 12), BORDER);
    }

    private void drawFailed(GraphicsHandler graphicsHandler) {
        graphicsHandler.drawFilledRectangle(PANEL_X + 2, PANEL_Y + 2, PANEL_W - 4, PANEL_H - 4, new Color(20, 0, 0, 185));
        int boxX = PANEL_X + 55;
        int boxY = PANEL_Y + 115;
        graphicsHandler.drawFilledRectangleWithBorder(boxX, boxY, PANEL_W - 110, 125, new Color(30, 25, 30), WRONG, 2);
        drawCentered(graphicsHandler, "THE CANDLES ARE OUT", CENTER_X, boxY + 52, new Font("Serif", Font.BOLD, 23), WRONG);
        drawCentered(graphicsHandler, "It heard every word.", CENTER_X, boxY + 78, new Font("Serif", Font.ITALIC, 15), LIGHT);
        drawCentered(graphicsHandler, "Close the booth and try again.", CENTER_X, boxY + 102,
                new Font("Serif", Font.ITALIC, 15), new Color(185, 175, 160));
    }

    private void drawCentered(GraphicsHandler graphicsHandler, String text, int centerX, int y, Font font, Color color) {
        int textWidth = graphicsHandler.getGraphics().getFontMetrics(font).stringWidth(text);
        graphicsHandler.drawString(text, centerX - textWidth / 2, y, font, color);
    }
}
