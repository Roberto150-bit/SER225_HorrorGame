# Props: furniture and decorations for any map

Every piece of furniture and decoration from the house rooms (den, entrance hall and study) has been cut out as its own transparent picture. You can put any of them in any map with one line. Rugs and carpet runners are drawn in code, so they come in any size.

**See them all:** [Resources/Props/catalog.png](../../Resources/Props/catalog.png). A pink outline means the prop blocks the player.

![catalog](../../Resources/Props/catalog.png)

## Putting props in a map

Add them in your map's `loadEnhancedMapTiles()`:

```java
@Override
public ArrayList<EnhancedMapTile> loadEnhancedMapTiles() {
    ArrayList<EnhancedMapTile> enhancedMapTiles = new ArrayList<>();

    // a 6 x 4 tile rug, starting at tile (2, 2)
    enhancedMapTiles.add(Rug.atTile(this, 2, 2, 6, 4, RugStyle.GREEN));

    // furniture, by tile
    enhancedMapTiles.add(Prop.atTile(this, PropType.SOFA_GREEN, 3, 5));
    enhancedMapTiles.add(Prop.atTile(this, PropType.LAMP_TABLE, 8, 7));
    enhancedMapTiles.add(Prop.atTile(this, PropType.PORTRAIT, 2, 0));

    // fractions nudge a prop off the grid: half way across tile 4
    enhancedMapTiles.add(Prop.atTile(this, PropType.COFFEE_TABLE, 4.5f, 3));

    // mirrored: the green armchair faces left, so flip it to face right
    enhancedMapTiles.add(Prop.atTile(this, PropType.ARMCHAIR_GREEN_FACING_LEFT, 2, 3, ImageEffect.FLIP_HORIZONTAL));

    return enhancedMapTiles;
}
```

Imports: `Props.Prop`, `Props.PropType`, `Props.Rug`, `Props.RugStyle` (and `GameObject.ImageEffect` for flipping).

- **`Prop.atTile(map, type, tileX, tileY)`** centres the prop on the tiles it covers. Those are the tiles starting at `(tileX, tileY)`, as many as the prop's size rounded to whole tiles. So a lamp table sits in the middle of its tile, and a 3-tile sofa lines up with the 3 tiles from `tileX`.
- **`new Prop(type, new Point(x, y))`** puts the picture's top-left corner at an exact pixel position instead.
- **`Rug.atTile(map, tileX, tileY, width, height, style)`** covers exactly those tiles. The styles are `GREEN` (the den), `RED` (the hall), `BURGUNDY` (the study) and `RUNNER_RED` (the hall's long carpets: gold stripes down the long sides, open ends). A runner runs whichever way is longer.

## What blocks the player

Each `PropType` is one of three kinds:

| Kind | Examples | Blocks the player? |
|---|---|---|
| `FURNITURE` | sofa, desk, piano, doors, railings | Yes, across its whole picture. The fireplace's hearth is the exception: you can walk on it. |
| `FLOOR` | rugs, blood stains, papers, cobwebs, the staircase | No. These are always drawn under everything else. |
| `WALL` | portraits, windows, the sconce | No. Put them on wall tiles; the wall behind them does the blocking. |

Make sure solid furniture doesn't cover the player's start tile or the spot a door drops them on.

**Draw order:** anything with `isOnFloor()` (rugs, stains, papers…) is drawn before every other enhanced map tile. Furniture always stands on a rug, whatever order you add them in. Without this, the first thing added would be drawn on top.

## Doors and other props you can use

A prop takes an interact script like any map tile:

```java
Prop door = Prop.atTile(this, PropType.DOOR_RIGHT_WALL, 10, 6);
door.setInteractScript(new DoorScript(HouseEntranceHallMap::new, 1, 10, Direction.RIGHT));
enhancedMapTiles.add(door);
```

## Where the pictures came from

They were cut out of the house room pictures in [RoomMakerFiles/](../../RoomMakerFiles/). They're stored at 32px per tile and drawn at 2x, the same as the room tilesets, so they match the house rooms exactly.

- **Baked-in lighting:** some props still carry the room's lighting. The radio is lit by the den's fire, and the desk by its green lamp.
- **Cobweb:** the bookshelf has a cobweb over its left end.

## Adding a new prop

1. Save a PNG with a transparent background (real alpha, not magenta) in `Resources/Props/`, at 32px per tile.
2. Add a line to `PropType` with its file name and kind. If only part of it should block the player, pass a `Rectangle` in the picture's own pixels (see `FIREPLACE`).
3. Update the catalog picture if you can, so everyone can see it.
