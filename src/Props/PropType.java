package Props;

import Engine.ImageLoader;
import GameObject.Rectangle;

import java.awt.image.BufferedImage;

// Every piece of furniture and decoration from the house rooms, cut out of the room pictures so it can go in any map.
// The pictures are in Resources/Props (see Resources/Props/catalog.png for all of them side by side), and
// src/Props/README.md explains how to put them in a map.
// Pictures are 32px to a tile and drawn at 2x, like the room tilesets, so they match the house rooms exactly.
// Rugs and carpet runners aren't here: they come in any size, see Rug.
public enum PropType {

    // ---- from the den
    GRANDFATHER_CLOCK("grandfather_clock.png", Kind.FURNITURE),
    PORTRAIT("portrait.png", Kind.WALL),
    // the hearth along its bottom edge can be walked on
    FIREPLACE("fireplace.png", Kind.FURNITURE, new Rectangle(4, 0, 96, 31)),
    RADIO("radio.png", Kind.FURNITURE),
    ARMCHAIR_RED_FACING_RIGHT("armchair_red_facing_right.png", Kind.FURNITURE),
    ARMCHAIR_RED_FACING_LEFT("armchair_red_facing_left.png", Kind.FURNITURE),
    COFFEE_TABLE("coffee_table.png", Kind.FURNITURE),
    SOFA_GREEN("sofa_green.png", Kind.FURNITURE),
    // a low cabinet with books on it, drawn against a left wall (drawer at the bottom)
    SIDEBOARD("sideboard.png", Kind.FURNITURE),
    PIANO("piano.png", Kind.FURNITURE),
    // a small round table with a lit lamp on it
    LAMP_TABLE("lamp_table.png", Kind.FURNITURE),
    // a small window with a curtain either side, for a bottom wall
    WINDOW_CURTAINED("window_curtained.png", Kind.WALL),
    COBWEB_TOP_LEFT("cobweb_top_left.png", Kind.FLOOR),
    COBWEB_TOP_RIGHT("cobweb_top_right.png", Kind.FLOOR),
    COBWEB_BOTTOM_LEFT("cobweb_bottom_left.png", Kind.FLOOR),
    COBWEB_BOTTOM_RIGHT("cobweb_bottom_right.png", Kind.FLOOR),

    // ---- from the entrance hall
    // a door seen from the front, for a top wall
    DOOR_TOP_WALL("door_top_wall.png", Kind.FURNITURE),
    // a door in a left or right wall (its handle is on the side facing into the room)
    DOOR_LEFT_WALL("door_left_wall.png", Kind.FURNITURE),
    DOOR_RIGHT_WALL("door_right_wall.png", Kind.FURNITURE),
    // a door with a padlocked bar across it and light showing underneath
    DOOR_LOCKED("door_locked.png", Kind.FURNITURE),
    // double front doors chained shut, for a bottom wall
    FRONT_DOORS_CHAINED("front_doors_chained.png", Kind.FURNITURE),
    WALL_SCONCE("wall_sconce.png", Kind.WALL),
    // a flight of carpeted stairs climbing towards the top of the screen (3 x 6 tiles), walked on like floor
    STAIRCASE("staircase.png", Kind.FLOOR),
    // the square post at the end of a banister or railing
    NEWEL_POST("newel_post.png", Kind.FURNITURE),
    // a railing running left to right (the edge of a gallery or landing)
    BALUSTRADE("balustrade.png", Kind.FURNITURE),
    // a handrail running up and down (the side of a staircase)
    BANISTER("banister.png", Kind.FURNITURE),
    DEAD_POTTED_PLANT("dead_potted_plant.png", Kind.FURNITURE),
    ROUND_TABLE_CANDELABRA("round_table_candelabra.png", Kind.FURNITURE),
    COAT_STAND("coat_stand.png", Kind.FURNITURE),
    UMBRELLA_STAND("umbrella_stand.png", Kind.FURNITURE),
    BLOOD_STAIN_LARGE("blood_stain_large.png", Kind.FLOOR),

    // ---- from the study
    // three bays of full bookshelves, for standing against a top wall (cobwebs on its left end)
    BOOKSHELF_WIDE("bookshelf_wide.png", Kind.FURNITURE),
    // a tall window with red curtains, for a top wall
    WINDOW_TALL_CURTAINED("window_tall_curtained.png", Kind.WALL),
    // a big desk with a typewriter, papers, an inkwell and a lamp on it
    DESK("desk.png", Kind.FURNITURE),
    DESK_CHAIR("desk_chair.png", Kind.FURNITURE),
    // a long cabinet with books on it, drawn against a right wall (drawer at the bottom)
    SIDEBOARD_LONG("sideboard_long.png", Kind.FURNITURE),
    // a stack of filing cabinets against a left wall, a drawer pulled out
    FILING_CABINET("filing_cabinet.png", Kind.FURNITURE),
    ARMCHAIR_GREEN_FACING_LEFT("armchair_green_facing_left.png", Kind.FURNITURE),
    GLOBE("globe.png", Kind.FURNITURE),
    // loose sheets of paper on the floor
    PAPER_1("paper_1.png", Kind.FLOOR),
    PAPER_2("paper_2.png", Kind.FLOOR),
    BLOOD_STAIN_SMALL("blood_stain_small.png", Kind.FLOOR);

    // how a prop sits in the room
    public enum Kind {
        // stands on the floor and blocks the player (across its whole picture, unless it says otherwise)
        FURNITURE,
        // lies flat on the floor: the player walks over it, and it's drawn under everything else
        FLOOR,
        // hangs on a wall: it doesn't block the player itself, the wall tile behind it does
        WALL
    }

    private final String imageFileName;
    private final Kind kind;
    // the part of the picture that blocks the player, in the picture's own pixels (null = all of it)
    private final Rectangle solidArea;
    // loaded the first time a prop of this type is made, then shared by all of them
    private BufferedImage image;

    PropType(String imageFileName, Kind kind) {
        this(imageFileName, kind, null);
    }

    PropType(String imageFileName, Kind kind, Rectangle solidArea) {
        this.imageFileName = imageFileName;
        this.kind = kind;
        this.solidArea = solidArea;
    }

    public BufferedImage getImage() {
        if (image == null) {
            image = ImageLoader.loadWithAlpha("Props/" + imageFileName);
        }
        return image;
    }

    public Kind getKind() {
        return kind;
    }

    public boolean blocksPlayer() {
        return kind == Kind.FURNITURE;
    }

    public boolean isOnFloor() {
        return kind == Kind.FLOOR;
    }

    // the part of the picture that blocks the player, in the picture's own pixels
    public Rectangle getSolidArea() {
        if (solidArea != null) {
            return solidArea;
        }
        return new Rectangle(0, 0, getImage().getWidth(), getImage().getHeight());
    }

    // the picture's size in pixels (32 to a tile)
    public int getWidth() {
        return getImage().getWidth();
    }

    public int getHeight() {
        return getImage().getHeight();
    }
}
