package Maps;

import Level.EnhancedMapTile;
import Level.Map;
import Level.Trigger;
import Puzzles.PuzzleId;
import Scripts.Chapter2.GracePuzzleScript;
import Scripts.Chapter2.GraceScript;
import Scripts.Chapter2.GraceStory;
import Scripts.DoorScript;
import Scripts.SimpleTextScript;
import Tilesets.HouseEntranceHallTileset;
import Utils.Direction;
import Utils.Point;
import java.util.ArrayList;

// The entrance hall of the house above the dungeon, where the second level starts: going through the golden door that
// appears in the Necromancer's room turns Dean into Grace, and she comes up through the cellar door under the gallery.
// Two great staircases climb the side walls to a gallery along the top of the room (see HouseEntranceHallTileset for the layout).
// The den is through the left wall, the study through the right, and the dining area through the door off the gallery
// at the top of the stairs. The cellar door locks behind Grace (there's no going back down to the dungeon), and the
// front doors are chained until her puzzles are solved.
public class HouseEntranceHallMap extends Map {

    // where the player arrives from each neighbouring room: the tile beside that room's door
    // (coming up from below, they come through the cellar door under the gallery and stand just in front of it)
    public static final int FROM_DEN_X = 1, FROM_DEN_Y = 10;
    public static final int FROM_STUDY_X = 13, FROM_STUDY_Y = 10;
    public static final int FROM_BELOW_X = 7, FROM_BELOW_Y = 5;
    // coming back from the dining area: on the gallery, just below the door at the top of the stairs
    public static final int FROM_DINING_X = 7, FROM_DINING_Y = 1;

    // set the first time the player reaches the house, which is a checkpoint
    public static final String REACHED_FLAG = "house_reached";

    // the second level is harder than the dungeon: every kind of enemy roams the hall, this many of each
    // (plus a creeper's stain), a new layout every time the room is built
    private static final int ENEMIES_OF_EACH_KIND = 2;

    public HouseEntranceHallMap() {
        super("HouseEntranceHallMap.txt", new HouseEntranceHallTileset());
        this.playerStartPosition = getMapTile(FROM_BELOW_X, FROM_BELOW_Y).getLocation();
        // nothing waits right where Grace comes in, from below or from any of the other rooms
        DungeonRoomSetup.addEveryEnemyKind(this, ENEMIES_OF_EACH_KIND, new Point(FROM_BELOW_X, FROM_BELOW_Y),
                new Point(FROM_DEN_X, FROM_DEN_Y), new Point(FROM_STUDY_X, FROM_STUDY_Y),
                new Point(FROM_DINING_X, FROM_DINING_Y));
    }

    // Grace's story: two of the five Chapter 2 puzzles, in the bottom corners of the hall
    // (stand above them and face down)
    @Override
    public ArrayList<EnhancedMapTile> loadEnhancedMapTiles() {
        ArrayList<EnhancedMapTile> enhancedMapTiles = new ArrayList<>();
        enhancedMapTiles.add(GracePuzzleScript.at(this, 3, 11, GraceStory.JUKEBOX_PUZZLE, PuzzleId.JUKEBOX_CIRCLES));
        enhancedMapTiles.add(GracePuzzleScript.at(this, 11, 11, GraceStory.PUPPET_PUZZLE, PuzzleId.PUPPET_DANCES));
        return enhancedMapTiles;
    }

    // Grace's story: the opening plays as she first steps out from under the gallery
    @Override
    public ArrayList<Trigger> loadTriggers() {
        ArrayList<Trigger> triggers = new ArrayList<>();
        triggers.add(GraceScript.acrossRow(this, 5, 9, 9, GraceStory.OPENING_FLAG, GraceStory.OPENING));
        return triggers;
    }

    @Override
    public void loadScripts() {
        // door on the left wall to the den
        getMapTile(0, 10).setInteractScript(new DoorScript(HouseDenMap::new,
                HouseDenMap.FROM_HALL_X, HouseDenMap.FROM_HALL_Y, Direction.LEFT));

        // door on the right wall to the study
        getMapTile(14, 10).setInteractScript(new DoorScript(HouseStudyMap::new,
                HouseStudyMap.FROM_HALL_X, HouseStudyMap.FROM_HALL_Y, Direction.RIGHT));

        // the cellar door under the gallery that Grace came up through: it locks behind her, the second level doesn't go back down
        getMapTile(7, 4).setInteractScript(lockedMessage(
                "The cellar door has locked behind her.\nThere's no going back down."));

        // the front doors, in the middle of the bottom wall: chained until the five Chapter 2 puzzles are solved,
        // then Grace's story ends here (see Scripts/Chapter2/GraceStory)
        getMapTile(7, 12).setInteractScript(GraceScript.frontDoors());

        // the door off the gallery at the top of the stairs, to the dining area (Grace walks in through its bottom doors)
        getMapTile(7, 0).setInteractScript(new DoorScript(HouseDiningAreaMap::new,
                HouseDiningAreaMap.FROM_HALL_X, HouseDiningAreaMap.FROM_HALL_Y, Direction.UP));
    }

    // a door that only shows a message, with the lock icon over it like a locked DoorScript
    private static SimpleTextScript lockedMessage(String message) {
        return new SimpleTextScript(message) {
            @Override
            public boolean isLocked() {
                return true;
            }
        };
    }
}
