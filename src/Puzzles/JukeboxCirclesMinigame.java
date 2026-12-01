package Puzzles;

import Engine.GraphicsHandler;
import Engine.Jumpscare;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Random;

// Jukebox Circles: the old jukebox plays the hymn Grace's father hummed when he thought no one was listening.
// Its record is cut into concentric rings, each carrying one gold piece of a crucifix.
// The player turns the rings (45 degrees a click) until every piece sits under the needle and the crucifix stands whole,
// then presses PLAY -- all before the song runs out. If it does, a clown jumps out and the jukebox stays dead
// until the player closes it and opens it again (which starts a new attempt).
// EASY: 3 rings and 35 seconds, each ring drags the ring inside it along.
// MEDIUM: 4 rings and 45 seconds, HARD: 5 rings and 60 seconds, each ring drags both of its neighbours along.
// The "?" plaque opens the help page (instructions and a hint for the current board) and stops the timer while it's open.
public class JukeboxCirclesMinigame implements PuzzleMinigame {

    // positions on each ring (one every 45 degrees); position 0 is under the needle
    public static final int POSITIONS = 8;

    private static final int FPS = 60;
    private static final int WRONG_FLASH_FRAMES = 45;
    private static final int LOW_TIME_FRAMES = 10 * FPS;

    // the panel PuzzleUI opens the puzzle in (500x350 at 150, 100)
    private static final int PANEL_X = 150;
    private static final int PANEL_Y = 100;
    private static final int PANEL_W = 500;
    private static final int PANEL_H = 350;
    private static final int CENTER_X = 400;

    // the panel artwork (1499x1049, drawn at 500x350); everything below sits in its empty frames
    private static final String PANEL_IMAGE = "JukeboxCircles/jukebox_circles_panel.png";

    // the title strip at the top of the panel
    private static final int TITLE_Y = 145;
    private static final int SUBTITLE_Y = 156;

    // the record, inside the big gold ring
    private static final int RECORD_X = 400;
    private static final int RECORD_Y = 264;
    private static final int RECORD_RADIUS = 86;
    private static final int HUB_RADIUS = 18;

    // the ring buttons, one row per ring down the right-hand frame (outermost ring at the top)
    private static final int ROW_TOP = 218;
    private static final int ROW_SPACING = 30;
    private static final int TURN_LEFT_X = 533;
    private static final int TURN_RIGHT_X = 595;
    private static final int BUTTON_W = 26;
    private static final int BUTTON_H = 24;
    private static final int RINGS_LABEL_Y = 211;

    // the countdown, in the left-hand frame
    private static final int TIMER_CENTER_X = 234;
    private static final int TIMER_LABEL_Y = 214;
    private static final int TIMER_TIME_Y = 247;

    // the PLAY frame under the record
    private static final int PLAY_X = 345;
    private static final int PLAY_Y = 388;
    private static final int PLAY_W = 109;
    private static final int PLAY_H = 33;

    // the "?" frame in the bottom-left corner: the same click area as the other puzzles' hint plaques
    private static final int HINT_X = 110;
    private static final int HINT_Y = 365;
    private static final int HINT_WIDTH = 121;
    private static final int HINT_HEIGHT = 80;
    private static final int QUESTION_CENTER_X = 202;
    private static final int QUESTION_Y = 421;

    // the help page, over the timer, record and ring buttons
    private static final int HELP_X = 172;
    private static final int HELP_Y = 160;
    private static final int HELP_W = 456;
    private static final int HELP_H = 212;

    // the same palette as the other puzzles
    private static final Color BORDER = new Color(165, 135, 90);
    private static final Color GOLD = new Color(215, 177, 108);
    private static final Color DARK = new Color(38, 26, 35);
    private static final Color INNER = new Color(76, 48, 54);
    private static final Color LIGHT = new Color(245, 221, 175);
    private static final Color WRONG = new Color(200, 50, 50);
    private static final Color RING_LIGHT = new Color(62, 40, 47);
    private static final Color RING_DARK = new Color(46, 30, 37);
    // the colour the crucifix turns as the song runs out
    private static final Color DEMONIC = new Color(150, 20, 25);

