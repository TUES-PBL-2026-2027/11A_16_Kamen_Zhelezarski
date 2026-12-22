package bg.tues.echo12.game;

import java.util.Iterator;
import java.util.List;

/** Repeats a recording step by step and stands still after its end. */
class RecordedInput implements CommandSource {

    private final Iterator<GameCommand> commands;

    RecordedInput(List<GameCommand> recording) {
        commands = recording.iterator();
    }

    @Override
    public GameCommand next() {
        return commands.hasNext() ? commands.next() : new WaitCommand();
    }
}
