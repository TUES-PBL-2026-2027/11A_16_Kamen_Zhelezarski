package bg.tues.echo12.game;

import java.util.UUID;

/** What the player gets when entering a room: the number of the game and the beginning of the first cycle. */
public record NewGame(UUID id, CycleSnapshot cycle) {
}
