package Scripts.Chapter2;

import Level.FlagManager;
import Level.GameListener;
import Level.Map;
import Level.MapTile;
import Level.Script;
import Level.ScriptState;
import Level.Trigger;
import ScriptActions.LockPlayerScriptAction;
import ScriptActions.ScriptAction;
import ScriptActions.UnlockPlayerScriptAction;
import Scripts.GoldenDoorScript;
import java.util.ArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

// A piece of Grace's story: the player is held still while the lines play, then let go.
// once(...)    plays the lines the first time only (the flag remembers it, and checkpoints keep the flag)
// always(...)  plays them every time (things she can examine)
// Lines only play while the game is being played as Grace, so none of this can leak into Chapter 1.
public class GraceScript extends Script {

    private final Function<Map, String[]> lines;
    private final BooleanSupplier locked;

    public GraceScript(Function<Map, String[]> lines, BooleanSupplier locked) {
        this.lines = lines;
        this.locked = locked;
    }

    public static GraceScript once(String flag, String[] text) {
        return new GraceScript(map -> isGrace(map) && GraceStory.firstTime(map.getFlagManager(), flag) ? text : null,
                () -> false);
    }

    public static GraceScript always(String[] text) {
        return new GraceScript(map -> isGrace(map) ? text : null, () -> false);
    }

    // the front doors: chained (with the lock icon) until all five puzzles are solved, then the ending, once,
    // followed by the "Chapter 2 Complete" card (the same card that ends Chapter 1)
    public static GraceScript frontDoors() {
        return new GraceScript(map -> {
            if (!GraceStory.allPuzzlesSolved()) {
                return GraceStory.FRONT_DOORS_CHAINED;
            }
            if (GraceStory.firstTime(map.getFlagManager(), GraceStory.ENDING_FLAG)) {
                map.getFlagManager().addFlag(END_CARD_PENDING, true);
                return GraceStory.ENDING;
            }
            return GraceStory.FRONT_DOORS_AFTER;
        }, () -> !GraceStory.allPuzzlesSolved());
    }

    // set while the ending plays, so the card goes up once its last line is read
    private static final String END_CARD_PENDING = "grace_end_card_pending";

    // a play-once moment that starts when Grace walks across a thin line through the middle of a row of tiles
    // (from tile x1 to x2 on row y) -- kept off the tile she arrives on, so it waits for her to move
    public static Trigger acrossRow(Map map, int x1, int x2, int y, String flag, String[] text) {
        MapTile first = map.getMapTile(x1, y);
        float tile = map.getTileset().getScaledSpriteWidth();
        return new Trigger(first.getX(), first.getY() + tile / 2f - 2, Math.round((x2 - x1 + 1) * tile), 4,
                once(flag, text), flag);
    }

    // the same, as a line down the middle of a column of tiles (from tile y1 to y2 in column x)
    public static Trigger acrossColumn(Map map, int x, int y1, int y2, String flag, String[] text) {
        MapTile first = map.getMapTile(x, y1);
        float tile = map.getTileset().getScaledSpriteHeight();
        return new Trigger(first.getX() + tile / 2f - 2, first.getY(), 4, Math.round((y2 - y1 + 1) * tile),
                once(flag, text), flag);
    }

    static boolean isGrace(Map map) {
        FlagManager flags = map.getFlagManager();
        return flags != null && flags.isFlagSet(GoldenDoorScript.PLAYING_AS_GRACE);
    }

    @Override
    public boolean isLocked() {
        return locked.getAsBoolean();
    }

    @Override
    public ArrayList<ScriptAction> loadScriptActions() {
        ArrayList<ScriptAction> actions = new ArrayList<>();
        actions.add(new LockPlayerScriptAction());
        actions.add(new GraceLinesScriptAction(lines));
        // after the ending: the chapter's card comes up, exactly as at the end of Chapter 1 (ChapterOneEndingScript)
        actions.add(new ScriptAction() {
            @Override
            public ScriptState execute() {
                FlagManager flags = map.getFlagManager();
                if (flags != null && flags.isFlagSet(END_CARD_PENDING)) {
                    flags.addFlag(END_CARD_PENDING, false);
                    for (GameListener listener : map.getListeners()) {
                        listener.onWin();
                    }
                }
                return ScriptState.COMPLETED;
            }
        });
        actions.add(new UnlockPlayerScriptAction());
        return actions;
    }
}
