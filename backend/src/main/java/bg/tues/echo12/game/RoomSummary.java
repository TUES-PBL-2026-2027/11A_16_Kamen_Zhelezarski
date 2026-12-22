package bg.tues.echo12.game;

/** What the room list shows before a room is opened. */
public record RoomSummary(int id, String title, int echoLimit, boolean completed) {
}
