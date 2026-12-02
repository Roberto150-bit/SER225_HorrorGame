package Maps;

import Level.EnhancedMapTile;
import Level.Map;
import Level.Trigger;
import Puzzles.PuzzleId;
import Scripts.Chapter2.GracePuzzleScript;
import Scripts.Chapter2.GraceScript;
import Scripts.Chapter2.GraceStory;
import Scripts.DoorScript;
import Tilesets.HouseStudyTileset;
import Utils.Direction;
import Utils.Point;
import java.util.ArrayList;

// The study, through the right wall of the entrance hall: an old office lined with bookshelves
// (see HouseStudyTileset for the layout).
public class HouseStudyMap extends Map {

    // where the player arrives from the entrance hall: the tile beside the door
    public static final int FROM_HALL_X = 1, FROM_HALL_Y = 5;

    // the second level is harder than the dungeon: every kind of enemy haunts the study, this many of each
    // (plus a creeper's stain), a new layout every time the room is built
    private static final int ENEMIES_OF_EACH_KIND = 1;

    public HouseStudyMap() {
        super("HouseStudyMap.txt", new HouseStudyTileset());
        this.playerStartPosition = getMapTile(FROM_HALL_X, FROM_HALL_Y).getLocation();
        // nothing waits right where Grace comes in
        DungeonRoomSetup.addEveryEnemyKind(this, ENEMIES_OF_EACH_KIND, new Point(FROM_HALL_X, FROM_HALL_Y));
    }

    // Grace's story: the shattered stained glass, by the bookshelves in the top left (stand below it, face up)
    @Override
    public ArrayList<EnhancedMapTile> loadEnhancedMapTiles() {
        ArrayList<EnhancedMapTile> enhancedMapTiles = new ArrayList<>();
        enhancedMapTiles.add(GracePuzzleScript.at(this, 2, 2, GraceStory.STAINED_GLASS_PUZZLE, PuzzleId.STAINED_GLASS));
        return enhancedMapTiles;
    }

    // Grace's story: her first look at the study, as she walks in from the door
    @Override
    public ArrayList<Trigger> loadTriggers() {
        ArrayList<Trigger> triggers = new ArrayList<>();
        triggers.add(GraceScript.acrossColumn(this, 2, 2, 7, GraceStory.STUDY_FLAG, GraceStory.STUDY));
        return triggers;
    }

    @Override
    public void loadScripts() {
        // door on the left wall back to the entrance hall
        getMapTile(0, 5).setInteractScript(new DoorScript(HouseEntranceHallMap::new,
                HouseEntranceHallMap.FROM_STUDY_X, HouseEntranceHallMap.FROM_STUDY_Y, Direction.LEFT));

        // Grace's story: the desk in the middle and the window on the top wall can be examined
        for (int x = 4; x <= 6; x++) {
            getMapTile(x, 3).setInteractScript(GraceScript.always(GraceStory.STUDY_DESK));
            getMapTile(x, 0).setInteractScript(GraceScript.always(GraceStory.STUDY_WINDOW));
        }
    }
}
