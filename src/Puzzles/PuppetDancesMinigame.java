package Puzzles;

import Engine.Config;
import Engine.GraphicsHandler;
import Engine.ImageLoader;
import Engine.Jumpscare;
import Engine.SoundPlayer;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Composite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

// Puppet Dances: the Tenant's little theater. Wooden marionettes of everyone the house has trapped -- Grace, Dean,
// Mrs. Vale, the Tenant itself and the Necromancer -- perform a dance of one or more formations.
// The player watches the performance, then puts the puppets back where they stood, one formation at a time,
// and presses BOW. Each later formation starts from the one before, so only the puppets that changed need moving.
// A wrong bow snaps one of the marionette strings; when the last one snaps, Grace's puppet dances by itself and lunges
// (the PUPPET jumpscare), and the theater stays dark until it's closed and opened again (which starts a new attempt).
// A bow with puppets still in the wings isn't counted as wrong, so trying things out is never punished.
// EASY: 3 puppets, 4 spots, 2 formations (1 puppet moves between them), numbered spots, unlimited encores, 2 strings.
// MEDIUM: 4 puppets, 6 spots, 3 formations (1 puppet moves each time), 4 encores, 3 strings.
// HARD: 5 puppets, 8 spots, 4 formations (2 puppets move each time), faint spots, 3 encores, 4 strings.
// The "?" plaque opens the help page (instructions and a hint for the current stage) and pauses the performance.
public class PuppetDancesMinigame implements PuzzleMinigame {

    // the puppets, in the order they join as the difficulty goes up
    public static final String[] PUPPET_NAMES = {"Grace", "Dean", "Mrs. Vale", "The Tenant", "The Necromancer"};
    private static final String[] PUPPET_LETTERS = {"G", "D", "V", "T", "N"};
    public static final int GRACE = 0;

    // a puppet in the wings (not on the stage)
    public static final int WINGS = -1;

    private static final int MOVE_FRAMES = 35;       // gliding from one formation to the next in the performance
    private static final int CURTAIN_FRAMES = 30;    // the curtain dropping after the performance
    private static final int MESSAGE_FRAMES = 90;
    private static final int TREMBLE_FRAMES = 45;
    private static final int FAIL_DANCE_FRAMES = 45; // Grace's puppet dancing on its own before it lunges (0.75 s)
    public static final int UNLIMITED = -1;

    // sounds (in Resources/Audios); the solve itself uses PuzzleUI's PuzzleComplete.wav and the jumpscare its own scream
    private static final String BOW_SOUND = "puppetBow.wav";      // a formation is right
    private static final String SNAP_SOUND = "stringSnap.wav";    // a wrong bow snaps a string
    private static final String DANCE_SOUND = "puppetDance.wav";  // the last string snaps and Grace's puppet dances
    // the scream starts with the dance and carries on through the PUPPET jumpscare (which has no sound of its own)
    private static final String SCREAM_SOUND = "puppetScream.wav";
    private static final String CLACK_SOUND = "puppetClack.wav";  // picking up or setting down a puppet

    // the panel PuzzleUI opens the puzzle in (500x350 at 150, 100)
    private static final int PANEL_X = 150;
    private static final int PANEL_Y = 100;
    private static final int PANEL_W = 500;
    private static final int PANEL_H = 350;
    private static final int CENTER_X = 400;

    // everything below sits in the empty frames of the panel artwork (puppet_dances_panel.png, 1499x1049,
    // drawn by PuzzleUI at 500x350): screen = 150 + art x / 3, 100 + art y / 3

    // the stage opening (back wall and floor)
    private static final int STAGE_X = 303;
    private static final int STAGE_Y = 192;
    private static final int STAGE_W = 194;
    private static final int STAGE_H = 145;
    private static final int SPOT_MARGIN = 8;
    private static final int ONE_ROW_FOOT_Y = 318;
    private static final int BACK_ROW_FOOT_Y = 285;
    private static final int FRONT_ROW_FOOT_Y = 332;

    // the lower wings shelf under the stage: one slot per puppet
    private static final int WINGS_LEFT = 293;
    private static final int WINGS_SPACING = 54;
    private static final int WINGS_FOOT_Y = 405;

    // the puppets' drawn height (from the control bar to the feet)
    private static final int PUPPET_HEIGHT = 64;

    // the title strip
    private static final int TITLE_Y = 146;
    private static final int SUBTITLE_Y = 158;

    // the left frame (status) and the right frame (strings and encore)
    private static final int STATUS_X = 175;
    private static final int STATUS_Y = 180;
    private static final int STATUS_W = 92;
    private static final int SIDE_X = 532;
    private static final int SIDE_Y = 180;
    private static final int SIDE_W = 93;
    private static final int ENCORE_X = 540;
    private static final int ENCORE_Y = 294;
    private static final int ENCORE_W = 77;
    private static final int ENCORE_H = 32;

    // the BOW frame, bottom right
    private static final int BOW_X = 559;
    private static final int BOW_Y = 372;
    private static final int BOW_W = 67;
    private static final int BOW_H = 29;

    // the "?" frame in the bottom-left corner: the same click area as the other puzzles' hint plaques
    private static final int HINT_X = 110;
    private static final int HINT_Y = 365;
    private static final int HINT_WIDTH = 121;
    private static final int HINT_HEIGHT = 80;
    private static final int QUESTION_CENTER_X = 206;
    private static final int QUESTION_Y = 405;

    // the help page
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
    private static final Color CURTAIN = new Color(110, 18, 28);

    // placeholder puppet colours: clothes, then head/face
    private static final Color[] PUPPET_CLOTHES = {
        new Color(30, 28, 34),    // Grace: black dress
        new Color(110, 72, 44),   // Dean: brown coat
        new Color(92, 54, 110),   // Mrs. Vale: purple shawl
        new Color(14, 12, 16),    // the Tenant: black
        new Color(140, 24, 30)    // the Necromancer: red hood
    };
    private static final Color MASK = new Color(232, 222, 205);