    private static final String[] RING_NAMES = {"I", "II", "III", "IV", "V"};

    private final PuzzleDifficulty difficulty;
    private final int ringCount;
    private final int timeLimitFrames;
    private final Random random;

    // how many turns each state is from the solution, for every state the rings can reach (index = encoded state)
    private final int[] distances;

    private final int[] offsets;      // each ring's position, 0..7 (0 = home, under the needle)
    private final int[] visualTurns;  // the same, without wrapping, so the rings animate the short way round
    private final double[] shownAngles;

    private int timeLeftFrames;
    private int wrongTimer;
    private boolean hintVisible;
    private boolean solved;
    private boolean failed;

    public JukeboxCirclesMinigame(PuzzleConfig config) {
        this(config, new Random());
    }

    // the Random can be fixed so tests always get the same board
    JukeboxCirclesMinigame(PuzzleConfig config, Random random) {
        this.difficulty = config.getDifficulty();
        this.random = random;

        switch (difficulty) {
            case EASY:
                ringCount = 3;
                timeLimitFrames = 35 * FPS;
                break;
            case MEDIUM:
                ringCount = 4;
                timeLimitFrames = 45 * FPS;
                break;
            case HARD:
                ringCount = 5;
                timeLimitFrames = 60 * FPS;
                break;
            default:
                throw new IllegalArgumentException("Unknown difficulty");
        }

        offsets = new int[ringCount];
        visualTurns = new int[ringCount];
        shownAngles = new double[ringCount];
        distances = computeDistances();

        reset();
    }

    // ---------------------------------------------------------------- puzzle logic

    // which rings move, and which way, when the given ring is turned one step in the given direction (+1 right, -1 left)
    public int[] getTurnEffect(int ring, int direction) {
        int[] effect = new int[ringCount];
        effect[ring] = direction;

        // every difficulty drags the ring inside it along
        if (ring + 1 < ringCount) {
            effect[ring + 1] = direction;
        }
        // medium and hard drag the ring outside it too
        if (difficulty != PuzzleDifficulty.EASY && ring - 1 >= 0) {
            effect[ring - 1] = direction;
        }
        return effect;
    }

    // turns a ring one step right (+1, clockwise) or left (-1), along with any rings it drags
    public void turnRing(int ring, int direction) {
        if (solved || failed || ring < 0 || ring >= ringCount || (direction != 1 && direction != -1)) {
            return;
        }

        int[] effect = getTurnEffect(ring, direction);
        for (int i = 0; i < ringCount; i++) {
            offsets[i] = Math.floorMod(offsets[i] + effect[i], POSITIONS);
            visualTurns[i] += effect[i];
        }
        wrongTimer = 0;
    }

    // true when every piece of the crucifix is under the needle
    public boolean isAligned() {
        for (int offset : offsets) {
            if (offset != 0) {
                return false;
            }
        }
        return true;
    }

    // the PLAY plaque: solves the puzzle if the crucifix is whole, otherwise the hymn plays sour
    public void play() {
        if (solved || failed) {
            return;
        }
        if (isAligned()) {
            solved = true;
        } else {
            wrongTimer = WRONG_FLASH_FRAMES;
        }
    }

    // the fewest turns that would finish the board as it is now
    public int getTurnsRemaining() {
        return distances[encode(offsets)];
    }

    // one turn that brings the board a step closer to finished, as {ring, direction}, or null if it's already finished
    public int[] getBestTurn() {
        int current = getTurnsRemaining();
        if (current == 0) {
            return null;
        }
        for (int ring = 0; ring < ringCount; ring++) {
            for (int direction = 1; direction >= -1; direction -= 2) {
                int[] next = applyEffect(offsets, getTurnEffect(ring, direction));
                if (distances[encode(next)] == current - 1) {
                    return new int[] {ring, direction};
                }
            }
        }
        return null;
    }

