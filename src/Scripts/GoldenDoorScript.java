package Scripts;

import Engine.SoundPlayer;
import Level.FlagManager;
import Level.Script;
import Level.ScriptState;
import Maps.HouseEntranceHallMap;
import ScriptActions.ChangeMapScriptAction;
import ScriptActions.LockPlayerScriptAction;
import ScriptActions.ScriptAction;
import ScriptActions.TextboxScriptAction;
import ScriptActions.UnlockPlayerScriptAction;
import Utils.Direction;

import java.util.ArrayList;

// Going through the golden door that appears in the wall of the Necromancer's room: Dean steps into the light and becomes Grace,
// and the second level starts as she comes up through the cellar door in the house's entrance hall.
// It sets PLAYING_AS_GRACE, which PlayLevelScreen reads to play as Grace from then on (also after restarting from a
// checkpoint), and which locks the cellar door behind her so she can't go back down to the dungeon.
// The dialogue lives in CROSSING_LINES so the story can be edited in one place.
public class GoldenDoorScript extends Script {
    public static final String PLAYING_AS_GRACE = "playing_as_grace";

    public static final String[] CROSSING_LINES = {
        "(Dean reaches for the door. The light spills\nover his hands, his arms, his face.)",
        "(It doesn't burn. It feels like waking up\nfrom a dream that was never his.)",
        "(His name drifts away from him.\nSomeone else's settles in its place.)",
        "GRACE: ...Grace.\nMy name is Grace.",
        "GRACE: I don't know how long I've been\nasleep in this house. But I'm awake now."
    };

    @Override
    public ArrayList<ScriptAction> loadScriptActions() {
        ArrayList<ScriptAction> actions = new ArrayList<>();
        actions.add(new LockPlayerScriptAction());
        actions.add(new TextboxScriptAction(CROSSING_LINES));
        actions.add(new ScriptAction() {
            @Override
            public ScriptState execute() {
                FlagManager flags = map.getFlagManager();
                if (flags != null) {
                    flags.addFlag(PLAYING_AS_GRACE, true);
                }
                SoundPlayer.play("openingDoor.wav");
                return ScriptState.COMPLETED;
            }
        });
        actions.add(new UnlockPlayerScriptAction());
        actions.add(new ChangeMapScriptAction(HouseEntranceHallMap::new,
                HouseEntranceHallMap.FROM_BELOW_X, HouseEntranceHallMap.FROM_BELOW_Y, Direction.DOWN));
        return actions;
    }
}