    private enum State { PERFORMING, CURTAIN_DROP, PLAYING, FAIL_DANCE, FAILED }

    private final PuzzleDifficulty difficulty;
    private final Random random;

    private final int puppetCount;
    private final int rows;
    private final int columns;
    private final int formationCount;
    private final int movesBetweenFormations;
    private final int holdFrames;
    private final int maxEncores;
    private final int maxStrings;

    // formations[f][puppet] = the spot that puppet stands on in formation f
    private final int[][] formations;
    private final int[] placement;     // where the player has put each puppet (a spot, or WINGS)
    private int[] savedPlacement;      // the player's stage, kept while an encore plays

    private State state;
    private int stateFrame;
    private int animationFrame;
    private int currentFormation;
    private int selectedPuppet;
    private int stringsLeft;
    private int encoresLeft;
    private boolean hintVisible;
    private boolean solved;

    private String message;
    private Color messageColor;
    private int messageTimer;
    private boolean[] trembling;
    private int trembleTimer;

    public PuppetDancesMinigame(PuzzleConfig config) {
        this(config, new Random());
    }

    // the Random can be fixed so tests always get the same performance
    PuppetDancesMinigame(PuzzleConfig config, Random random) {
        this.difficulty = config.getDifficulty();
        this.random = random;

        switch (difficulty) {
            case EASY:
                puppetCount = 3;
                rows = 1;
                columns = 4;
                formationCount = 2;
                movesBetweenFormations = 1;
                holdFrames = 180;
                maxEncores = UNLIMITED;
                maxStrings = 2;
                break;
            case MEDIUM:
                puppetCount = 4;
                rows = 2;
                columns = 3;
                formationCount = 3;
                movesBetweenFormations = 1;
                holdFrames = 135;
                maxEncores = 4;
                maxStrings = 3;
                break;
            case HARD:
                puppetCount = 5;
                rows = 2;
                columns = 4;
                formationCount = 4;
                movesBetweenFormations = 2;
                holdFrames = 105;
                maxEncores = 3;
                maxStrings = 4;
                break;
            default:
                throw new IllegalArgumentException("Unknown difficulty");
        }

        formations = new int[formationCount][puppetCount];
        placement = new int[puppetCount];
        trembling = new boolean[puppetCount];

        reset();
    }

    // ---------------------------------------------------------------- the choreography

    // deals a new performance: a random first formation, then each next one moves some of the puppets to new spots
    private void choreograph() {
        int spotCount = getSpotCount();

        ArrayList<Integer> spots = new ArrayList<>();
        for (int spot = 0; spot < spotCount; spot++) {
            spots.add(spot);
        }
        Collections.shuffle(spots, random);
        for (int puppet = 0; puppet < puppetCount; puppet++) {
            formations[0][puppet] = spots.get(puppet);
        }

        for (int f = 1; f < formationCount; f++) {
            formations[f] = nextFormation(formations[f - 1]);
        }
    }

    // the formation after this one: exactly movesBetweenFormations puppets move, each to a new spot
    private int[] nextFormation(int[] previous) {
        int spotCount = getSpotCount();
        int movers = movesBetweenFormations;

        while (true) {
            ArrayList<Integer> puppets = new ArrayList<>();
            for (int puppet = 0; puppet < puppetCount; puppet++) {
                puppets.add(puppet);
            }
            Collections.shuffle(puppets, random);
            ArrayList<Integer> moving = new ArrayList<>(puppets.subList(0, movers));

            // the movers can go to any empty spot or to a spot another mover leaves
            boolean[] taken = new boolean[spotCount];
            for (int puppet = 0; puppet < puppetCount; puppet++) {
                if (!moving.contains(puppet)) {
                    taken[previous[puppet]] = true;
                }
            }
            ArrayList<Integer> free = new ArrayList<>();
            for (int spot = 0; spot < spotCount; spot++) {
                if (!taken[spot]) {
                    free.add(spot);
                }
            }
            Collections.shuffle(free, random);

            int[] next = previous.clone();
            boolean everyMoverMoved = true;
            for (int i = 0; i < moving.size(); i++) {
                int puppet = moving.get(i);
                next[puppet] = free.get(i);
                if (next[puppet] == previous[puppet]) {
                    everyMoverMoved = false;
                }
            }
            if (everyMoverMoved) {
                return next;
            }
        }
    }

    // ---------------------------------------------------------------- the player's moves

    // puts a puppet on a spot (or in the WINGS); a puppet already on that spot swaps to where this one came from
    public void placePuppet(int puppet, int spot) {
        if (state != State.PLAYING || puppet < 0 || puppet >= puppetCount || spot < WINGS || spot >= getSpotCount()) {
            return;
        }
        int from = placement[puppet];
        if (spot != WINGS) {
            for (int other = 0; other < puppetCount; other++) {
                if (other != puppet && placement[other] == spot) {
                    placement[other] = from;
                }
            }
        }
        placement[puppet] = spot;
        trembleTimer = 0;
    }

