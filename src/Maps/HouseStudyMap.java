package Maps;

import Level.Map;
import Scripts.DoorScript;
import Tilesets.HouseStudyTileset;
import Utils.Direction;

// The study, through the right wall of the entrance hall: an old office lined with bookshelves
// (see HouseStudyTileset for the layout).
public class HouseStudyMap extends Map {

    // where the player arrives from the entrance hall: the tile beside the door
    public static final int FROM_HALL_X = 1, FROM_HALL_Y = 5;

    public HouseStudyMap() {
        super("HouseStudyMap.txt", new HouseStudyTileset());
        this.playerStartPosition = getMapTile(FROM_HALL_X, FROM_HALL_Y).getLocation();
    }

    @Override
    public void loadScripts() {
        // door on the left wall back to the entrance hall
        getMapTile(0, 5).setInteractScript(new DoorScript(HouseEntranceHallMap::new,
                HouseEntranceHallMap.FROM_STUDY_X, HouseEntranceHallMap.FROM_STUDY_Y, Direction.LEFT));
    }
}