    private int[] applyEffect(int[] state, int[] effect) {
        int[] next = state.clone();
        for (int i = 0; i < ringCount; i++) {
            next[i] = Math.floorMod(next[i] + effect[i], POSITIONS);
        }
        return next;
    }

    private int encode(int[] state) {
        int code = 0;
        for (int i = ringCount - 1; i >= 0; i--) {
            code = code * POSITIONS + state[i];
        }
        return code;
    }

    private int[] decode(int code) {
        int[] state = new int[ringCount];
        for (int i = 0; i < ringCount; i++) {
            state[i] = code % POSITIONS;
            code /= POSITIONS;
        }
        return state;
    }

    // a breadth-first search out from the finished board: how many turns every reachable board is from being finished
    // (every turn can be undone by turning the other way, so the distance there is the same as the distance back)
    // boards that can't be reached are -1 and are never dealt
    private int[] computeDistances() {
        int stateCount = 1;
        for (int i = 0; i < ringCount; i++) {
            stateCount *= POSITIONS;
        }

        int[] result = new int[stateCount];
        Arrays.fill(result, -1);

        int[] queue = new int[stateCount];
        int head = 0;
        int tail = 0;
        result[0] = 0;
        queue[tail++] = 0;

        while (head < tail) {
            int code = queue[head++];
            int[] state = decode(code);
            for (int ring = 0; ring < ringCount; ring++) {
                for (int direction = -1; direction <= 1; direction += 2) {
                    int next = encode(applyEffect(state, getTurnEffect(ring, direction)));
                    if (result[next] == -1) {
                        result[next] = result[code] + 1;
                        queue[tail++] = next;
                    }
                }
            }
        }
        return result;
    }

    // how many turns a dealt board is from finished, so each difficulty takes about as long as its timer allows
    private int getMinScramble() {
        switch (difficulty) {
            case EASY: return 4;
            case MEDIUM: return 5;
            default: return 6;
        }
    }

    private int getMaxScramble() {
        switch (difficulty) {
            case EASY: return 6;
            case MEDIUM: return 8;
            default: return 9;
        }
    }

    // deals a new board: a random one that can be finished, a fair number of turns from finished
    private void scramble() {
        ArrayList<Integer> candidates = new ArrayList<>();
        int farthest = 0;
        for (int code = 0; code < distances.length; code++) {
            farthest = Math.max(farthest, distances[code]);
            if (distances[code] >= getMinScramble() && distances[code] <= getMaxScramble()) {
                candidates.add(code);
            }
        }
        // in case the rings can't be that far out, use the farthest boards there are
        if (candidates.isEmpty()) {
            for (int code = 0; code < distances.length; code++) {
                if (distances[code] == farthest) {
                    candidates.add(code);
                }
            }
        }

        int[] dealt = decode(candidates.get(random.nextInt(candidates.size())));
        for (int i = 0; i < ringCount; i++) {
            offsets[i] = dealt[i];
            visualTurns[i] = dealt[i];
            shownAngles[i] = dealt[i] * 45.0;
        }
    }

    // ---------------------------------------------------------------- PuzzleMinigame

    @Override
    public void update() {
        if (wrongTimer > 0) {
            wrongTimer--;
        }

        // the rings glide to their new positions
        for (int i = 0; i < ringCount; i++) {
            double target = visualTurns[i] * 45.0;
            shownAngles[i] += (target - shownAngles[i]) * 0.3;
            if (Math.abs(target - shownAngles[i]) < 0.5) {
                shownAngles[i] = target;
            }
        }

        // the song keeps playing unless the help page is open (or the puzzle is over)
        if (solved || failed || hintVisible) {
            return;
        }

        timeLeftFrames--;
        if (timeLeftFrames <= 0) {
            timeLeftFrames = 0;
            fail();
        }
    }

    // the song runs out: the clown jumps out, and the jukebox stays dead until it's closed
    private void fail() {
        failed = true;
        hintVisible = false;
        Jumpscare.play(Jumpscare.Type.CLOWN);
    }