    // BOW: checks the stage against the current formation
    public void bow() {
        if (state != State.PLAYING || solved) {
            return;
        }

        for (int puppet = 0; puppet < puppetCount; puppet++) {
            if (placement[puppet] == WINGS) {
                showMessage("Every puppet must take the stage.", LIGHT);
                return;
            }
        }

        int[] target = formations[currentFormation];
        if (Arrays.equals(placement, target)) {
            selectedPuppet = WINGS;
            if (currentFormation == formationCount - 1) {
                // the last bow: PuzzleUI plays the usual completion sound
                solved = true;
                showMessage("The puppets take their final bow.", GOLD);
            } else {
                currentFormation++;
                SoundPlayer.play(BOW_SOUND);
                showMessage("The puppets bow. Now formation " + (currentFormation + 1) + ".", GOLD);
            }
            return;
        }

        // a wrong bow snaps a string
        stringsLeft--;
        selectedPuppet = WINGS;
        SoundPlayer.play(SNAP_SOUND);
        if (stringsLeft <= 0) {
            stringsLeft = 0;
            state = State.FAIL_DANCE;
            stateFrame = 0;
            SoundPlayer.play(SCREAM_SOUND);
            SoundPlayer.play(DANCE_SOUND);
            hintVisible = false;
            messageTimer = 0;
            return;
        }

        int correct = getPuppetsInPlace();
        switch (difficulty) {
            case EASY:
                for (int puppet = 0; puppet < puppetCount; puppet++) {
                    trembling[puppet] = placement[puppet] != target[puppet];
                }
                trembleTimer = TREMBLE_FRAMES;
                showMessage("A string snaps. The trembling puppets are wrong.", WRONG);
                break;
            case MEDIUM:
                showMessage("A string snaps. " + correct + " of " + puppetCount + " puppets are in place.", WRONG);
                break;
            default:
                showMessage("A string snaps. The puppets are wrong.", WRONG);
        }
    }

    // ENCORE: the performance plays again, then the player's stage comes back as it was
    public void encore() {
        if (state != State.PLAYING || encoresLeft == 0) {
            return;
        }
        if (encoresLeft > 0) {
            encoresLeft--;
        }
        savedPlacement = placement.clone();
        selectedPuppet = WINGS;
        startPerformance();
    }

    private void startPerformance() {
        state = State.PERFORMING;
        stateFrame = 0;
        messageTimer = 0;
        trembleTimer = 0;
    }

    private void showMessage(String text, Color color) {
        message = text;
        messageColor = color;
        messageTimer = MESSAGE_FRAMES;
    }

    // how many puppets stand where the current formation wants them
    public int getPuppetsInPlace() {
        int correct = 0;
        for (int puppet = 0; puppet < puppetCount; puppet++) {
            if (placement[puppet] == formations[currentFormation][puppet]) {
                correct++;
            }
        }
        return correct;
    }

    // ---------------------------------------------------------------- PuzzleMinigame

    @Override
    public void update() {
        // the help page pauses the performance, the dance and the puppets' swaying
        if (hintVisible) {
            return;
        }

        animationFrame++;
        if (messageTimer > 0) {
            messageTimer--;
        }
        if (trembleTimer > 0) {
            trembleTimer--;
        }

        switch (state) {
            case PERFORMING:
                stateFrame++;
                if (stateFrame >= formationCount * (MOVE_FRAMES + holdFrames)) {
                    state = State.CURTAIN_DROP;
                    stateFrame = 0;
                }
                break;
            case CURTAIN_DROP:
                stateFrame++;
                if (stateFrame >= CURTAIN_FRAMES) {
                    state = State.PLAYING;
                    stateFrame = 0;
                    if (savedPlacement != null) {
                        System.arraycopy(savedPlacement, 0, placement, 0, puppetCount);
                        savedPlacement = null;
                    }
                }
                break;
            case FAIL_DANCE:
                stateFrame++;
                if (stateFrame >= FAIL_DANCE_FRAMES) {
                    state = State.FAILED;
                    Jumpscare.play(Jumpscare.Type.PUPPET);
                }
                break;
            default:
                break;
        }
    }

    @Override
    public void onClick(int mouseX, int mouseY) {
        // once it's solved or the show has ended badly, only the close button (handled by PuzzleUI) does anything
        if (solved || state == State.FAIL_DANCE || state == State.FAILED) {
            return;
        }

        if (isHintClick(mouseX, mouseY)) {
            hintVisible = !hintVisible;
            return;
        }

        // the help page covers the stage, and nothing can be moved while the puppets perform
        if (hintVisible || state != State.PLAYING) {
            return;
        }

        if (isInside(mouseX, mouseY, BOW_X, BOW_Y, BOW_W, BOW_H)) {
            bow();
            return;
        }
        if (isInside(mouseX, mouseY, ENCORE_X, ENCORE_Y, ENCORE_W, ENCORE_H)) {
            encore();
            return;
        }

        // a spot on the stage (with or without a puppet on it)
        for (int spot = 0; spot < getSpotCount(); spot++) {
            if (isInside(mouseX, mouseY, getSpotX(spot) - getSpotHalfWidth(), getSpotFootY(spot) - getSpotReach(),
                    getSpotHalfWidth() * 2, getSpotReach() + 8)) {
                clickSpot(spot);
                return;
            }
        }

        // a puppet in the wings, or the wings themselves
        for (int puppet = 0; puppet < puppetCount; puppet++) {
            if (isInside(mouseX, mouseY, getWingsX(puppet) - 24, WINGS_FOOT_Y - PUPPET_HEIGHT, 48, PUPPET_HEIGHT + 8)) {
                clickWings(puppet);
                return;
            }
        }
    }

    private void clickSpot(int spot) {
        int occupant = getPuppetOn(spot);
        if (occupant != WINGS || selectedPuppet != WINGS) {
            SoundPlayer.play(CLACK_SOUND);
        }
        if (selectedPuppet == WINGS) {
            // pick up the puppet standing here
            selectedPuppet = occupant;
            return;
        }
        if (occupant == selectedPuppet) {
            selectedPuppet = WINGS; // put it back down where it was
            return;
        }
        placePuppet(selectedPuppet, spot);
        selectedPuppet = WINGS;
    }

