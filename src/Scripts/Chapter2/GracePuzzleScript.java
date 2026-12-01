package Scripts.Chapter2;

import EnhancedMapTiles.PuzzleObject;
import Level.Map;
import Level.Script;
import Puzzles.PuzzleConfig;
import Puzzles.PuzzleDifficulty;
import Puzzles.PuzzleId;
import Puzzles.PuzzleManager;
import ScriptActions.LockPlayerScriptAction;
import ScriptActions.PuzzleScriptAction;
import ScriptActions.ScriptAction;
import ScriptActions.UnlockPlayerScriptAction;
import java.util.ArrayList;
import java.util.Arrays;

// A Chapter 2 puzzle: exactly what PuzzleScript does (the puzzle window, XP once, the checkpoint), then, once the
// window is closed after the puzzle's first solve, Grace's reaction to it and any turning point the new total reaches.
// The puzzle itself is untouched; this only adds lines after it.
public class GracePuzzleScript extends Script {

    // the difficulty the Chapter 2 puzzles are played at (most of Chapter 1's are hard too)
    public static final PuzzleDifficulty DIFFICULTY = PuzzleDifficulty.HARD;

    private final PuzzleConfig config;

    public GracePuzzleScript(PuzzleConfig config) {
        this.config = config;
    }

    // puts a Chapter 2 puzzle on a tile: the usual puzzle object (sprite, sparkle, window), with Grace's lines after it
    public static PuzzleObject at(Map map, int tileX, int tileY, String instanceId, PuzzleId type) {
        PuzzleConfig config = new PuzzleConfig(instanceId, type, DIFFICULTY);
        PuzzleObject puzzle = new PuzzleObject(map.getMapTile(tileX, tileY).getLocation(), config);
        puzzle.setInteractScript(new GracePuzzleScript(config));
        return puzzle;
    }

    @Override
    public ArrayList<ScriptAction> loadScriptActions() {
        ArrayList<ScriptAction> actions = new ArrayList<>();
        actions.add(new LockPlayerScriptAction());
        actions.add(new PuzzleScriptAction(config));
        actions.add(new GraceLinesScriptAction(this::linesAfterPuzzle));
        actions.add(new UnlockPlayerScriptAction());
        return actions;
    }

    private String[] linesAfterPuzzle(Map map) {
        String id = config.getInstanceId();
        if (!GraceScript.isGrace(map) || !PuzzleManager.isCompleted(id)
                || !GraceStory.firstTime(map.getFlagManager(), GraceStory.PUZZLE_FLAG_PREFIX + id)) {
            return null;
        }
        ArrayList<String> lines = new ArrayList<>(Arrays.asList(GraceStory.puzzleLines(id)));
        int solved = GraceStory.puzzlesSolved();
        String[] milestone = GraceStory.milestoneLines(solved);
        if (milestone.length > 0 && GraceStory.firstTime(map.getFlagManager(), GraceStory.MILESTONE_FLAG_PREFIX + solved)) {
            lines.addAll(Arrays.asList(milestone));
        }
        return lines.toArray(new String[0]);
    }
}
