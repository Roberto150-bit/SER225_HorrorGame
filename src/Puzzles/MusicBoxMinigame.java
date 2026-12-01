package Puzzles;

import Engine.GraphicsHandler;
import Engine.Jumpscare;
import Engine.SoundPlayer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.io.File;
import java.util.Random;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;

// The Father's Music Box: the box plays the hymn Grace's father hummed when he thought no one could hear
// (the same one the jukebox plays). The player listens, then plays it back on the box's keys, note by note.
// Every key has its own symbol, colour and place, and lights up when it plays, so it can be solved by watching
// as well as by listening. A wrong note loses one wind of the spring and the melody has to start again from the
// first note. When the spring runs down, the box plays its tune broken and warped and something comes out of it
// (the MUSIC_BOX jumpscare); it stays broken until it's closed and opened again.
// EASY: 4 keys, 3 notes, each note numbered as it plays, unlimited replays, 2 winds.
// MEDIUM: 5 keys, 5 notes, 3 replays, 3 winds.  HARD: 7 keys, 7 notes, faster and shorter lights, 3 replays, 4 winds.
// The notes are synthesized until Resources/Audios/musicBoxNote0.wav ... musicBoxNote6.wav are added.
// The "?" plaque opens the help page and pauses the box.
public class MusicBoxMinigame implements PuzzleMinigame {

    public static final String[] KEY_NAMES = {"CROSS", "DOVE", "STAR", "BELL", "LILY", "HEART", "CROWN"};
    private static final Color[] KEY_COLORS = {
        new Color(225, 185, 95), new Color(225, 225, 230), new Color(120, 170, 230), new Color(205, 140, 70),
        new Color(235, 200, 220), new Color(200, 50, 60), new Color(160, 110, 200)
    };
    // C5 D5 E5 G5 A5 C6 D6: a pentatonic run that always sounds like a hymn
    private static final double[] KEY_PITCHES = {523.25, 587.33, 659.25, 783.99, 880.00, 1046.50, 1174.66};

    // three phrases of the hymn per difficulty, one picked for each attempt
    private static final int[][] EASY_PHRASES = {{0, 1, 2}, {2, 1, 0}, {0, 2, 3}};
    private static final int[][] MEDIUM_PHRASES = {{0, 1, 2, 3, 2}, {2, 1, 0, 1, 2}, {4, 2, 3, 1, 0}};
    private static final int[][] HARD_PHRASES = {{0, 2, 4, 5, 4, 2, 0}, {4, 5, 6, 5, 4, 2, 0}, {2, 4, 6, 5, 3, 1, 0}};

    public static final int UNLIMITED = -1;
    private static final int WAIT_FRAMES = 40;          // the lid opening before the first note
    private static final int AFTER_DEMO_FRAMES = 24;
    private static final int PRESS_LIGHT_FRAMES = 18;
    private static final int MESSAGE_FRAMES = 100;
    private static final int BROKEN_FRAMES = 75;        // the warped tune before the jumpscare
    private static final int BROKEN_NOTE_EVERY = 11;

    // final sounds, if they've been added (in Resources/Audios); otherwise the box synthesizes its own
    private static final String NOTE_FILE = "musicBoxNote%d.wav";
    private static final String BROKEN_FILE = "musicBoxBroken.wav";
    private static final String WRONG_SOUND = "musicBoxWrong.wav";   // a wrong note

    private static final int PANEL_X = 150;
    private static final int PANEL_Y = 100;
    private static final int PANEL_W = 500;
    private static final int PANEL_H = 350;
    private static final int CENTER_X = 400;

    // everything below sits in the empty frames of the panel artwork (music_box_panel.png, 1499x1049,
    // drawn by PuzzleUI at 500x350): screen = 150 + art x / 3, 100 + art y / 3
    // (the angel figurine's head rises into the bottom of the title strip, so the text sits high in it)
    private static final int TITLE_Y = 125;
    private static final int SUBTITLE_Y = 135;