    private void clickWings(int slotPuppet) {
        boolean slotHasPuppet = placement[slotPuppet] == WINGS;
        if (slotHasPuppet || selectedPuppet != WINGS) {
            SoundPlayer.play(CLACK_SOUND);
        }
        if (selectedPuppet != WINGS && placement[selectedPuppet] != WINGS) {
            // send the puppet that's held back to the wings
            placePuppet(selectedPuppet, WINGS);
            selectedPuppet = WINGS;
        } else if (slotHasPuppet) {
            // pick up (or put down) the puppet waiting here
            selectedPuppet = selectedPuppet == slotPuppet ? WINGS : slotPuppet;
        }
    }

    private int getPuppetOn(int spot) {
        for (int puppet = 0; puppet < puppetCount; puppet++) {
            if (placement[puppet] == spot) {
                return puppet;
            }
        }
        return WINGS;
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
        hintVisible = false;
        currentFormation = 0;
        selectedPuppet = WINGS;
        stringsLeft = maxStrings;
        encoresLeft = maxEncores;
        savedPlacement = null;
        messageTimer = 0;
        trembleTimer = 0;
        animationFrame = 0;
        Arrays.fill(placement, WINGS);
        choreograph();
        startPerformance();
    }

    // ---------------------------------------------------------------- getters (used by tests)

    public int getPuppetCount() { return puppetCount; }
    public int getSpotCount() { return rows * columns; }
    public int getFormationCount() { return formationCount; }
    public int[] getFormation(int f) { return formations[f].clone(); }
    public int getPlacement(int puppet) { return placement[puppet]; }
    public int getCurrentFormation() { return currentFormation; }
    public int getStringsLeft() { return stringsLeft; }
    public int getEncoresLeft() { return encoresLeft; }
    public int getSelectedPuppet() { return selectedPuppet; }
    public boolean isHintVisible() { return hintVisible; }
    public boolean isPerforming() { return state == State.PERFORMING || state == State.CURTAIN_DROP; }
    public boolean isPlayerTurn() { return state == State.PLAYING; }
    public boolean isFailing() { return state == State.FAIL_DANCE; }
    public boolean isFailed() { return state == State.FAILED; }
    public String getMessage() { return messageTimer > 0 ? message : null; }
    public int getPerformanceFrames() { return formationCount * (MOVE_FRAMES + holdFrames) + CURTAIN_FRAMES; }
    public int getFailDanceFrames() { return FAIL_DANCE_FRAMES; }

    // screen positions, so tests can click exactly where a player would
    public int getSpotX(int spot) {
        int column = spot % columns;
        double columnWidth = (STAGE_W - 2 * SPOT_MARGIN) / (double) columns;
        return (int) Math.round(STAGE_X + SPOT_MARGIN + (column + 0.5) * columnWidth);
    }

    public int getSpotFootY(int spot) {
        if (rows == 1) {
            return ONE_ROW_FOOT_Y;
        }
        return spot / columns == 0 ? BACK_ROW_FOOT_Y : FRONT_ROW_FOOT_Y;
    }

    public int getWingsX(int puppet) {
        return WINGS_LEFT + puppet * WINGS_SPACING;
    }

    public int getWingsFootY() { return WINGS_FOOT_Y; }

    private int getSpotHalfWidth() {
        double columnWidth = (STAGE_W - 2 * SPOT_MARGIN) / (double) columns;
        return (int) Math.min(26, columnWidth / 2 - 2);
    }

    // how far above its mark a spot can be clicked: the puppet's body, without reaching into the row behind
    private int getSpotReach() {
        return rows == 1 ? PUPPET_HEIGHT : 38;
    }

    // ---------------------------------------------------------------- hints

    public String getHintMessage() {
        if (state != State.PLAYING) {
            return "HINT: WATCH WHERE EACH PUPPET STOPS";
        }
        int[] target = formations[currentFormation];
        int wrong = 0;
        int firstWrong = WINGS;
        for (int puppet = 0; puppet < puppetCount; puppet++) {
            if (placement[puppet] != target[puppet]) {
                wrong++;
                if (firstWrong == WINGS) {
                    firstWrong = puppet;
                }
            }
        }
        if (wrong == 0) {
            return "HINT: THE STAGE IS SET - PRESS BOW";
        }
        switch (difficulty) {
            case EASY:
                return "HINT: " + PUPPET_NAMES[firstWrong].toUpperCase() + " BELONGS ON SPOT " + (target[firstWrong] + 1);
            case MEDIUM:
                return "HINT: " + PUPPET_NAMES[firstWrong].toUpperCase() + " IS OUT OF PLACE";
            default:
                return "HINT: " + wrong + (wrong == 1 ? " PUPPET IS" : " PUPPETS ARE") + " OUT OF PLACE";
        }
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void draw(GraphicsHandler graphicsHandler) {
        Graphics2D g = graphicsHandler.getGraphics();
        Object previousAntialiasing = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        Stroke previousStroke = g.getStroke();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // PuzzleUI draws the panel artwork (puppet_dances_panel.png) behind this, as it does for the other puzzles
        drawCentered(graphicsHandler, "THE TENANT'S LITTLE THEATER", CENTER_X, TITLE_Y, new Font("Serif", Font.BOLD, 14), GOLD);
        // the subtitle doubles as the feedback line
        if (messageTimer > 0) {
            drawCentered(graphicsHandler, message, CENTER_X, SUBTITLE_Y, new Font("Serif", Font.BOLD | Font.ITALIC, 10), messageColor);
        } else {
            drawCentered(graphicsHandler, "\"Don't be tricked by the human face.\"", CENTER_X, SUBTITLE_Y,
                    new Font("Serif", Font.ITALIC, 11), LIGHT);
        }

        drawStatus(graphicsHandler);
        drawStage(graphicsHandler, g);
        drawSide(graphicsHandler, g);
        drawPuppets(graphicsHandler, g);
        drawCurtainDrop(graphicsHandler);
        drawBow(graphicsHandler);
        drawQuestionMark(graphicsHandler);

        if (hintVisible) {
            drawHelp(graphicsHandler);
        }
        if (state == State.FAILED) {
            drawFailed(graphicsHandler);
        }

        g.setStroke(previousStroke);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, previousAntialiasing);
    }

