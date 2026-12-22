package bg.tues.echo12.game;

import java.util.ArrayList;
import java.util.List;

/** Passes on what the player presses and remembers it, so that it can become an echo. */
class LiveInput implements CommandSource {

    private final List<GameCommand> recording = new ArrayList<>();
    private GameCommand pressed = new WaitCommand();

    void press(GameCommand command) {
        pressed = command;
    }

    @Override
    public GameCommand next() {
        GameCommand command = pressed;
        pressed = new WaitCommand();
        recording.add(command);
        return command;
    }

    List<GameCommand> recording() {
        return List.copyOf(recording);
    }
}
