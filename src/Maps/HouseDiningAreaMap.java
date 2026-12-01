package Maps;

import Level.Map;
import Scripts.DoorScript;
import Tilesets.HouseDiningAreaTileset;
import Utils.Direction;

// The den, through the left wall of the entrance hall: a sitting room around a fireplace that's still warm
// (see HouseDenTileset for the layout).
public class HouseDiningAreaMap extends Map {

    // where the player arrives from the entrance hall: the tile beside the door
    public static final int FROM_HALL_X = 7, FROM_HALL_Y = 21;

    // the embers in the fireplace let the player see a little further than in the rest of the house
    private static final float LIGHT_RADIUS = 280;

    public HouseDiningAreaMap() {
        super("HouseDiningAreaMap.txt", new HouseDiningAreaTileset());
        this.playerStartPosition = getMapTile(FROM_HALL_X, FROM_HALL_Y).getLocation();
    }

    @Override
    public float getLightRadius() {
        return LIGHT_RADIUS;
    }

    @Override
    public void loadScripts() {
        // door on the right wall back to the entrance hall
        getMapTile(10, 6).setInteractScript(new DoorScript(HouseEntranceHallMap::new,
                HouseEntranceHallMap.FROM_DEN_X, HouseEntranceHallMap.FROM_DEN_Y, Direction.RIGHT));
    }
}
