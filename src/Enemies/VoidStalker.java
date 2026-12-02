package Enemies;

import Builders.FrameBuilder;
import Engine.GraphicsHandler;
import Engine.ImageLoader;
import Engine.Jumpscare;
import EnhancedMapTiles.RitualFire;
import GameObject.Frame;
import GameObject.ImageEffect;
import GameObject.SpriteSheet;
import Level.FlagManager;
import Level.Map;
import Level.Player;
import Utils.Point;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;

// A shadow with a glowing violet blade that hunts the player through the house (the second level).
// It's modelled on the Deogen from Phasmophobia:
//  - it always knows where the player is: it has no detection range, doesn't need to see them, can't be hidden from,
//    and follows them through every door
//  - from far away it sprints at them, more than twice as fast as the player walks
//  - up close it slows to a crawl, so a player who keeps moving can slip away from it... until they're far enough
//    away for it to sprint again
// It appears at a random time and place in the house (VoidStalkerSpawner), takes 7 hits to destroy, and its slash
// takes a heart. If that's the last heart, the black demon jumpscare plays.
public class VoidStalker extends Ghost {
    public static final int STALKER_HEALTH = 7;
    public static final int STALKER_XP_REWARD = 100;
    // set when it's destroyed, so it never comes back (checkpoints keep flags)
    public static final String DEFEATED_FLAG = "void_stalker_defeated";

    // VoidStalker.png: 80x80 frames edge to edge (no gaps), the art faces right
    //   row 0 idle (9), 1 run (6), 2 attack (12: raises the blade, sweeps on frame 9), 3 hurt (5: flashes white, then violet),
    //   4 death (23: staggers, flashes, shrinks to an orb, bursts into violet sparks)
    private static final int FRAME_SIZE = 80;
    private static final float SCALE = 3f;
    // collision box round its feet, in frame pixels (centred in the frame, so it's the same whichever way it faces)
    private static final int BOUNDS_X = 32, BOUNDS_Y = 52, BOUNDS_WIDTH = 16, BOUNDS_HEIGHT = 11;

    // how fast it moves (the player walks at 2.3): it sprints when far away and crawls up close,
    // speeding up smoothly in between
    private static final float SPRINT_SPEED = 5.2f;
    private static final float CRAWL_SPEED = 0.6f;
    private static final float CRAWL_DISTANCE_IN_TILES = 2.5f;
    private static final float SPRINT_DISTANCE_IN_TILES = 5f;
    // faster than this it uses the running animation at full pace, slower the same legs at a stalking pace
    private static final float RUN_ANIMATION_SPEED = 2f;

    // frame delays for each animation (60 per second)
    private static final int[] IDLE_DELAYS = repeat(9, 6);
    private static final int[] STALK_DELAYS = repeat(6, 14);
    private static final int[] RUN_DELAYS = repeat(6, 4);
    // wind up, raise the blade (crackling), the sweep, recover
    private static final int[] ATTACK_DELAYS = {5, 5, 4, 4, 4, 4, 4, 4, 4, 8, 6, 6};
    private static final int[] HURT_DELAYS = repeat(5, 4);
    // stagger, flash, orb, burst
    private static final int[] DEATH_DELAYS = {5, 5, 5, 5, 5, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4};
    // materialising: violet sparks gather into a burst, an orb, a crouching silhouette that flashes, then it stands
    private static final int[][] APPEAR_CELLS = {
        {4, 22}, {4, 21}, {4, 20}, {4, 19}, {4, 18}, {4, 17}, {4, 16}, {4, 15}, {4, 14}, {4, 13}, {4, 12},
        {4, 11}, {4, 10}, {4, 8}, {4, 7}, {4, 6}, {4, 5}, {3, 2}, {3, 3}, {3, 4}
    };
    private static final int[] APPEAR_DELAYS = {3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 4, 3, 3, 3, 3, 3, 4};
    private static final int APPEAR_FRAMES = sum(APPEAR_DELAYS);

    // where its eyes are in the idle and running frames (facing right), so they can glow through the dark
    private static final float IDLE_EYES_X = 50.5f, IDLE_EYES_Y = 42.5f;
    private static final float RUN_EYES_X = 51.5f, RUN_EYES_Y = 44.5f;
    private static final Color EYE_GLOW = new Color(170, 90, 255);

    private int appearTimer = 0;
    private int glowTimer = 0;

