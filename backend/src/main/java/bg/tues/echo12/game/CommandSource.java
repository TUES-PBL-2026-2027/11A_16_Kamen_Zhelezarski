package bg.tues.echo12.game;

/** Where a hero gets the command for each step: from the player or from a recording. */
interface CommandSource {

    GameCommand next();
}
