package bg.tues.echo12.game;

public record MoveCommand(Direction direction) implements GameCommand {

    @Override
    public void execute(RoomState room, int hero) {
        room.move(hero, direction);
    }
}