    @Override
    public void onClick(int mouseX, int mouseY) {
        // once it's solved or the song has run out, only the close button (handled by PuzzleUI) does anything
        if (solved || failed) {
            return;
        }

        // check the hint plaque first
        if (isHintClick(mouseX, mouseY)) {
            hintVisible = !hintVisible;
            return;
        }

        // the help page covers the board, so nothing else can be pressed while it's open
        if (hintVisible) {
            return;
        }

        for (int ring = 0; ring < ringCount; ring++) {
            int rowY = getRowY(ring);
            if (isInside(mouseX, mouseY, TURN_LEFT_X, rowY, BUTTON_W, BUTTON_H)) {
                turnRing(ring, -1);
                return;
            }
            if (isInside(mouseX, mouseY, TURN_RIGHT_X, rowY, BUTTON_W, BUTTON_H)) {
                turnRing(ring, 1);
                return;
            }
        }

        if (isInside(mouseX, mouseY, PLAY_X, PLAY_Y, PLAY_W, PLAY_H)) {
            play();
        }
    }

    // the caller can use this to let clicks on the plaque through its insidePuzzle filter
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
        solved = false;
        failed = false;
        hintVisible = false;
        wrongTimer = 0;
        timeLeftFrames = timeLimitFrames;
        scramble();
    }

    // ---------------------------------------------------------------- getters (used by tests)

    public int getRingCount() {
        return ringCount;
    }

    public int getOffset(int ring) {
        return offsets[ring];
    }

    public int getTimeLimitFrames() {
        return timeLimitFrames;
    }

    public int getTimeLeftFrames() {
        return timeLeftFrames;
    }

    public boolean isFailed() {
        return failed;
    }

    public boolean isHintVisible() {
        return hintVisible;
    }

    public boolean isWrongFlashing() {
        return wrongTimer > 0;
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void draw(GraphicsHandler graphicsHandler) {
        Graphics2D g = graphicsHandler.getGraphics();
        Object previousAntialiasing = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // the jukebox's own artwork, drawn over PuzzleUI's plain panel (and its generic "PUZZLE" title)
        graphicsHandler.drawImage(PuzzleAssets.get(PANEL_IMAGE), PANEL_X, PANEL_Y, PANEL_W, PANEL_H);
        graphicsHandler.drawRectangle(PANEL_X, PANEL_Y, PANEL_W, PANEL_H, BORDER, 2);

        drawCentered(graphicsHandler, "THE JUKEBOX HYMN", CENTER_X, TITLE_Y, new Font("Serif", Font.BOLD, 17), GOLD);
        // the subtitle doubles as the wrong-answer message
        if (wrongTimer > 0) {
            drawCentered(graphicsHandler, "The hymn plays sour.", CENTER_X, SUBTITLE_Y,
                    new Font("Serif", Font.BOLD | Font.ITALIC, 12), WRONG);
        } else {
            drawCentered(graphicsHandler, "Rebuild the crucifix before the hymn ends", CENTER_X, SUBTITLE_Y,
                    new Font("Serif", Font.ITALIC, 11), LIGHT);
        }

        drawTimer(graphicsHandler);
        drawRecord(graphicsHandler, g);
        drawRingButtons(graphicsHandler, g);
        drawPlayButton(graphicsHandler);
        drawQuestionMark(graphicsHandler);

        if (hintVisible) {
            drawHelp(graphicsHandler);
        }

        if (failed) {
            drawFailed(graphicsHandler);
        }

        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, previousAntialiasing);
    }

    private void drawTimer(GraphicsHandler graphicsHandler) {
        boolean lowTime = timeLeftFrames <= LOW_TIME_FRAMES && !solved;
        Color timeColor = lowTime ? WRONG : LIGHT;

        drawCentered(graphicsHandler, hintVisible ? "THE HYMN WAITS" : "THE HYMN ENDS IN",
                TIMER_CENTER_X, TIMER_LABEL_Y, new Font("Serif", Font.BOLD, 11), GOLD);

        int seconds = (timeLeftFrames + FPS - 1) / FPS;
        String time = String.format("%d:%02d", seconds / 60, seconds % 60);
        drawCentered(graphicsHandler, time, TIMER_CENTER_X, TIMER_TIME_Y, new Font("Serif", Font.BOLD, 28), timeColor);
    }

    private int getRingOuterRadius(int ring) {
        double width = (RECORD_RADIUS - HUB_RADIUS) / (double) ringCount;
        return (int) Math.round(RECORD_RADIUS - ring * width);
    }

    private int getRingInnerRadius(int ring) {
        double width = (RECORD_RADIUS - HUB_RADIUS) / (double) ringCount;
        return (int) Math.round(RECORD_RADIUS - (ring + 1) * width);
    }

    // the crucifix's gold turns to blood as the song runs out (Grace's crucifix turning against her)
    private Color getPieceColor() {
        if (solved) {
            return LIGHT;
        }
        float remaining = timeLeftFrames / (float) timeLimitFrames;
        float corruption = 1f - remaining;
        return new Color(
                Math.round(GOLD.getRed() + (DEMONIC.getRed() - GOLD.getRed()) * corruption),
                Math.round(GOLD.getGreen() + (DEMONIC.getGreen() - GOLD.getGreen()) * corruption),
                Math.round(GOLD.getBlue() + (DEMONIC.getBlue() - GOLD.getBlue()) * corruption));
    }

    private void drawRecord(GraphicsHandler graphicsHandler, Graphics2D g) {
        Stroke previousStroke = g.getStroke();
        AffineTransform previousTransform = g.getTransform();

        // the rings, outermost first so each inner one is drawn over it
        Color edge = wrongTimer > 0 ? WRONG : BORDER;
        for (int ring = 0; ring < ringCount; ring++) {
            int radius = getRingOuterRadius(ring);
            g.setColor(ring % 2 == 0 ? RING_LIGHT : RING_DARK);
            g.fillOval(RECORD_X - radius, RECORD_Y - radius, radius * 2, radius * 2);
            g.setColor(edge);
            g.setStroke(new BasicStroke(ring == 0 ? 2f : 1f));
            g.drawOval(RECORD_X - radius, RECORD_Y - radius, radius * 2, radius * 2);
        }

        // the hub
        g.setColor(INNER);
        g.fillOval(RECORD_X - HUB_RADIUS, RECORD_Y - HUB_RADIUS, HUB_RADIUS * 2, HUB_RADIUS * 2);
        g.setColor(GOLD);
        g.setStroke(new BasicStroke(2f));
        g.drawOval(RECORD_X - HUB_RADIUS, RECORD_Y - HUB_RADIUS, HUB_RADIUS * 2, HUB_RADIUS * 2);
        g.fillOval(RECORD_X - 3, RECORD_Y - 3, 6, 6);

        // the eight positions, marked around the outside of the record
        g.setColor(BORDER);
        for (int position = 0; position < POSITIONS; position++) {
            g.setTransform(previousTransform);
            g.rotate(Math.toRadians(position * 45.0), RECORD_X, RECORD_Y);
            g.fillRect(RECORD_X - 1, RECORD_Y - RECORD_RADIUS - 5, 2, 4);
        }

        // each ring's grooves and its piece of the crucifix, turned to where the ring is
        Color pieceColor = getPieceColor();
        for (int ring = 0; ring < ringCount; ring++) {
            int outer = getRingOuterRadius(ring);
            int inner = getRingInnerRadius(ring);
            int middle = (outer + inner) / 2;

            g.setTransform(previousTransform);
            g.rotate(Math.toRadians(shownAngles[ring]), RECORD_X, RECORD_Y);

            // small notches at the other seven positions, so the player can count turns
            g.setColor(new Color(LIGHT.getRed(), LIGHT.getGreen(), LIGHT.getBlue(), 70));
            for (int position = 1; position < POSITIONS; position++) {
                AffineTransform ringTransform = g.getTransform();
                g.rotate(Math.toRadians(position * 45.0), RECORD_X, RECORD_Y);
                g.fillOval(RECORD_X - 2, RECORD_Y - middle - 2, 4, 4);
                g.setTransform(ringTransform);
            }

            // the piece: a length of the crucifix's upright...
            g.setColor(pieceColor);
            int pieceTop = (ring == 0) ? RECORD_Y - outer + 4 : RECORD_Y - outer;
            int pieceBottom = (ring == ringCount - 1) ? RECORD_Y - inner : RECORD_Y - inner + 1;
            g.fillRect(RECORD_X - 3, pieceTop, 6, pieceBottom - pieceTop);

            // ...and the second ring carries its crossbar
            if (ring == 1) {
                int crossbarY = RECORD_Y - outer + 4;
                g.fillRect(RECORD_X - 18, crossbarY, 36, 6);
            }
        }
        g.setTransform(previousTransform);

        // the tip of the artwork's needle over position 0 (the rings are drawn over the rest of it)
        Polygon needle = new Polygon(
                new int[] {RECORD_X - 4, RECORD_X + 4, RECORD_X},
                new int[] {RECORD_Y - RECORD_RADIUS - 6, RECORD_Y - RECORD_RADIUS - 6, RECORD_Y - RECORD_RADIUS + 10},
                3);
        g.setColor(GOLD);
        g.fillPolygon(needle);
        g.setColor(DARK);
        g.setStroke(new BasicStroke(1f));
        g.drawPolygon(needle);

        g.setStroke(previousStroke);
    }

    private int getRowY(int ring) {
        return ROW_TOP + ring * ROW_SPACING;
    }

    private void drawRingButtons(GraphicsHandler graphicsHandler, Graphics2D g) {
        int labelX = (TURN_LEFT_X + BUTTON_W + TURN_RIGHT_X) / 2;
        drawCentered(graphicsHandler, "RINGS", labelX, RINGS_LABEL_Y, new Font("Serif", Font.BOLD, 11), GOLD);

        for (int ring = 0; ring < ringCount; ring++) {
            int rowY = getRowY(ring);

            graphicsHandler.drawFilledRectangleWithBorder(TURN_LEFT_X, rowY, BUTTON_W, BUTTON_H, INNER, GOLD, 2);
            graphicsHandler.drawFilledRectangleWithBorder(TURN_RIGHT_X, rowY, BUTTON_W, BUTTON_H, INNER, GOLD, 2);

            // arrows drawn as triangles so they don't depend on the font having the glyphs
            int arrowY = rowY + BUTTON_H / 2;
            g.setColor(LIGHT);
            g.fillPolygon(
                    new int[] {TURN_LEFT_X + 17, TURN_LEFT_X + 17, TURN_LEFT_X + 8},
                    new int[] {arrowY - 6, arrowY + 6, arrowY},
                    3);
            g.fillPolygon(
                    new int[] {TURN_RIGHT_X + 9, TURN_RIGHT_X + 9, TURN_RIGHT_X + 18},
                    new int[] {arrowY - 6, arrowY + 6, arrowY},
                    3);

            drawCentered(graphicsHandler, RING_NAMES[ring], labelX, rowY + 18, new Font("Serif", Font.BOLD, 15), LIGHT);
        }
    }

    // PLAY is written in the frame under the record (the whole frame is the button)
    private void drawPlayButton(GraphicsHandler graphicsHandler) {
        drawCentered(graphicsHandler, wrongTimer > 0 ? "TRY AGAIN" : "PLAY", CENTER_X, PLAY_Y + 23,
                new Font("Serif", Font.BOLD, 17), wrongTimer > 0 ? WRONG : GOLD);
    }

    // the "?" in the artwork's bottom-left frame, where the other puzzles' panels have their hint plaque
    private void drawQuestionMark(GraphicsHandler graphicsHandler) {
        drawCentered(graphicsHandler, "?", QUESTION_CENTER_X, QUESTION_Y, new Font("Serif", Font.BOLD, 36),
                hintVisible ? LIGHT : GOLD);
    }

    private void drawHelp(GraphicsHandler graphicsHandler) {
        graphicsHandler.drawFilledRectangleWithBorder(HELP_X, HELP_Y, HELP_W, HELP_H, DARK, GOLD, 2);

        int left = HELP_X + 18;
        Font textFont = new Font("Serif", Font.PLAIN, 13);

        drawCentered(graphicsHandler, "THE JUKEBOX HYMN", CENTER_X, HELP_Y + 26, new Font("Serif", Font.BOLD, 18), GOLD);
        graphicsHandler.drawString("Her father hummed this hymn when he thought no one could hear.",
                left, HELP_Y + 50, new Font("Serif", Font.ITALIC, 13), LIGHT);

        graphicsHandler.drawString("Turn each ring with its arrows. Bring every gold piece up under",
                left, HELP_Y + 76, textFont, LIGHT);
        graphicsHandler.drawString("the needle until the crucifix stands whole, then press PLAY.",
                left, HELP_Y + 93, textFont, LIGHT);

        String linking = difficulty == PuzzleDifficulty.EASY
                ? "Careful: turning a ring drags the ring inside it along."
                : "Careful: turning a ring drags both of its neighbours along.";
        graphicsHandler.drawString(linking, left, HELP_Y + 110, textFont, LIGHT);
        graphicsHandler.drawString("If the hymn runs out, close the jukebox and try again.",
                left, HELP_Y + 127, textFont, LIGHT);

        drawCentered(graphicsHandler, getHintMessage(), CENTER_X, HELP_Y + 160, new Font("Serif", Font.BOLD, 14), GOLD);

        drawCentered(graphicsHandler, "The hymn waits while you read. Click ? to return.", CENTER_X, HELP_Y + 194,
                new Font("Serif", Font.ITALIC, 12), BORDER);
    }

    // a hint for the board as it is: one turn that gets closer, and how far there is to go
    public String getHintMessage() {
        int[] best = getBestTurn();
        if (best == null) {
            return "HINT: THE CRUCIFIX IS WHOLE - PRESS PLAY";
        }
        int turns = getTurnsRemaining();
        String direction = best[1] > 0 ? "RIGHT" : "LEFT";
        return "HINT: TURN RING " + RING_NAMES[best[0]] + " " + direction
                + " NEXT (" + turns + (turns == 1 ? " TURN" : " TURNS") + " LEFT)";
    }

    private void drawFailed(GraphicsHandler graphicsHandler) {
        graphicsHandler.drawFilledRectangle(PANEL_X + 2, PANEL_Y + 2, PANEL_W - 4, PANEL_H - 4, new Color(20, 0, 0, 185));

        int boxX = PANEL_X + 55;
        int boxY = PANEL_Y + 115;
        int boxW = PANEL_W - 110;
        int boxH = 125;
        graphicsHandler.drawFilledRectangleWithBorder(boxX, boxY, boxW, boxH, new Color(30, 25, 30), WRONG, 2);

        drawCentered(graphicsHandler, "THE MUSIC STOPS", CENTER_X, boxY + 52, new Font("Serif", Font.BOLD, 23), WRONG);
        drawCentered(graphicsHandler, "Something in the jukebox is laughing.", CENTER_X, boxY + 78,
                new Font("Serif", Font.ITALIC, 15), LIGHT);
        drawCentered(graphicsHandler, "Close the jukebox and try again.", CENTER_X, boxY + 102,
                new Font("Serif", Font.ITALIC, 15), new Color(185, 175, 160));
    }

    private void drawCentered(GraphicsHandler graphicsHandler, String text, int centerX, int y, Font font, Color color) {
        int textWidth = graphicsHandler.getGraphics().getFontMetrics(font).stringWidth(text);
        graphicsHandler.drawString(text, centerX - textWidth / 2, y, font, color);
    }
}
