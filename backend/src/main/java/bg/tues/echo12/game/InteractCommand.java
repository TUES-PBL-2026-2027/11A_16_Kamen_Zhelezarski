package bg.tues.echo12.game;

public record InteractCommand() implements GameCommand {

    @Override
    public void execute(RoomState room, int hero) {
        room.pullLever(hero);
    }
}
