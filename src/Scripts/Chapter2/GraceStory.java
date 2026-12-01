package Scripts.Chapter2;

import Level.FlagManager;
import Puzzles.PuzzleManager;

// Grace's story in Chapter 2 (the house): every line she (and the house) says, the puzzles that move it along,
// and the flags that make each moment play only once. All the writing is here so it can be edited in one place.
//
// The story is told in pieces that work in any order:
//   - the opening, when Grace takes her first steps out from under the gallery
//   - a short reaction the first time she walks into the den and the study, and a few things she can examine
//   - a reaction to each of the five Chapter 2 puzzles the first time it's solved
//   - three turning points that depend only on HOW MANY of those puzzles are solved (1, 3 and all 5),
//     never on which ones, so the story holds together whatever order the player takes
//   - the ending, at the front doors, once all five are solved
//
// Text rules (the game's textbox): one or two lines per page, split with \n, about 44 characters a line at most.
// The speaker is written at the start ("GRACE: "), narration goes in brackets.
public final class GraceStory {

    // ---------------------------------------------------------------- the Chapter 2 puzzles

    public static final String JUKEBOX_PUZZLE = "house_jukebox_circles";
    public static final String PUPPET_PUZZLE = "house_puppet_dances";
    public static final String STAINED_GLASS_PUZZLE = "house_stained_glass";
    public static final String MUSIC_BOX_PUZZLE = "house_music_box";
    public static final String CONFESSION_PUZZLE = "house_confession_booth";

    public static final String[] PUZZLES = {
        JUKEBOX_PUZZLE, PUPPET_PUZZLE, STAINED_GLASS_PUZZLE, MUSIC_BOX_PUZZLE, CONFESSION_PUZZLE
    };

    // how many of the five are solved
    public static int puzzlesSolved() {
        int solved = 0;
        for (String puzzle : PUZZLES) {
            if (PuzzleManager.isCompleted(puzzle)) {
                solved++;
            }
        }
        return solved;
    }

    public static boolean allPuzzlesSolved() {
        return puzzlesSolved() == PUZZLES.length;
    }

    // ---------------------------------------------------------------- flags (each moment plays once; checkpoints keep them)

    public static final String OPENING_FLAG = "grace_opening";
    public static final String DEN_FLAG = "grace_den";
    public static final String STUDY_FLAG = "grace_study";
    public static final String MILESTONE_FLAG_PREFIX = "grace_milestone_";
    public static final String PUZZLE_FLAG_PREFIX = "grace_puzzle_";
    public static final String ENDING_FLAG = "grace_chapter_two_complete";

    // plays a moment once: true the first time (and marks it played), false after that
    public static boolean firstTime(FlagManager flags, String flag) {
        if (flags == null || flags.isFlagSet(flag)) {
            return false;
        }
        flags.addFlag(flag, true);
        return true;
    }

    // ---------------------------------------------------------------- the opening (entrance hall)

    public static final String[] OPENING = {
        "(A grand hall. Dust, red carpet, silence.\nGrace doesn't remember coming in.)",
        "(Something cold is pressed into her palm.\nHer crucifix. She never takes it off.)",
        "GRACE: Okay. Breathe.\nYou've been in creepier churches.",
        "GRACE: Dad would say a house is only a house.\nDad says a lot of things.",
        "(Upstairs, something heavy drags across\nthe floor. Then it stops.)",
        "GRACE: All evil falls before faith.\nGo ahead. Try me.",
        "GRACE: First, a way out.\nThen I find out why I'm here."
    };

    // ---------------------------------------------------------------- rooms and things to examine

    public static final String[] DEN = {
        "(A fire still burns. Someone sat here\nnot long ago.)",
        "GRACE: Warm. Too warm.\nLike someone's been expecting me."
    };

    public static final String[] STUDY = {
        "(Hymnals and prayer books line the shelves.\nPages torn out and scattered on the floor.)",
        "GRACE: Dad had these same hymnals.\nHe'd hate to see them treated like this."
    };

    public static final String[] DEN_FIREPLACE = {
        "GRACE: The fire doesn't crackle.\nIt just... watches."
    };

    public static final String[] STUDY_DESK = {
        "(Letters, half written, in a careful hand\nthat keeps changing. None are finished.)",
        "GRACE: Someone's practicing\nbeing someone else."
    };

    public static final String[] STUDY_WINDOW = {
        "GRACE: Nothing out there. No trees,\nno stars. Just black."
    };

