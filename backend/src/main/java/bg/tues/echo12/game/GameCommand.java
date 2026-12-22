package bg.tues.echo12.game;

/**
 * What a hero does in one step. An echo executes the same command again in a later cycle,
 * where the result may differ because the room is in a different state.
 */
public interface GameCommand {

    void execute(RoomState room, int hero);
}
