package Enemies;

import Level.EnhancedMapTile;
import Level.FlagManager;
import Level.Map;
import Level.MapTile;
import Level.Player;
import Level.TileType;
import Utils.Point;

import java.util.ArrayList;
import java.util.Random;
import java.util.function.Predicate;

// Brings the VoidStalker into the second level (the house) at a random moment: some time after the player gets there
// (or restarts from a checkpoint), it materialises on a random patch of floor, as far from the player as the room allows,
// and from then on it hunts them. There's only ever one, and once it's destroyed it stays gone.
// It always finds the player: if they get it stuck in another room (two doors in quick succession), it materialises
// in theirs a few seconds later.
// PlayLevelScreen owns one of these: update() every frame of play, reset() when a game starts or restarts from a checkpoint.
public class VoidStalkerSpawner {
    // how long after reaching the house (or restarting) it takes to appear: somewhere between these, in frames
    private static final int MIN_DELAY = 20 * 60;
    private static final int MAX_DELAY = 50 * 60;
    // if no spot is free right now, try again after this long
    private static final int RETRY_DELAY = 60;
    // it appears at least this far from the player when the room is big enough (otherwise as far as it can)
    private static final float MIN_SPAWN_DISTANCE_IN_TILES = 5f;
    // how long it can be in a different room from the player before it finds them again
    private static final int LOST_FRAMES = 5 * 60;
    private static final int STALKER_ID = 900;

    private final Random random = new Random();
    private int delay;
    private VoidStalker stalker;
    private int lostTimer;

    public VoidStalkerSpawner() {
        reset();
    }

    // a fresh start: no stalker yet, and a new random wait before it comes
    public void reset() {
        stalker = null;
        lostTimer = 0;
        delay = MIN_DELAY + random.nextInt(MAX_DELAY - MIN_DELAY + 1);
    }

    public VoidStalker getStalker() {
        return stalker;
    }

    // room: where the player is now; onSecondLevel: true once the player is in the house;
    // isArriving: true for an enemy that's on its way through a door after the player (it isn't in any room until it arrives)
    public void update(Map room, Player player, FlagManager flags, boolean onSecondLevel, Predicate<Ghost> isArriving) {
        if (!onSecondLevel || flags.isFlagSet(VoidStalker.DEFEATED_FLAG) || player.isDead()) {
            return;
        }
        if (stalker == null) {
            if (isPlayerBusy(room, player)) {
                return;
            }
            if (delay > 0) {
                delay--;
                return;
            }
            VoidStalker newStalker = new VoidStalker(STALKER_ID, new Point(0, 0));
            if (placeFarFrom(room, player, newStalker)) {
                stalker = newStalker;
                stalker.appear(player);
            } else {
                delay = RETRY_DELAY;
            }
            return;
        }
        if (stalker.isBanished()) {
            return;
        }
        // it always knows where the player is: left behind in another room, it comes to theirs
        if (room.getNPCs().contains(stalker) || isArriving.test(stalker)) {
            lostTimer = 0;
            return;
        }
        lostTimer++;
        if (lostTimer >= LOST_FRAMES && !isPlayerBusy(room, player)) {
            Map oldRoom = stalker.getRoom();
            if (oldRoom != null) {
                oldRoom.getNPCs().remove(stalker);
            }
            if (placeFarFrom(room, player, stalker)) {
                stalker.appear(player);
                lostTimer = 0;
            } else {
                lostTimer = LOST_FRAMES - RETRY_DELAY;
            }
        }
    }

    // reading, a puzzle, dialogue or a cutscene: it waits until the player can run
    private static boolean isPlayerBusy(Map room, Player player) {
        return player.isLocked() || room.isBookOpen() || room.getPuzzleUI().isOpen() || room.getTextbox().isActive();
    }

    // puts the stalker on a random open tile at least MIN_SPAWN_DISTANCE_IN_TILES from the player
    // (or one of the furthest open tiles, in a small room) and adds it to the room; false if there's nowhere to put it
    private boolean placeFarFrom(Map room, Player player, VoidStalker enemy) {
        float tileWidth = room.getTileset().getScaledSpriteWidth();
        float tileHeight = room.getTileset().getScaledSpriteHeight();
        Point playerCenter = player.getCenter();
        float minDistance = MIN_SPAWN_DISTANCE_IN_TILES * tileWidth;

        enemy.setMap(room);
        ArrayList<Point> far = new ArrayList<>();
        ArrayList<Point> fallback = new ArrayList<>();
        float bestDistance = -1;
        for (int y = 0; y < room.getHeight(); y++) {
            for (int x = 0; x < room.getWidth(); x++) {
                if (!isOpen(room, x, y)) {
                    continue;
                }
                float centerX = (x + 0.5f) * tileWidth;
                float centerY = (y + 0.5f) * tileHeight;
                if (!enemy.canStandAt(centerX, centerY)) {
                    continue;
                }
                float dx = centerX - playerCenter.x;
                float dy = centerY - playerCenter.y;
                float distance = (float) Math.sqrt(dx * dx + dy * dy);
                Point tile = new Point(x, y);
                if (distance >= minDistance) {
                    far.add(tile);
                }
                // keep the furthest tiles (within half a tile of the furthest) in case none are far enough
                if (distance > bestDistance + tileWidth / 2) {
                    fallback.clear();
                    bestDistance = distance;
                }
                if (distance >= bestDistance - tileWidth / 2) {
                    fallback.add(tile);
                }
            }
        }
        ArrayList<Point> choices = far.isEmpty() ? fallback : far;
        if (choices.isEmpty()) {
            return false;
        }
        Point tile = choices.get(random.nextInt(choices.size()));
        MapTile mapTile = room.getMapTile((int) tile.x, (int) tile.y);
        enemy.setBoundsLocation(
                mapTile.getX() + (tileWidth - enemy.getBounds().getWidth()) / 2f,
                mapTile.getY() + (tileHeight - enemy.getBounds().getHeight()) / 2f);
        room.addNPC(enemy);
        return true;
    }

    // walkable floor with nothing solid on it, and not a door
    private static boolean isOpen(Map room, int x, int y) {
        MapTile tile = room.getMapTile(x, y);
        if (tile == null || tile.getTileType() != TileType.PASSABLE || tile.getInteractScript() != null) {
            return false;
        }
        for (EnhancedMapTile object : room.getEnhancedMapTiles()) {
            if (object.getTileType() == TileType.NOT_PASSABLE && object.intersects(tile)) {
                return false;
            }
        }
        return true;
    }
}