    // the lid's inner panel: the angel figurine stands in the middle of it, so the status goes on the left
    // and the turning cylinder on the right
    private static final int LID_LEFT_CENTER_X = 315;
    private static final int LID_STATUS_Y = 204;
    private static final int CYLINDER_X = 448;
    private static final int CYLINDER_Y = 196;
    private static final int CYLINDER_W = 88;

    // the keybed and the strip under it
    private static final int KEY_W = 36;
    private static final int KEY_GAP = 6;
    private static final int KEY_TOP = 263;
    private static final int KEY_H = 56;
    private static final int PROGRESS_Y = 336;

    // the spring (left frame) and REPLAY (right frame)
    private static final int SPRING_X = 192;
    private static final int REPLAY_X = 576;
    private static final int REPLAY_Y = 261;
    private static final int REPLAY_W = 60;
    private static final int REPLAY_H = 32;
    private static final int QUESTION_CENTER_X = 191;
    private static final int QUESTION_Y = 412;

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

    private enum State { WAITING, DEMO, PLAYING, BROKEN_TUNE, BROKEN }

    private final PuzzleDifficulty difficulty;
    private final Random random;
    private final int keyCount;
    private final int noteFrames;      // between notes in the demonstration
    private final int lightFrames;     // how long a key glows in the demonstration
    private final boolean numberedNotes;
    private final int maxReplays;
    private final int maxWinds;

    private int[] melody;
    private State state;
    private int stateFrame;
    private int animationFrame;
    private int notesPlayed;           // how much of the melody the player has played correctly so far
    private int windsLeft;
    private int replaysLeft;
    private boolean hintVisible;
    private boolean solved;
    private final int[] keyLight;      // frames left for each key's glow
    private int demoNumberShown = -1;  // the note number shown over the lit key (easy)
    private String message;
    private Color messageColor;
    private int messageTimer;

    public MusicBoxMinigame(PuzzleConfig config) {
        this(config, new Random());
    }

    MusicBoxMinigame(PuzzleConfig config, Random random) {
        this.difficulty = config.getDifficulty();
        this.random = random;
        switch (difficulty) {
            case EASY:
                keyCount = 4; noteFrames = 48; lightFrames = 32; numberedNotes = true; maxReplays = UNLIMITED; maxWinds = 2;
                break;
            case MEDIUM:
                keyCount = 5; noteFrames = 40; lightFrames = 26; numberedNotes = false; maxReplays = 3; maxWinds = 3;
                break;
            case HARD:
                keyCount = 7; noteFrames = 32; lightFrames = 18; numberedNotes = false; maxReplays = 3; maxWinds = 4;
                break;
            default:
                throw new IllegalArgumentException("Unknown difficulty");
        }
        keyLight = new int[keyCount];
        reset();
    }

    // ---------------------------------------------------------------- playing

    // the player presses a key
    public void pressKey(int key) {
        if (state != State.PLAYING || solved || key < 0 || key >= keyCount) {
            return;
        }
        playNote(key);
        keyLight[key] = PRESS_LIGHT_FRAMES;

        if (key == melody[notesPlayed]) {
            notesPlayed++;
            if (notesPlayed == melody.length) {
                solved = true;
                showMessage("The hymn plays true, the way he hummed it.", GOLD);
            }
            return;
        }

        // a wrong note: the spring loses a wind and the melody starts over
        int expected = melody[notesPlayed];
        int position = notesPlayed + 1;
        notesPlayed = 0;
        windsLeft--;
        SoundPlayer.play(WRONG_SOUND);
        if (windsLeft <= 0) {
            windsLeft = 0;
            state = State.BROKEN_TUNE;
            stateFrame = 0;
            hintVisible = false;
            messageTimer = 0;
            if (hasFile(BROKEN_FILE)) {
                SoundPlayer.play(BROKEN_FILE);
            }
            return;
        }
        switch (difficulty) {
            case EASY:
                showMessage("Wrong note - it should have been the " + KEY_NAMES[expected] + ". Start again.", WRONG);
                break;
            case MEDIUM:
                showMessage("Wrong note - note " + position + " of " + melody.length + ". Start again.", WRONG);
                break;
            default:
                showMessage("The melody falters. Start again.", WRONG);
        }
    }

