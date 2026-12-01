package EnhancedMapTiles;

import Builders.FrameBuilder;
import Enemies.NecromancerBoss;
import Engine.GraphicsHandler;
import Engine.ImageLoader;
import Engine.SoundPlayer;
import GameObject.Frame;
import GameObject.GameObject;
import GameObject.SpriteSheet;
import Level.EnhancedMapTile;
import Level.FlagManager;
import Level.Player;
import Level.Script;
import Level.TileType;
import Maps.DungeonSecretRoomMap;
import Utils.Point;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Random;

// A door edged in golden light that appears in the left wall of the Necromancer's room once it has crumbled to ash.
// It's the way out of the dungeon: going through it turns Dean into Grace (see GoldenDoorScript), up in the house.
// Until then it isn't there at all (the wall looks whole, and nothing can be used there). When it appears it fades in
// with a burst of light, its glow and motes of light spilling into the room, and it opens with E (stand beside it).
// The wall it's set into is what blocks the player, the door itself never does.
// Coming back to the room later, or restarting after the Chapter 1 card, it's already there.
public class GoldenDoor extends EnhancedMapTile {
    // the art is 14x40 and drawn at 2x, the same scale as the room tilesets: as thick as the wall, a tile and a bit tall
    private static final int SCALE = 2;
    private static final BufferedImage DOOR = ImageLoader.loadWithAlpha("golden_door.png");
    public static final int WIDTH = DOOR.getWidth() * SCALE;
    public static final int HEIGHT = DOOR.getHeight() * SCALE;

    // how long it takes to fade in, in frames
    private static final int APPEAR_FRAMES = 120;
    private static final Color GOLD = new Color(255, 196, 84);
    private static final Color PALE_GOLD = new Color(255, 238, 190);
    // how long a mote of light lives as it drifts up from the door
    private static final int MOTE_FRAMES = 90;

    private enum State { HIDDEN, APPEARING, OPEN }
    private State state = State.HIDDEN;
    private int timer = 0;
    private int glowTimer = 0;
    private final NecromancerBoss boss;
    // the door's DoorScript, only given to it once it has fully appeared
    private final Script doorScript;
    private final Random random = new Random();
    // motes of light drifting up from the doorway: {x offset, y offset, age}
    private final ArrayList<float[]> motes = new ArrayList<>();

    // location is the top-left corner of the door's art
    public GoldenDoor(Point location, NecromancerBoss boss, Script doorScript) {
        super(location.x, location.y, new SpriteSheet(DOOR, DOOR.getWidth(), DOOR.getHeight()), TileType.PASSABLE);
        this.boss = boss;
        this.doorScript = doorScript;
        setIsUncollidable(true);
        isUpdateOffScreen = true;
    }

    public boolean isOpen() {
        return state == State.OPEN;
    }

    private boolean isChapterComplete() {
        FlagManager flags = map == null ? null : map.getFlagManager();
        return flags != null && flags.isFlagSet(DungeonSecretRoomMap.CHAPTER_COMPLETE_FLAG);
    }

    @Override
    public void update(Player player) {
        super.update(player);
        glowTimer++;

        if (state == State.HIDDEN) {
            // the Necromancer has finished crumbling (or was already beaten when the room was built)
            if (boss.isBanished()) {
                if (isChapterComplete()) {
                    open();
                } else {
                    state = State.APPEARING;
                    timer = 0;
                    SoundPlayer.play("levelUp.wav");
                }
            }
        } else if (state == State.APPEARING) {
            timer++;
            if (timer >= APPEAR_FRAMES) {
                open();
            }
        }
        updateMotes();
    }

    private void open() {
        state = State.OPEN;
        if (getInteractScript() == null) {
            setInteractScript(doorScript);
            map.initializeScript(doorScript);
        }
    }

    private void updateMotes() {
        if (state == State.HIDDEN) {
            return;
        }
        // they slip out around the door's edge on the room side and drift up and away from the wall
        if (glowTimer % 7 == 0) {
            motes.add(new float[] { WIDTH - 6 + random.nextFloat() * 8, 10 + random.nextFloat() * (HEIGHT - 20), 0 });
        }
        for (Iterator<float[]> it = motes.iterator(); it.hasNext(); ) {
            float[] mote = it.next();
            mote[1] -= 0.45f;
            mote[0] += 0.25f + (float) Math.sin((mote[2] + mote[1]) / 12.0) * 0.3f;
            mote[2]++;
            if (mote[2] >= MOTE_FRAMES) {
                it.remove();
            }
        }
    }

    // how far through fading in it is, eased (1 once it's fully there)
    private float appeared() {
        if (state == State.OPEN) {
            return 1f;
        }
        float progress = timer / (float) APPEAR_FRAMES;
        return 1f - (1f - progress) * (1f - progress);
    }

    // the camera draws enhanced map tiles through drawBottomLayer, so the door itself is drawn here
    @Override
    public void drawBottomLayer(GraphicsHandler graphicsHandler) {
        if (state == State.HIDDEN) {
            return;
        }
        drawDoor(graphicsHandler, appeared());
    }

    private void drawDoor(GraphicsHandler graphicsHandler, float alpha) {
        int x = Math.round(getCalibratedXLocation());
        int y = Math.round(getCalibratedYLocation());
        Graphics2D g = graphicsHandler.getGraphics();
        Composite oldComposite = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, alpha))));
        graphicsHandler.drawImage(DOOR, x, y, WIDTH, HEIGHT);
        g.setComposite(oldComposite);
    }

    // the door shines through the dark: a warm pulsing halo, a burst of light as it appears, and motes drifting up
    @Override
    public void drawAboveDarkness(GraphicsHandler graphicsHandler) {
        if (state == State.HIDDEN) {
            return;
        }
        float x = getCalibratedXLocation();
        float y = getCalibratedYLocation();
        // the light falls out of the door into the room, so the glow sits on the room side of it
        float centerX = x + WIDTH;
        float centerY = y + HEIGHT * 0.5f;
        Graphics2D g = graphicsHandler.getGraphics();
        float strength = appeared();

        float pulse = 0.55f + 0.12f * (float) Math.sin(glowTimer / 25.0);
        RitualFire.glow(g, centerX, centerY, 110, GOLD, pulse * strength);
        if (state == State.APPEARING) {
            float progress = timer / (float) APPEAR_FRAMES;
            RitualFire.glow(g, centerX, centerY, 60 + 160 * progress, PALE_GOLD, 1f - progress);
        }
        // the door itself stays visible in the dark, so the player can find it from across the room
        drawDoor(graphicsHandler, 0.9f * strength);

        for (float[] mote : motes) {
            float life = 1f - mote[2] / MOTE_FRAMES;
            RitualFire.glow(g, x + mote[0], y + mote[1], 5, PALE_GOLD, life * strength);
        }
    }

    @Override
    protected GameObject loadBottomLayer(SpriteSheet spriteSheet) {
        Frame frame = new FrameBuilder(spriteSheet.getSubImage(0, 0)).withScale(SCALE).build();
        return new GameObject(x, y, frame);
    }
}
