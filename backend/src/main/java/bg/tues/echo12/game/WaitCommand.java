package bg.tues.echo12.game;

public record WaitCommand() implements GameCommand {

    @Override
    public void execute(RoomState room, int hero) {
        // Standing still is a decision too: it keeps plates pressed.
    }
}