    // ---------------------------------------------------------------- the five puzzles (first time each is solved)

    public static final String[] JUKEBOX_SOLVED = {
        "(The jukebox plays the hymn through to the\nend, crackling, almost gentle.)",
        "GRACE: Dad hummed this when he thought\nI wasn't listening.",
        "GRACE: I was always listening."
    };

    public static final String[] PUPPET_SOLVED = {
        "(Five puppets take their bow. One wears\na black dress and a little gold cross.)",
        "GRACE: The man with the book... I know him.\nI dreamed I was him.",
        "GRACE: Someone's been playing with\nall of us."
    };

    public static final String[] STAINED_GLASS_SOLVED = {
        "(Light pours through the mended window.\nThe glass crucifix is the same as hers.)",
        "GRACE: Same cross. Exactly the same.\nHow does this house know that?"
    };

    public static final String[] MUSIC_BOX_SOLVED = {
        "(The music box winds down on the last note.)",
        "GRACE: He never sang in front of anyone.\nNot after the Church threw him out.",
        "GRACE: Just in the kitchen. Quietly.\nLike he was apologizing to someone."
    };

    public static final String[] CONFESSION_SOLVED = {
        "(The whispering stops. The candles\nsteady themselves.)",
        "GRACE: \"Hypocrite. Just like him.\"\nYeah. I've heard that one before.",
        "GRACE: Mostly from myself."
    };

    public static String[] puzzleLines(String puzzleId) {
        switch (puzzleId) {
            case JUKEBOX_PUZZLE: return JUKEBOX_SOLVED;
            case PUPPET_PUZZLE: return PUPPET_SOLVED;
            case STAINED_GLASS_PUZZLE: return STAINED_GLASS_SOLVED;
            case MUSIC_BOX_PUZZLE: return MUSIC_BOX_SOLVED;
            case CONFESSION_PUZZLE: return CONFESSION_SOLVED;
            default: return new String[0];
        }
    }

    // ---------------------------------------------------------------- turning points (by how many are solved)

    // after the first puzzle, whichever it is: the crucifix starts to change
    public static final String[] MILESTONE_ONE = {
        "(Her crucifix has gone cold. Colder than\nmetal should ever be.)",
        "GRACE: It's fine. It's old. It's fine."
    };

    // after the third: her father, and what she's afraid of
    public static final String[] MILESTONE_THREE = {
        "GRACE: Dad broke his vows to marry Mom.\nThe Church took everything else.",
        "GRACE: He kept praying anyway. Every night.\nI called him a hypocrite for it.",
        "(The gold on her crucifix has darkened,\nas if it's burning from the inside.)",
        "GRACE: What if he was right all along,\nand I'm the one who walked away?"
    };

    // after the fifth: the way out opens
    public static final String[] MILESTONE_FIVE = {
        "(Far below, chains rattle and fall.\nThe front doors.)",
        "GRACE: That's it, then. Whatever this house\nwants from me, it's waiting by the door."
    };

    public static String[] milestoneLines(int solved) {
        switch (solved) {
            case 1: return MILESTONE_ONE;
            case 3: return MILESTONE_THREE;
            case 5: return MILESTONE_FIVE;
            default: return new String[0];
        }
    }

    // ---------------------------------------------------------------- the front doors and the ending

    // before all five are solved (the hall's original message)
    public static final String[] FRONT_DOORS_CHAINED = {
        "The front doors are chained shut.\nFrom the outside."
    };

    public static final String[] ENDING = {
        "(The chains lie in a heap. The doors\nstand open onto perfect dark.)",
        "TENANT: Leaving so soon, little believer?",
        "TENANT: You came here so sure. Evil has a\nface, and faith makes it fall.",
        "TENANT: Look at your cross, Grace.\nIt's as black as anything in this house.",
        "GRACE: Yeah. I see it.",
        "GRACE: I don't know if God hears me. I don't\nknow if Dad was right, or if I am.",
        "GRACE: But I'm not putting it down.\nFaith isn't knowing. It's staying.",
        "(The crucifix is still dark.\nIt's still hers.)",
        "TENANT: We'll see how long you stay.",
        "(Grace steps toward the dark.\nThis time, the house lets her go.)"
    };

    // the doors after the ending
    public static final String[] FRONT_DOORS_AFTER = {
        "GRACE: Nothing but dark out there.\nOne step at a time."
    };

    private GraceStory() { }
}
