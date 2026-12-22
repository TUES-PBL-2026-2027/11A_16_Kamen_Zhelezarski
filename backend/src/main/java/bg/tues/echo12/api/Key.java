package bg.tues.echo12.api;

import bg.tues.echo12.game.Direction;
import bg.tues.echo12.game.GameCommand;
import bg.tues.echo12.game.InteractCommand;
import bg.tues.echo12.game.MoveCommand;
import bg.tues.echo12.game.WaitCommand;

/** The keys the browser may send. */
enum Key {
    UP,
    DOWN,
    LEFT,
    RIGHT,
    INTERACT,
    WAIT;

    GameCommand toCommand() {
        return switch (this) {
            case UP -> new MoveCommand(Direction.UP);
            case DOWN -> new MoveCommand(Direction.DOWN);
            case LEFT -> new MoveCommand(Direction.LEFT);
            case RIGHT -> new MoveCommand(Direction.RIGHT);
            case INTERACT -> new InteractCommand();
            case WAIT -> new WaitCommand();
        };
    }
}
