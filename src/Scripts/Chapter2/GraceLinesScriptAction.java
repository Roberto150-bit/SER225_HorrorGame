package Scripts.Chapter2;

import Level.Map;
import Level.ScriptState;
import ScriptActions.ScriptAction;
import java.util.function.Function;

// Shows lines in the game's textbox like TextboxScriptAction, except the lines are chosen when the action runs
// (so a script can say one thing the first time and another later, or nothing at all).
// If there's nothing to say, it finishes straight away without opening the textbox.
public class GraceLinesScriptAction extends ScriptAction {

    private final Function<Map, String[]> lines;
    private boolean showing;

    public GraceLinesScriptAction(Function<Map, String[]> lines) {
        this.lines = lines;
    }

    @Override
    public void setup() {
        String[] text = lines.apply(map);
        showing = text != null && text.length > 0;
        if (showing) {
            map.getTextbox().addText(text);
            map.getTextbox().setIsActive(true);
        }
    }

    @Override
    public ScriptState execute() {
        if (showing && !map.getTextbox().isTextQueueEmpty()) {
            return ScriptState.RUNNING;
        }
        return ScriptState.COMPLETED;
    }

    @Override
    public void cleanup() {
        if (showing) {
            map.getTextbox().setIsActive(false);
        }
    }
}
