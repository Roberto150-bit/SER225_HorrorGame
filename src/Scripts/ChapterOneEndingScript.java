package Scripts;

import Level.GameListener;
import Level.Script;
import Level.ScriptState;
import ScriptActions.LockPlayerScriptAction;
import ScriptActions.ScriptAction;
import ScriptActions.TextboxScriptAction;
import ScriptActions.UnlockPlayerScriptAction;

import java.util.ArrayList;

// Plays after the Necromancer is defeated: a few closing lines, then the "Chapter 1 Complete" card.
// While it plays, a golden door appears in the left wall of the room (see GoldenDoor).
// The game doesn't end there: the player carries on from the Necromancer's room, and going through the golden door
// turns Dean into Grace and starts the second level (GoldenDoorScript has the rest of this scene).
// The dialogue lives in ENDING_LINES so the story can be edited in one place.
public class ChapterOneEndingScript extends Script {

    public static final String[] ENDING_LINES = {
        "(The Necromancer crumbles to ash.\nThe cold in the room finally lifts.)",
        "DEAN: Whatever you were...\nyou won't hurt anyone else.",
        "(Light seeps through a crack in the wall.\nA door takes shape, edged in warm gold.)",
        "(It's warm. Somehow it feels like\nit's been waiting for him.)"
    };

    @Override
    public ArrayList<ScriptAction> loadScriptActions() {
        ArrayList<ScriptAction> actions = new ArrayList<>();
        actions.add(new LockPlayerScriptAction());
        actions.add(new TextboxScriptAction(ENDING_LINES));

        // the "Chapter 1 Complete" card comes up; the game waits there until the player picks Continue
        actions.add(new ScriptAction() {
            @Override
            public ScriptState execute() {
                for (GameListener listener : map.getListeners()) {
                    listener.onWin();
                }
                return ScriptState.COMPLETED;
            }
        });
        actions.add(new UnlockPlayerScriptAction());
        return actions;
    }
}
