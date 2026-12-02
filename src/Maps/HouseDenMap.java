package Maps;

import Level.EnhancedMapTile;
import Level.Map;
import Level.Trigger;
import Puzzles.PuzzleId;
import Scripts.Chapter2.GracePuzzleScript;
import Scripts.Chapter2.GraceScript;
import Scripts.Chapter2.GraceStory;
import Scripts.DoorScript;
import Tilesets.HouseDenTileset;
import Utils.Direction;
import Utils.Point;
import java.util.ArrayList;

// The den, through the left wall of the entrance hall: a sitting room around a fireplace that's still warm
// (see HouseDenTileset for the layout).
public class HouseDenMap extends Map {

    // where the player arrives from the entrance hall: the tile beside the door
    public static final int FROM_HALL_X = 9, FROM_HALL_Y = 6;

    // the embers in the fireplace let the player see a little further than in the rest of the house
    private static final float LIGHT_RADIUS = 280;

    // the second level is harder than the dungeon: every kind of enemy haunts the den, this many of each
    // (plus a creeper's stain), a new layout every time the room is built
    private static final int ENEMIES_OF_EACH_KIND = 1;

    public HouseDenMap() {
        super("HouseDenMap.txt", new HouseDenTileset());
        this.playerStartPosition = getMapTile(FROM_HALL_X, FROM_HALL_Y).getLocation();
        // nothing waits right where Grace comes in
        DungeonRoomSetup.addEveryEnemyKind(this, ENEMIES_OF_EACH_KIND, new Point(FROM_HALL_X, FROM_HALL_Y));
    }

    @Override
    public float getLightRadius() {
        return LIGHT_RADIUS;
    }

    // Grace's story: the father's music box by the piano (stand above it, face down) and the confession booth
    // in the top right (stand below it, face up)
    @Override
    public ArrayList<EnhancedMapTile> loadEnhancedMapTiles() {
        ArrayList<EnhancedMapTile> enhancedMapTiles = new ArrayList<>();
        enhancedMapTiles.add(GracePuzzleScript.at(this, 3, 7, GraceStory.MUSIC_BOX_PUZZLE, PuzzleId.MUSIC_BOX));
        enhancedMapTiles.add(GracePuzzleScript.at(this, 8, 2, GraceStory.CONFESSION_PUZZLE, PuzzleId.CONFESSION_BOOTH));
        return enhancedMapTiles;
    }

    // Grace's story: her first look at the den, as she walks in from the door
    @Override
    public ArrayList<Trigger> loadTriggers() {
        ArrayList<Trigger> triggers = new ArrayList<>();
        triggers.add(GraceScript.acrossColumn(this, 8, 1, 6, GraceStory.DEN_FLAG, GraceStory.DEN));
        return triggers;
    }

    @Override
    public void loadScripts() {
        // door on the right wall back to the entrance hall
        getMapTile(10, 6).setInteractScript(new DoorScript(HouseEntranceHallMap::new,
                HouseEntranceHallMap.FROM_DEN_X, HouseEntranceHallMap.FROM_DEN_Y, Direction.RIGHT));

        // Grace's story: the fireplace on the top wall can be examined
        for (int x = 4; x <= 6; x++) {
            getMapTile(x, 0).setInteractScript(GraceScript.always(GraceStory.DEN_FIREPLACE));
        }
    }
}