    private void drawStatus(GraphicsHandler graphicsHandler) {
        int centerX = STATUS_X + STATUS_W / 2;
        Font small = new Font("Serif", Font.BOLD, 11);
        Font big = new Font("Serif", Font.BOLD, 14);

        if (state == State.PERFORMING || state == State.CURTAIN_DROP) {
            Font watch = new Font("Serif", Font.BOLD, 12);
            drawCentered(graphicsHandler, "WATCH THE", centerX, STATUS_Y + 30, watch, GOLD);
            drawCentered(graphicsHandler, "PERFORMANCE", centerX, STATUS_Y + 50, watch, GOLD);
            int shown = Math.min(formationCount, stateFrame / (MOVE_FRAMES + holdFrames) + 1);
            if (state == State.CURTAIN_DROP) {
                shown = formationCount;
            }
            drawCentered(graphicsHandler, "Formation " + shown + " of " + formationCount, centerX, STATUS_Y + 80, small, LIGHT);
            if (hintVisible) {
                drawCentered(graphicsHandler, "(paused)", centerX, STATUS_Y + 100, small, BORDER);
            }
        } else {
            drawCentered(graphicsHandler, "YOUR TURN", centerX, STATUS_Y + 30, big, LIGHT);
            drawCentered(graphicsHandler, "FORMATION", centerX, STATUS_Y + 58, small, GOLD);
            drawCentered(graphicsHandler, (currentFormation + 1) + " OF " + formationCount, centerX, STATUS_Y + 80,
                    new Font("Serif", Font.BOLD, 20), GOLD);
        }

        if (selectedPuppet != WINGS) {
            drawCentered(graphicsHandler, "Holding:", centerX, STATUS_Y + 122, new Font("Serif", Font.ITALIC, 11), BORDER);
            drawCentered(graphicsHandler, PUPPET_NAMES[selectedPuppet], centerX, STATUS_Y + 138,
                    new Font("Serif", Font.BOLD, 11), LIGHT);
        }
    }