    // REPLAY: the box plays the melody again; the player starts from the first note afterwards
    public void replay() {
        if (state != State.PLAYING || solved || replaysLeft == 0) {
            return;
        }
        if (replaysLeft > 0) {
            replaysLeft--;
        }
        notesPlayed = 0;
        startDemo();
    }

    private void startDemo() {
        state = State.WAITING;
        stateFrame = 0;
        demoNumberShown = -1;
    }

    private void showMessage(String text, Color color) {
        message = text;
        messageColor = color;
        messageTimer = MESSAGE_FRAMES;
    }

    // ---------------------------------------------------------------- sound

    private static boolean hasFile(String audioFile) {
        return new File(SoundPlayer.AUDIO_PATH + audioFile).exists();
    }

    private void playNote(int key) {
        String file = String.format(NOTE_FILE, key);
        if (hasFile(file)) {
            SoundPlayer.play(file);
        } else {
            synthesize(KEY_PITCHES[key], 650, false);
        }
    }

    // a music-box note: a bright struck tone that rings and fades; "broken" bends it flat and makes it rattle
    // (placeholder sound, used only while the box's own recordings haven't been added)
    private static void synthesize(double pitch, int milliseconds, boolean broken) {
        float volume = SoundPlayer.getVolume();
        if (volume <= 0f) {
            return;
        }
        try {
            int rate = 44100;
            int samples = rate * milliseconds / 1000;
            byte[] data = new byte[samples * 2];
            Random noise = new Random(1);
            double phase = 0;
            for (int i = 0; i < samples; i++) {
                double t = i / (double) rate;
                double f = broken ? pitch * (1 - 0.18 * t) * (1 + 0.03 * Math.sin(t * 40)) : pitch;
                phase += 2 * Math.PI * f / rate;
                double envelope = Math.min(1, t * 400) * Math.exp(-t * (broken ? 3 : 6));
                double v = Math.sin(phase) + 0.35 * Math.sin(phase * 2) + 0.12 * Math.sin(phase * 3.01);
                if (broken) {
                    v += (noise.nextDouble() - 0.5) * 0.5;
                }
                int s = (int) (v / 1.5 * envelope * 0.55 * volume * Short.MAX_VALUE);
                s = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, s));
                data[i * 2] = (byte) s;
                data[i * 2 + 1] = (byte) (s >> 8);
            }
            Clip clip = AudioSystem.getClip();
            clip.open(new AudioFormat(rate, 16, 1, true, false), data, 0, data.length);
            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    clip.close();
                }
            });
            clip.start();
        } catch (Exception e) {
            // no sound device (or it's busy): the box still lights up, so it can be played without sound
        }
    }

    // ---------------------------------------------------------------- PuzzleMinigame

    @Override
    public void update() {
        if (hintVisible) {
            return; // the help page pauses the box
        }
        animationFrame++;
        if (messageTimer > 0) {
            messageTimer--;
        }
        for (int k = 0; k < keyCount; k++) {
            if (keyLight[k] > 0) {
                keyLight[k]--;
            }
        }

        switch (state) {
            case WAITING:
                if (++stateFrame >= WAIT_FRAMES) {
                    state = State.DEMO;
                    stateFrame = 0;
                }
                break;
            case DEMO:
                if (stateFrame % noteFrames == 0 && stateFrame / noteFrames < melody.length) {
                    int note = stateFrame / noteFrames;
                    playNote(melody[note]);
                    keyLight[melody[note]] = lightFrames;
                    demoNumberShown = note;
                }
                stateFrame++;
                if (stateFrame >= melody.length * noteFrames + AFTER_DEMO_FRAMES) {
                    state = State.PLAYING;
                    stateFrame = 0;
                    demoNumberShown = -1;
                }
                break;
            case BROKEN_TUNE:
                // the melody, backwards, bending flat
                if (!hasFile(BROKEN_FILE) && stateFrame % BROKEN_NOTE_EVERY == 0) {
                    int note = melody[(melody.length - 1) - (stateFrame / BROKEN_NOTE_EVERY) % melody.length];
                    synthesize(KEY_PITCHES[note] * (0.9 - stateFrame * 0.003), 420, true);
                    keyLight[note] = 8;
                }
                if (++stateFrame >= BROKEN_FRAMES) {
                    state = State.BROKEN;
                    Jumpscare.play(Jumpscare.Type.MUSIC_BOX);
                }
                break;
            default:
                break;
        }
    }

    @Override
    public void onClick(int mouseX, int mouseY) {
        if (solved || state == State.BROKEN_TUNE || state == State.BROKEN) {
            return;
        }
        if (isHintClick(mouseX, mouseY)) {
            hintVisible = !hintVisible;
            return;
        }
        // nothing can be played over the help page, or while the box is playing (so notes never overlap)
        if (hintVisible || state != State.PLAYING) {
            return;
        }
        if (isInside(mouseX, mouseY, REPLAY_X, REPLAY_Y, REPLAY_W, REPLAY_H)) {
            replay();
            return;
        }
        for (int k = 0; k < keyCount; k++) {
            if (isInside(mouseX, mouseY, getKeyX(k), KEY_TOP, KEY_W, KEY_H)) {
                pressKey(k);
                return;
            }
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
        int[][] phrases = difficulty == PuzzleDifficulty.EASY ? EASY_PHRASES
                : difficulty == PuzzleDifficulty.MEDIUM ? MEDIUM_PHRASES : HARD_PHRASES;
        melody = phrases[random.nextInt(phrases.length)].clone();
        solved = false;
        hintVisible = false;
        notesPlayed = 0;
        windsLeft = maxWinds;
        replaysLeft = maxReplays;
        messageTimer = 0;
        animationFrame = 0;
        for (int k = 0; k < keyCount; k++) {
            keyLight[k] = 0;
        }
        startDemo();
    }

    // ---------------------------------------------------------------- getters (used by tests)

    public int getKeyCount() { return keyCount; }
    public int[] getMelody() { return melody.clone(); }
    public int getNotesPlayed() { return notesPlayed; }
    public int getWindsLeft() { return windsLeft; }
    public int getReplaysLeft() { return replaysLeft; }
    public boolean isHintVisible() { return hintVisible; }
    public boolean isListening() { return state == State.WAITING || state == State.DEMO; }
    public boolean isPlayerTurn() { return state == State.PLAYING; }
    public boolean isPlayingBrokenTune() { return state == State.BROKEN_TUNE; }
    public boolean isBroken() { return state == State.BROKEN; }
    public String getMessage() { return messageTimer > 0 ? message : null; }
    public int getDemoFrames() { return WAIT_FRAMES + melody.length * noteFrames + AFTER_DEMO_FRAMES; }
    public int getBrokenFrames() { return BROKEN_FRAMES; }
    public boolean isKeyLit(int key) { return keyLight[key] > 0; }

    public int getKeyX(int key) {
        int total = keyCount * KEY_W + (keyCount - 1) * KEY_GAP;
        return CENTER_X - total / 2 + key * (KEY_W + KEY_GAP);
    }

    public int getKeyY() { return KEY_TOP; }

    // ---------------------------------------------------------------- hints

    public String getHintMessage() {
        if (state != State.PLAYING) {
            return "HINT: WATCH WHICH KEYS LIGHT UP, IN ORDER";
        }
        switch (difficulty) {
            case EASY:
                return "HINT: THE NEXT NOTE IS THE " + KEY_NAMES[melody[notesPlayed]];
            case MEDIUM:
                return "HINT: " + melody.length + " NOTES - IT BEGINS ON THE " + KEY_NAMES[melody[0]];
            default:
                return "HINT: " + melody.length + " NOTES - IT ENDS ON THE " + KEY_NAMES[melody[melody.length - 1]];
        }
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void draw(GraphicsHandler graphicsHandler) {
        Graphics2D g = graphicsHandler.getGraphics();
        Object previousAntialiasing = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        Stroke previousStroke = g.getStroke();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // PuzzleUI draws the panel artwork (music_box_panel.png) behind this, as it does for the other puzzles

        // the whole box shakes while it plays its broken tune
        java.awt.geom.AffineTransform before = g.getTransform();
        if (state == State.BROKEN_TUNE) {
            g.translate(Math.sin(stateFrame * 1.9) * 3, Math.cos(stateFrame * 2.3) * 2);
        }

        drawCentered(graphicsHandler, "THE FATHER'S MUSIC BOX", CENTER_X, TITLE_Y, new Font("Serif", Font.BOLD, 16), GOLD);
        if (messageTimer > 0) {
            drawCentered(graphicsHandler, message, CENTER_X, SUBTITLE_Y, new Font("Serif", Font.BOLD | Font.ITALIC, 10), messageColor);
        } else {
            drawCentered(graphicsHandler, "Play his hymn back, note by note", CENTER_X, SUBTITLE_Y, new Font("Serif", Font.ITALIC, 11), LIGHT);
        }

        drawLid(graphicsHandler, g);
        drawKeys(graphicsHandler, g);
        drawProgress(g);
        drawSpring(graphicsHandler, g);
        drawReplay(graphicsHandler);
        g.setTransform(before);
        drawQuestionMark(graphicsHandler);

        if (hintVisible) {
            drawHelp(graphicsHandler);
        }
        if (state == State.BROKEN) {
            drawFailed(graphicsHandler);
        }
        g.setStroke(previousStroke);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, previousAntialiasing);
    }

    // the open lid: the brass cylinder turning while the box plays, and what's happening written on it
    private void drawLid(GraphicsHandler graphicsHandler, Graphics2D g) {
        boolean turning = state == State.WAITING || state == State.DEMO || state == State.BROKEN_TUNE;
        int cylX = CYLINDER_X;
        int cylY = CYLINDER_Y;
        int cylW = CYLINDER_W;
        g.setColor(new Color(150, 120, 60));
        g.fillRoundRect(cylX, cylY, cylW, 18, 10, 10);
        g.setColor(new Color(240, 215, 150));
        int offset = turning ? (animationFrame * 2) % 14 : 0;
        for (int x = cylX + 4 + offset; x < cylX + cylW - 4; x += 14) {
            g.fillRect(x, cylY + 4 + ((x / 14) % 3) * 4, 2, 2);
        }

        String status;
        String second = null;
        Color color = LIGHT;
        switch (state) {
            case WAITING:
            case DEMO:
                status = hintVisible ? "THE BOX WAITS" : "LISTEN...";
                color = GOLD;
                break;
            case PLAYING:
                status = "YOUR TURN";
                break;
            default:
                status = "IT'S WRONG.";
                second = "IT'S ALL WRONG.";
                color = WRONG;
        }
        drawCentered(graphicsHandler, status, LID_LEFT_CENTER_X, LID_STATUS_Y, new Font("Serif", Font.BOLD, 15), color);
        if (second != null) {
            drawCentered(graphicsHandler, second, LID_LEFT_CENTER_X, LID_STATUS_Y + 16, new Font("Serif", Font.BOLD, 13), color);
        }
    }

    private void drawKeys(GraphicsHandler graphicsHandler, Graphics2D g) {
        for (int k = 0; k < keyCount; k++) {
            int x = getKeyX(k);
            boolean lit = keyLight[k] > 0;
            Color base = KEY_COLORS[k];
            if (lit) {
                g.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), 90));
                g.fillRoundRect(x - 5, KEY_TOP - 5, KEY_W + 10, KEY_H + 10, 14, 14);
            }
            g.setColor(lit ? base : new Color(base.getRed() / 3, base.getGreen() / 3, base.getBlue() / 3));
            g.fillRoundRect(x, KEY_TOP, KEY_W, KEY_H, 10, 10);
            g.setColor(lit ? LIGHT : GOLD);
            g.setStroke(new BasicStroke(lit ? 2.5f : 1.5f));
            g.drawRoundRect(x, KEY_TOP, KEY_W, KEY_H, 10, 10);
            drawSymbol(g, k, x + KEY_W / 2, KEY_TOP + 23, lit ? new Color(30, 18, 16) : base);
            drawCentered(graphicsHandler, KEY_NAMES[k], x + KEY_W / 2, KEY_TOP + KEY_H - 6, new Font("Serif", Font.BOLD, 8),
                    lit ? new Color(30, 18, 16) : BORDER);

            // on easy the note's number shows over the key while it plays
            if (numberedNotes && lit && demoNumberShown >= 0 && state == State.DEMO && melody[demoNumberShown] == k) {
                drawCentered(graphicsHandler, String.valueOf(demoNumberShown + 1), x + KEY_W / 2, KEY_TOP - 8,
                        new Font("Serif", Font.BOLD, 16), GOLD);
            }
        }
    }

    // each key's symbol, so the melody can be followed by sight
    private void drawSymbol(Graphics2D g, int key, int cx, int cy, Color color) {
        g.setColor(color);
        switch (key) {
            case 0: // cross
                g.fillRect(cx - 2, cy - 11, 4, 22);
                g.fillRect(cx - 8, cy - 5, 16, 4);
                break;
            case 1: // dove
                g.fillOval(cx - 9, cy - 3, 18, 8);
                g.fillPolygon(new int[] {cx - 3, cx + 5, cx + 1}, new int[] {cy - 1, cy - 1, cy - 11}, 3);
                g.fillOval(cx + 6, cy - 6, 6, 6);
                break;
            case 2: // star
                Polygon star = new Polygon();
                for (int i = 0; i < 10; i++) {
                    double r = i % 2 == 0 ? 11 : 4.5;
                    double a = Math.PI / 5 * i - Math.PI / 2;
                    star.addPoint(cx + (int) Math.round(Math.cos(a) * r), cy + (int) Math.round(Math.sin(a) * r));
                }
                g.fillPolygon(star);
                break;
            case 3: // bell
                g.fillArc(cx - 9, cy - 11, 18, 22, 0, 180);
                g.fillRect(cx - 9, cy, 18, 5);
                g.fillOval(cx - 3, cy + 5, 6, 5);
                break;
            case 4: // lily
                g.fillOval(cx - 3, cy - 11, 6, 12);
                g.fillOval(cx - 11, cy - 4, 12, 6);
                g.fillOval(cx - 1, cy - 4, 12, 6);
                g.fillRect(cx - 1, cy, 2, 11);
                break;
            case 5: // heart
                g.fillOval(cx - 9, cy - 8, 10, 10);
                g.fillOval(cx - 1, cy - 8, 10, 10);
                g.fillPolygon(new int[] {cx - 9, cx + 9, cx}, new int[] {cy - 1, cy - 1, cy + 10}, 3);
                break;
            default: // crown
                g.fillPolygon(new int[] {cx - 10, cx - 10, cx - 5, cx, cx + 5, cx + 10, cx + 10},
                        new int[] {cy + 7, cy - 8, cy - 1, cy - 10, cy - 1, cy - 8, cy + 7}, 7);
        }
    }

    // one dot per note of the melody: filled as the player gets them right
    private void drawProgress(Graphics2D g) {
        int n = melody.length;
        int spacing = 18;
        int left = CENTER_X - (n - 1) * spacing / 2;
        for (int i = 0; i < n; i++) {
            boolean done = state == State.PLAYING ? i < notesPlayed : (state == State.DEMO && i <= demoNumberShown);
            g.setColor(done ? GOLD : new Color(80, 60, 55));
            g.fillOval(left + i * spacing - 5, PROGRESS_Y - 5, 10, 10);
            g.setColor(BORDER);
            g.setStroke(new BasicStroke(1f));
            g.drawOval(left + i * spacing - 5, PROGRESS_Y - 5, 10, 10);
        }
    }

    // the key that winds the box: one coil per wrong note it can take
    private void drawSpring(GraphicsHandler graphicsHandler, Graphics2D g) {
        drawCentered(graphicsHandler, "WINDS", SPRING_X, 188, new Font("Serif", Font.BOLD, 11), GOLD);
        for (int i = 0; i < maxWinds; i++) {
            int y = 198 + i * 28;
            boolean wound = i < windsLeft;
            g.setColor(wound ? GOLD : new Color(90, 60, 50));
            g.setStroke(new BasicStroke(2.5f));
            g.drawOval(SPRING_X - 12, y, 24, 20);
            g.drawOval(SPRING_X - 7, y + 4, 14, 12);
            if (!wound) {
                g.setColor(WRONG);
                g.drawLine(SPRING_X - 12, y + 20, SPRING_X + 12, y);
            }
        }
    }

    private void drawReplay(GraphicsHandler graphicsHandler) {
        // the frame is in the artwork
        boolean canReplay = state == State.PLAYING && !solved && replaysLeft != 0;
        drawCentered(graphicsHandler, "REPLAY", REPLAY_X + REPLAY_W / 2, REPLAY_Y + 15, new Font("Serif", Font.BOLD, 12),
                canReplay ? LIGHT : BORDER);
        drawCentered(graphicsHandler, replaysLeft == UNLIMITED ? "unlimited" : replaysLeft + " left",
                REPLAY_X + REPLAY_W / 2, REPLAY_Y + 27, new Font("Serif", Font.ITALIC, 10), canReplay ? GOLD : BORDER);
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
        drawCentered(graphicsHandler, "THE FATHER'S MUSIC BOX", CENTER_X, HELP_Y + 26, new Font("Serif", Font.BOLD, 18), GOLD);
        graphicsHandler.drawString("Her father hummed this hymn when he thought no one could hear.",
                left, HELP_Y + 50, new Font("Serif", Font.ITALIC, 13), LIGHT);
        graphicsHandler.drawString("Listen, and watch which keys light up. Then click the keys in", left, HELP_Y + 74, text, LIGHT);
        graphicsHandler.drawString("the same order. REPLAY plays it again ("
                + (maxReplays == UNLIMITED ? "unlimited" : maxReplays + " per attempt") + ").", left, HELP_Y + 90, text, LIGHT);
        graphicsHandler.drawString("A wrong note unwinds the spring and you start from the first", left, HELP_Y + 106, text, LIGHT);
        graphicsHandler.drawString("note again. When all " + maxWinds + " winds are gone, the box breaks.", left, HELP_Y + 122, text, LIGHT);
        drawCentered(graphicsHandler, getHintMessage(), CENTER_X, HELP_Y + 160, new Font("Serif", Font.BOLD, 14), GOLD);
        drawCentered(graphicsHandler, "The box waits while you read. Click ? to return.", CENTER_X, HELP_Y + 194,
                new Font("Serif", Font.ITALIC, 12), BORDER);
    }

    private void drawFailed(GraphicsHandler graphicsHandler) {
        graphicsHandler.drawFilledRectangle(PANEL_X + 2, PANEL_Y + 2, PANEL_W - 4, PANEL_H - 4, new Color(20, 0, 0, 185));
        int boxX = PANEL_X + 55;
        int boxY = PANEL_Y + 115;
        graphicsHandler.drawFilledRectangleWithBorder(boxX, boxY, PANEL_W - 110, 125, new Color(30, 25, 30), WRONG, 2);
        drawCentered(graphicsHandler, "THE MUSIC BOX IS BROKEN", CENTER_X, boxY + 52, new Font("Serif", Font.BOLD, 22), WRONG);
        drawCentered(graphicsHandler, "It's still playing, somewhere inside.", CENTER_X, boxY + 78,
                new Font("Serif", Font.ITALIC, 15), LIGHT);
        drawCentered(graphicsHandler, "Close the box and try again.", CENTER_X, boxY + 102,
                new Font("Serif", Font.ITALIC, 15), new Color(185, 175, 160));
    }

    private void drawCentered(GraphicsHandler graphicsHandler, String text, int centerX, int y, Font font, Color color) {
        int textWidth = graphicsHandler.getGraphics().getFontMetrics(font).stringWidth(text);
        graphicsHandler.drawString(text, centerX - textWidth / 2, y, font, color);
    }
}
