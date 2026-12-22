package bg.tues.echo12.game;

/** An object at its starting position. The number is unique within the room. */
public record RoomObject(int number, ObjectKind kind, Position position) {
}