    public VoidStalker(int id, Point location) {
        super(id, location, new SpriteSheet(ImageLoader.loadWithAlpha("VoidStalker.png"), FRAME_SIZE, FRAME_SIZE), STALKER_HEALTH);
        xpReward = STALKER_XP_REWARD;
        speed = SPRINT_SPEED;
        followDistance = 45f;
        knockbackSpeed = 2f;
        attackRange = 85f;
        hitRange = 115f;
        // it lunges as the blade comes down, and the hit lands on the sweep
        lungeStart = 30;
        lungeFrames = 9;
        lungeSpeed = 3.5f;
        hitFrame = sum(ATTACK_DELAYS, 9) + 1;
        attackLength = sum(ATTACK_DELAYS);
        // it bursts where it stands
        banishFrames = sum(DEATH_DELAYS);
        banishRiseSpeed = 0f;
    }

    // plays its materialising animation (it can't move, attack or be hit until it's finished), facing the player
    public void appear(Player player) {
        appearTimer = APPEAR_FRAMES;
        setIsUncollidable(true);
        currentAnimationName = centerX(player) < centerX() ? "APPEAR_LEFT" : "APPEAR_RIGHT";
    }

    public boolean isAppearing() {
        return appearTimer > 0;
    }

    // the room it's in (null before it's been put in one)
    public Map getRoom() {
        return map;
    }

    @Override
    protected float getSpriteScale() {
        return SCALE;
    }

    @Override
    public void performAction(Player player) {
        glowTimer++;
        if (appearTimer > 0) {
            appearTimer--;
            if (appearTimer == 0) {
                setIsUncollidable(false);
                currentAnimationName = currentAnimationName.contains("RIGHT") ? "STAND_RIGHT" : "STAND_LEFT";
            }
            return;
        }
        if (!isBusy()) {
            speed = speedAt(distanceTo(player));
        }
        super.performAction(player);
        // the same legs, at a sprint or at a creeping stalk
        if (currentAnimationName.startsWith("WALK") && speed >= RUN_ANIMATION_SPEED) {
            currentAnimationName = "RUN" + currentAnimationName.substring("WALK".length());
        }
    }

    // a sprint far away, a crawl up close, and a smooth change in between
    private float speedAt(float distance) {
        float tile = map.getTileset().getScaledSpriteWidth();
        float crawlDistance = CRAWL_DISTANCE_IN_TILES * tile;
        float sprintDistance = SPRINT_DISTANCE_IN_TILES * tile;
        float t = Math.max(0f, Math.min(1f, (distance - crawlDistance) / (sprintDistance - crawlDistance)));
        // eased, so it holds back for a moment as it closes in, then gives way to the crawl
        t = t * t * (3 - 2 * t);
        return CRAWL_SPEED + (SPRINT_SPEED - CRAWL_SPEED) * t;
    }

