package bg.tues.echo12.game;

import java.util.List;

/** What the player sees after a step. Echoes come first in {@code heroes}, the player is last. */
public record CycleSnapshot(
        int step, boolean solved, boolean over, List<Position> heroes, List<ObjectSnapshot> objects) {
}
