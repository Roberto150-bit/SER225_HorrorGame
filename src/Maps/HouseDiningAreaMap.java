package Maps;

import Level.Map;
import Scripts.DoorScript;
import Tilesets.HouseDiningAreaTileset;
import Utils.Direction;
import Utils.Point;

// The dining area, through the door at the top of the entrance hall's gallery: a bar along the top wall, four dining
// tables down a long carpet, a fireplace and a piano at the bottom (see HouseDiningAreaTileset for the layout).
// The way in and out is the double doors in the middle of the bottom wall.
public class HouseDiningAreaMap extends Map {

    // where the player arrives from the entrance hall: the tile just inside the double doors
    public static final int FROM_HALL_X = 7, FROM_HALL_Y = 20;

    // the fire in the fireplace lets the player see a little further than in the rest of the house
    private static final float LIGHT_RADIUS = 280;

    // the second level is harder than the dungeon: every kind of enemy haunts the dining area, this many of each
    // (plus a creeper's stain), a new layout every time the room is built
    private static final int ENEMIES_OF_EACH_KIND = 2;

    public HouseDiningAreaMap() {
        super("HouseDiningAreaMap.txt", new HouseDiningAreaTileset());
        this.playerStartPosition = getMapTile(FROM_HALL_X, FROM_HALL_Y).getLocation();
        // nothing waits right where Grace comes in
        DungeonRoomSetup.addEveryEnemyKind(this, ENEMIES_OF_EACH_KIND, new Point(FROM_HALL_X, FROM_HALL_Y));
    }

    @Override
    public float getLightRadius() {
        return LIGHT_RADIUS;
    }

    @Override
    public void loadScripts() {
        // the double doors in the bottom wall, back out to the gallery of the entrance hall
        getMapTile(7, 21).setInteractScript(new DoorScript(HouseEntranceHallMap::new,
                HouseEntranceHallMap.FROM_DINING_X, HouseEntranceHallMap.FROM_DINING_Y, Direction.DOWN));
    }
}