    private float distanceTo(Player player) {
        float dx = centerX(player) - centerX();
        float dy = centerY(player) - centerY();
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    // it always knows where the player is
    @Override
    protected boolean shouldChase(Player player, float distance) {
        return !player.isDead();
    }

    // always counts as hunting (the chase music plays while it's in the room)
    @Override
    public boolean isWithinDetectionRadius(Player player) {
        return player != null && !isBanished() && getHealth() > 0;
    }

    // and nothing stops it following the player through a door
    @Override
    public boolean canFollowThroughDoor(Player player) {
        return !isBanished();
    }

    // knives and relics pass through it while it's still taking shape
    @Override
    public boolean isEnemy() {
        return !isAppearing() && super.isEnemy();
    }

    @Override
    public void hitByDefensiveItem(int damage) {
        if (!isAppearing()) {
            super.hitByDefensiveItem(damage);
        }
    }

    @Override
    protected void onKillPlayer(Player player) {
        Jumpscare.play(Jumpscare.Type.BLACK_DEMON);
    }

    @Override
    protected void onHurt() {
        currentAnimationName = currentAnimationName.contains("RIGHT") ? "HURT_RIGHT" : "HURT_LEFT";
    }

    @Override
    protected void onBanished() {
        currentAnimationName = currentAnimationName.contains("RIGHT") ? "DEATH_RIGHT" : "DEATH_LEFT";
        FlagManager flags = map == null ? null : map.getFlagManager();
        if (flags != null) {
            flags.addFlag(DEFEATED_FLAG, true);
        }
    }

    // its death bursts into sparks, so it plays out in full rather than fading
    @Override
    protected boolean fadesWhenBanished() {
        return false;
    }

    @Override
    protected int getHeartsOffsetY() {
        // its head starts about 34px down its frame
        return Math.round(34 * SCALE) - 18;
    }

    // its eyes glow through the dark, so the player sees it coming
    @Override
    public void drawAboveDarkness(GraphicsHandler graphicsHandler) {
        float eyesX, eyesY;
        if (currentAnimationName.startsWith("STAND")) {
            eyesX = IDLE_EYES_X;
            eyesY = IDLE_EYES_Y;
        } else if (currentAnimationName.startsWith("RUN") || currentAnimationName.startsWith("WALK")) {
            eyesX = RUN_EYES_X;
            eyesY = RUN_EYES_Y;
        } else {
            return; // attacking, hurt, appearing or dying: the art carries its own light
        }
        if (currentAnimationName.endsWith("LEFT")) {
            eyesX = FRAME_SIZE - eyesX;
        }
        Graphics2D g = graphicsHandler.getGraphics();
        float x = getCalibratedXLocation() + eyesX * SCALE;
        float y = getCalibratedYLocation() + eyesY * SCALE;
        float flicker = 0.55f + 0.15f * (float) Math.sin(glowTimer / 9.0);
        RitualFire.glow(g, x, y, 14, EYE_GLOW, flicker);
    }

    @Override
    public HashMap<String, Frame[]> loadAnimations(SpriteSheet spriteSheet) {
        HashMap<String, Frame[]> animations = new HashMap<>();
        addBothSides(animations, "STAND", spriteSheet, row(0, IDLE_DELAYS.length), IDLE_DELAYS);
        addBothSides(animations, "WALK", spriteSheet, row(1, STALK_DELAYS.length), STALK_DELAYS);
        addBothSides(animations, "RUN", spriteSheet, row(1, RUN_DELAYS.length), RUN_DELAYS);
        addBothSides(animations, "ATTACK", spriteSheet, row(2, ATTACK_DELAYS.length), ATTACK_DELAYS);
        addBothSides(animations, "HURT", spriteSheet, row(3, HURT_DELAYS.length), HURT_DELAYS);
        addBothSides(animations, "DEATH", spriteSheet, row(4, DEATH_DELAYS.length), DEATH_DELAYS);
        addBothSides(animations, "APPEAR", spriteSheet, APPEAR_CELLS, APPEAR_DELAYS);
        return animations;
    }

    // NAME_RIGHT uses the art as drawn, NAME_LEFT flips it
    private static void addBothSides(HashMap<String, Frame[]> animations, String name, SpriteSheet spriteSheet, int[][] cells, int[] delays) {
        animations.put(name + "_RIGHT", frames(spriteSheet, cells, delays, false));
        animations.put(name + "_LEFT", frames(spriteSheet, cells, delays, true));
    }

    // the sheet's frames sit edge to edge (SpriteSheet.getSprite expects a 1px gap between them), so they're cut out here
    private static Frame[] frames(SpriteSheet spriteSheet, int[][] cells, int[] delays, boolean flip) {
        Frame[] frames = new Frame[cells.length];
        for (int i = 0; i < cells.length; i++) {
            BufferedImage cell = spriteSheet.getImage().getSubimage(cells[i][1] * FRAME_SIZE, cells[i][0] * FRAME_SIZE, FRAME_SIZE, FRAME_SIZE);
            FrameBuilder builder = new FrameBuilder(cell, delays[i])
                    .withScale(SCALE)
                    .withBounds(BOUNDS_X, BOUNDS_Y, BOUNDS_WIDTH, BOUNDS_HEIGHT);
            if (flip) {
                builder.withImageEffect(ImageEffect.FLIP_HORIZONTAL);
            }
            frames[i] = builder.build();
        }
        return frames;
    }

    // the cells {row, column} of the first `count` frames of a row
    private static int[][] row(int row, int count) {
        int[][] cells = new int[count][];
        for (int i = 0; i < count; i++) {
            cells[i] = new int[] {row, i};
        }
        return cells;
    }

    private static int[] repeat(int count, int delay) {
        int[] delays = new int[count];
        java.util.Arrays.fill(delays, delay);
        return delays;
    }

    private static int sum(int[] values) {
        return sum(values, values.length);
    }

    // the sum of the first `count` values
    private static int sum(int[] values, int count) {
        int total = 0;
        for (int i = 0; i < count; i++) {
            total += values[i];
        }
        return total;
    }
}
