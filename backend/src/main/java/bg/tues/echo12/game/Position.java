package bg.tues.echo12.game;

/** A cell of the room. The top left cell is (0, 0). */
public record Position(int x, int y) {

    Position next(Direction direction) {
        return new Position(x + direction.dx, y + direction.dy);
    }
}