    // the stage itself is in the panel artwork; the code only marks the spots on its floor
    private void drawStage(GraphicsHandler graphicsHandler, Graphics2D g) {
        // the marked spots: numbered on easy, plain on medium, faint on hard
        int alpha = difficulty == PuzzleDifficulty.HARD ? 70 : (difficulty == PuzzleDifficulty.MEDIUM ? 150 : 230);
        Color mark = new Color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), alpha);
        for (int spot = 0; spot < getSpotCount(); spot++) {
            int x = getSpotX(spot);
            int y = getSpotFootY(spot);
            g.setColor(mark);
            g.setStroke(new BasicStroke(difficulty == PuzzleDifficulty.HARD ? 1f : 2f));
            g.drawOval(x - 16, y - 5, 32, 10);
            if (difficulty == PuzzleDifficulty.EASY) {
                drawCentered(graphicsHandler, String.valueOf(spot + 1), x, y + 16, new Font("Serif", Font.BOLD, 11), LIGHT);
            }
        }
    }

    private void drawSide(GraphicsHandler graphicsHandler, Graphics2D g) {
        int centerX = SIDE_X + SIDE_W / 2;
        drawCentered(graphicsHandler, "STRINGS", centerX, SIDE_Y + 20, new Font("Serif", Font.BOLD, 12), GOLD);

        // one marionette string per wrong bow allowed: whole ones hang straight, snapped ones dangle
        int spacing = 16;
        int left = centerX - (maxStrings - 1) * spacing / 2;
        g.setStroke(new BasicStroke(2f));
        for (int i = 0; i < maxStrings; i++) {
            int x = left + i * spacing;
            if (i < stringsLeft) {
                g.setColor(LIGHT);
                g.drawLine(x, SIDE_Y + 32, x, SIDE_Y + 96);
                g.setColor(GOLD);
                g.fillOval(x - 3, SIDE_Y + 94, 6, 6);
            } else {
                g.setColor(WRONG);
                g.drawLine(x, SIDE_Y + 32, x + 3, SIDE_Y + 52);
                g.drawLine(x - 2, SIDE_Y + 80, x, SIDE_Y + 96);
            }
        }

        boolean canEncore = state == State.PLAYING && encoresLeft != 0;
        graphicsHandler.drawFilledRectangleWithBorder(ENCORE_X, ENCORE_Y, ENCORE_W, ENCORE_H,
                canEncore ? INNER : DARK, canEncore ? GOLD : BORDER, 2);
        drawCentered(graphicsHandler, "ENCORE", centerX, ENCORE_Y + 16, new Font("Serif", Font.BOLD, 13),
                canEncore ? LIGHT : BORDER);
        String left2 = encoresLeft == UNLIMITED ? "unlimited" : encoresLeft + " left";
        drawCentered(graphicsHandler, left2, centerX, ENCORE_Y + 29, new Font("Serif", Font.ITALIC, 11),
                canEncore ? GOLD : BORDER);
    }

    // where a puppet is drawn right now: gliding through the performance, or where the player has put it
    private double[] getPuppetPosition(int puppet) {
        if (state == State.PERFORMING || state == State.CURTAIN_DROP) {
            int perFormation = MOVE_FRAMES + holdFrames;
            int frame = state == State.CURTAIN_DROP ? formationCount * perFormation - 1 : stateFrame;
            int f = Math.min(formationCount - 1, frame / perFormation);
            int within = frame - f * perFormation;
            double[] to = spotPosition(formations[f][puppet]);
            double[] from = f == 0 ? wingsPosition(puppet) : spotPosition(formations[f - 1][puppet]);
            if (within >= MOVE_FRAMES) {
                return to;
            }
            double t = within / (double) MOVE_FRAMES;
            t = t * t * (3 - 2 * t); // ease in and out
            return new double[] {from[0] + (to[0] - from[0]) * t, from[1] + (to[1] - from[1]) * t};
        }
        return placement[puppet] == WINGS ? wingsPosition(puppet) : spotPosition(placement[puppet]);
    }

    private double[] spotPosition(int spot) {
        return new double[] {getSpotX(spot), getSpotFootY(spot)};
    }

    private double[] wingsPosition(int puppet) {
        return new double[] {getWingsX(puppet), WINGS_FOOT_Y};
    }

    private void drawPuppets(GraphicsHandler graphicsHandler, Graphics2D g) {
        // back row first, so the front row stands in front of it
        Integer[] order = new Integer[puppetCount];
        for (int i = 0; i < puppetCount; i++) {
            order[i] = i;
        }
        double[][] positions = new double[puppetCount][];
        for (int puppet = 0; puppet < puppetCount; puppet++) {
            positions[puppet] = getPuppetPosition(puppet);
        }
        Arrays.sort(order, (a, b) -> Double.compare(positions[a][1], positions[b][1]));

        for (int puppet : order) {
            double x = positions[puppet][0];
            double y = positions[puppet][1];
            double sway = Math.sin((animationFrame + puppet * 17) / 14.0) * 2.0;
            double scale = 1.0;
            boolean limp = false;

            if (state == State.FAIL_DANCE || state == State.FAILED) {
                if (puppet == GRACE) {
                    // dancing on its own: jerking side to side and bouncing, then lunging at the player
                    // (growing faster and faster) right up to the cut to the full-screen jumpscare
                    double progress = Math.min(1.0, stateFrame / (double) FAIL_DANCE_FRAMES);
                    sway = Math.sin(stateFrame * 1.3) * 10 * (1 + progress);
                    y -= Math.abs(Math.sin(stateFrame * 0.7)) * 12 * (1 - progress);
                    y += progress * progress * 60;
                    scale = 1.0 + progress * progress * 2.2;
                } else {
                    limp = true;
                    sway = 0;
                }
            }
            if (trembleTimer > 0 && trembling[puppet]) {
                sway = Math.sin(animationFrame * 1.7) * 3;
            }

            boolean selected = puppet == selectedPuppet;
            boolean red = trembleTimer > 0 && trembling[puppet];
            boolean possessed = puppet == GRACE && (state == State.FAIL_DANCE || state == State.FAILED);
            BufferedImage image = getPuppetImage(puppet, possessed);
            if (image != null) {
                drawPuppetImage(graphicsHandler, g, puppet, image, x + sway, y - (selected ? 4 : 0), scale, selected, red, limp);
            } else {
                // no artwork for this puppet yet: the code-drawn placeholder, sized like the artwork
                drawPuppet(graphicsHandler, g, puppet, x + sway, y - (selected ? 4 : 0), scale * PUPPET_HEIGHT / 63.0,
                        selected, red, limp);
            }
        }
    }

    // ---------------------------------------------------------------- puppet artwork

    private static final String PUPPET_FOLDER = "PuppetDances/";
    private static final String[] PUPPET_FILES = {
        "puppet_grace.png", "puppet_dean.png", "puppet_vale.png", "puppet_tenant.png", "puppet_necromancer.png"
    };
    private static final String POSSESSED_FILE = "puppet_grace_possessed.png";

    // the puppet's artwork, or null if that file hasn't been added yet (so a missing image never stops the game)
    private static BufferedImage getPuppetImage(int puppet, boolean possessed) {
        String file = possessed ? POSSESSED_FILE : PUPPET_FILES[puppet];
        if (!new File(Config.RESOURCES_PATH + "Puzzles/" + PUPPET_FOLDER + file).exists()) {
            return possessed ? getPuppetImage(puppet, false) : null;
        }
        // loaded with their transparency (PuzzleAssets drops it), once each
        return PUPPET_IMAGES.computeIfAbsent(file, name -> ImageLoader.loadWithAlpha("Puzzles/" + PUPPET_FOLDER + name));
    }

    private static final Map<String, BufferedImage> PUPPET_IMAGES = new HashMap<>();

    // a puppet's artwork, standing with the bottom-middle of its feet on (footX, footY)
    private void drawPuppetImage(GraphicsHandler graphicsHandler, Graphics2D g, int puppet, BufferedImage image,
                                 double footX, double footY, double scale, boolean selected, boolean red, boolean limp) {
        int height = (int) Math.round(PUPPET_HEIGHT * scale);
        int width = (int) Math.round(height * image.getWidth() / (double) image.getHeight());
        int x = (int) Math.round(footX);
        int y = (int) Math.round(footY);

        // a glow on the floor under the puppet that's held (gold) or wrong (red)
        if (selected || red) {
            Color glow = red ? WRONG : GOLD;
            g.setColor(new Color(glow.getRed(), glow.getGreen(), glow.getBlue(), 150));
            g.fillOval(x - width / 2 - 3, y - 5, width + 6, 10);
            g.setColor(glow);
            g.setStroke(new BasicStroke(1.5f));
            g.drawOval(x - width / 2 - 3, y - 5, width + 6, 10);
        }

        AffineTransform previousTransform = g.getTransform();
        Composite previousComposite = g.getComposite();
        if (limp) {
            // the others hang lifeless from their control bars while Grace's puppet dances
            g.rotate(Math.toRadians(puppet % 2 == 0 ? 9 : -9), x, y - height);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.6f));
        }
        Object previousInterpolation = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(image, x - width / 2, y - height, width, height, null);
        if (previousInterpolation != null) {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, previousInterpolation);
        }
        g.setComposite(previousComposite);
        g.setTransform(previousTransform);

        // its initial underneath, matching the legend on the help page
        drawCentered(graphicsHandler, PUPPET_LETTERS[puppet], x, y + 9, new Font("Serif", Font.BOLD, 9),
                selected ? GOLD : (red ? WRONG : BORDER));
    }

    // a placeholder marionette: control bar and strings, a painted mask with the same smile as all the others,
    // clothes in the character's colour and one telling detail, and its initial underneath
    private void drawPuppet(GraphicsHandler graphicsHandler, Graphics2D g, int puppet, double footX, double footY,
                            double scale, boolean selected, boolean red, boolean limp) {
        int x = (int) Math.round(footX);
        int y = (int) Math.round(footY);
        int tall = puppet == 3 ? 6 : 0; // the Tenant stands taller than the rest
        int s = (int) Math.round(10 * scale);
        int headR = (int) Math.round(7 * scale);
        int headY = y - (int) Math.round((40 + tall) * scale);
        int shoulderY = headY + headR + 2;
        int hipY = y - (int) Math.round(14 * scale);
        int tilt = limp ? 6 : 0;

        Color outline = red ? WRONG : (selected ? GOLD : new Color(20, 14, 18));

        // control bar and strings
        int barY = headY - headR - (int) Math.round(16 * scale);
        g.setStroke(new BasicStroke(1f));
        g.setColor(new Color(LIGHT.getRed(), LIGHT.getGreen(), LIGHT.getBlue(), limp ? 60 : 140));
        boolean cut = state == State.FAIL_DANCE || state == State.FAILED;
        if (!cut || puppet != GRACE) {
            g.drawLine(x - s, barY, x - s - 2, shoulderY + 10);
            g.drawLine(x + s, barY, x + s + 2, shoulderY + 10);
            g.drawLine(x, barY, x + tilt, headY - headR);
            g.setColor(new Color(120, 80, 50));
            g.setStroke(new BasicStroke(2f));
            g.drawLine(x - s - 2, barY, x + s + 2, barY);
        }

        // legs
        g.setStroke(new BasicStroke((float) (2.5 * scale)));
        g.setColor(new Color(60, 40, 30));
        g.drawLine(x - 3 + tilt, hipY, x - 5 + tilt, y);
        g.drawLine(x + 3 + tilt, hipY, x + 5 + tilt, y);

        // body
        int bodyW = (int) Math.round(14 * scale);
        g.setColor(PUPPET_CLOTHES[puppet]);
        g.fillRoundRect(x - bodyW / 2 + tilt, shoulderY, bodyW, hipY - shoulderY + 2, 4, 4);
        if (puppet == 0) {
            // Grace's dress flares out
            g.fillPolygon(new int[] {x - bodyW / 2 + tilt, x + bodyW / 2 + tilt, x + bodyW / 2 + 4 + tilt, x - bodyW / 2 - 4 + tilt},
                    new int[] {hipY - 6, hipY - 6, hipY + 4, hipY + 4}, 4);
        }
        g.setColor(outline);
        g.setStroke(new BasicStroke(selected || red ? 2f : 1f));
        g.drawRoundRect(x - bodyW / 2 + tilt, shoulderY, bodyW, hipY - shoulderY + 2, 4, 4);

        // arms
        g.setStroke(new BasicStroke((float) (2 * scale)));
        g.setColor(PUPPET_CLOTHES[puppet].brighter());
        g.drawLine(x - bodyW / 2 + tilt, shoulderY + 2, x - s - 2 + tilt, shoulderY + 10);
        g.drawLine(x + bodyW / 2 + tilt, shoulderY + 2, x + s + 2 + tilt, shoulderY + 10);

        // head: a painted mask (the Tenant's is black)
        int headX = x + tilt * 2;
        g.setColor(puppet == 3 ? new Color(10, 8, 10) : MASK);
        g.fillOval(headX - headR, headY - headR, headR * 2, headR * 2);
        g.setColor(outline);
        g.setStroke(new BasicStroke(selected || red ? 2f : 1f));
        g.drawOval(headX - headR, headY - headR, headR * 2, headR * 2);

        // each puppet's telling detail
        switch (puppet) {
            case 0: // Grace: dyed-black hair and her gold crucifix
                g.setColor(new Color(12, 10, 14));
                g.fillArc(headX - headR - 1, headY - headR - 2, headR * 2 + 2, headR * 2, 0, 180);
                g.fillRect(headX - headR - 1, headY - 2, 3, (int) Math.round(10 * scale));
                g.fillRect(headX + headR - 2, headY - 2, 3, (int) Math.round(10 * scale));
                g.setColor(cut ? WRONG : GOLD);
                g.fillRect(x - 1 + tilt, shoulderY + 3, 2, (int) Math.round(8 * scale));
                g.fillRect(x - 3 + tilt, shoulderY + 5, 6, 2);
                break;
            case 1: // Dean: the leather book under his arm
                g.setColor(new Color(70, 40, 24));
                g.fillRect(x + bodyW / 2 - 1 + tilt, shoulderY + 6, 6, 8);
                break;
            case 2: // Mrs. Vale: grey hair in a bun, shawl
                g.setColor(new Color(150, 150, 150));
                g.fillOval(headX - 4, headY - headR - 5, 8, 6);
                g.setColor(new Color(130, 90, 150));
                g.fillPolygon(new int[] {x - bodyW / 2 - 2 + tilt, x + bodyW / 2 + 2 + tilt, x + tilt},
                        new int[] {shoulderY, shoulderY, shoulderY + 10}, 3);
                break;
            case 4: // the Necromancer: a red hood
                g.setColor(PUPPET_CLOTHES[4]);
                g.fillPolygon(new int[] {headX - headR - 2, headX + headR + 2, headX},
                        new int[] {headY + 2, headY + 2, headY - headR - 8}, 3);
                break;
            default:
                break;
        }

        // the same painted smile on every face (the Necromancer's eyes glow red)
        g.setStroke(new BasicStroke(1f));
        g.setColor(puppet == 4 ? new Color(230, 30, 30) : new Color(20, 14, 18));
        if (puppet != 3) {
            g.fillOval(headX - 3, headY - 2, 2, 2);
            g.fillOval(headX + 1, headY - 2, 2, 2);
        }
        g.setColor(puppet == 3 ? new Color(230, 222, 205) : new Color(150, 30, 35));
        int smile = (int) Math.round((cut && puppet == GRACE ? 9 : 6) * scale);
        g.drawArc(headX - smile / 2, headY - 1, smile, (int) Math.round(5 * scale), 180, 180);

        // its initial underneath, so the placeholders can be told apart
        drawCentered(graphicsHandler, PUPPET_LETTERS[puppet], x, y + 12, new Font("Serif", Font.BOLD, 10),
                selected ? GOLD : BORDER);
    }

    // after the performance the curtain drops for a moment before the player's turn
    private void drawCurtainDrop(GraphicsHandler graphicsHandler) {
        if (state != State.CURTAIN_DROP) {
            return;
        }
        double t = stateFrame / (double) CURTAIN_FRAMES;
        double cover = t < 0.5 ? t * 2 : (1 - t) * 2;
        int height = (int) Math.round(STAGE_H * cover);
        graphicsHandler.drawFilledRectangle(STAGE_X, STAGE_Y, STAGE_W, height, CURTAIN);
    }

    // BOW is written in the artwork's bottom-right frame (the whole frame is the button)
    private void drawBow(GraphicsHandler graphicsHandler) {
        boolean active = state == State.PLAYING && !solved;
        drawCentered(graphicsHandler, "BOW", BOW_X + BOW_W / 2, BOW_Y + 21, new Font("Serif", Font.BOLD, 17),
                active ? GOLD : BORDER);
    }

    // the "?" in the artwork's bottom-left frame, where the other puzzles' panels have their hint plaque
    private void drawQuestionMark(GraphicsHandler graphicsHandler) {
        drawCentered(graphicsHandler, "?", QUESTION_CENTER_X, QUESTION_Y, new Font("Serif", Font.BOLD, 34),
                hintVisible ? LIGHT : GOLD);
    }

    private void drawHelp(GraphicsHandler graphicsHandler) {
        graphicsHandler.drawFilledRectangleWithBorder(HELP_X, HELP_Y, HELP_W, HELP_H, DARK, GOLD, 2);

        int left = HELP_X + 18;
        Font textFont = new Font("Serif", Font.PLAIN, 13);

        drawCentered(graphicsHandler, "THE TENANT'S LITTLE THEATER", CENTER_X, HELP_Y + 26, new Font("Serif", Font.BOLD, 18), GOLD);
        graphicsHandler.drawString("Everyone this house has kept has a puppet here. Even Grace.",
                left, HELP_Y + 50, new Font("Serif", Font.ITALIC, 13), LIGHT);

        graphicsHandler.drawString("Watch the performance. Put each puppet back where it stood,",
                left, HELP_Y + 74, textFont, LIGHT);
        graphicsHandler.drawString("one formation at a time, then press BOW. Click a puppet, then",
                left, HELP_Y + 90, textFont, LIGHT);
        graphicsHandler.drawString("click a spot (or the wings). ENCORE replays the dance ("
                        + (maxEncores == UNLIMITED ? "unlimited" : maxEncores + " per attempt") + ").",
                left, HELP_Y + 106, textFont, LIGHT);
        graphicsHandler.drawString("Each wrong bow snaps a string. Lose "
                        + (maxStrings == 2 ? "both" : "all " + maxStrings) + " and the show ends badly.",
                left, HELP_Y + 122, textFont, LIGHT);
        graphicsHandler.drawString("G Grace   D Dean   V Mrs. Vale   T The Tenant   N The Necromancer",
                left, HELP_Y + 140, new Font("Serif", Font.ITALIC, 12), BORDER);

        drawCentered(graphicsHandler, getHintMessage(), CENTER_X, HELP_Y + 168, new Font("Serif", Font.BOLD, 14), GOLD);
        drawCentered(graphicsHandler, "The puppets wait while you read. Click ? to return.", CENTER_X, HELP_Y + 198,
                new Font("Serif", Font.ITALIC, 12), BORDER);
    }

    private void drawFailed(GraphicsHandler graphicsHandler) {
        graphicsHandler.drawFilledRectangle(PANEL_X + 2, PANEL_Y + 2, PANEL_W - 4, PANEL_H - 4, new Color(20, 0, 0, 185));

        int boxX = PANEL_X + 55;
        int boxY = PANEL_Y + 115;
        int boxW = PANEL_W - 110;
        int boxH = 125;
        graphicsHandler.drawFilledRectangleWithBorder(boxX, boxY, boxW, boxH, new Color(30, 25, 30), WRONG, 2);

        drawCentered(graphicsHandler, "THE SHOW IS OVER", CENTER_X, boxY + 52, new Font("Serif", Font.BOLD, 23), WRONG);
        drawCentered(graphicsHandler, "Her puppet is still dancing.", CENTER_X, boxY + 78,
                new Font("Serif", Font.ITALIC, 15), LIGHT);
        drawCentered(graphicsHandler, "Close the theater and try again.", CENTER_X, boxY + 102,
                new Font("Serif", Font.ITALIC, 15), new Color(185, 175, 160));
    }

    private void drawCentered(GraphicsHandler graphicsHandler, String text, int centerX, int y, Font font, Color color) {
        int textWidth = graphicsHandler.getGraphics().getFontMetrics(font).stringWidth(text);
        graphicsHandler.drawString(text, centerX - textWidth / 2, y, font, color);
    }
}
