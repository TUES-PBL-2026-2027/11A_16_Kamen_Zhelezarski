package bg.tues.echo12.game;

/**
 * An object after a step. Active means pressed for a plate or a socket, pulled for a lever,
 * open for a barrier and unbroken for ice.
 */
public record ObjectSnapshot(int number, Position position, boolean active) {
}
