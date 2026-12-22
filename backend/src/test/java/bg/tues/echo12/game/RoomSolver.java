package bg.tues.echo12.game;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Tries every possible game with the real rules. All versions of the hero act in the same cycle,
 * so it searches for commands for all of them at once, step by step.
 */
final class RoomSolver {

    private static final List<GameCommand> COMMANDS = TestRooms.commands("UDLR*.");

    private RoomSolver() {
    }

    static boolean canSolve(Room room, int echoes) {
        int player = echoes;
        List<List<GameCommand>> choices = choicesFor(echoes + 1);
        List<RoomState> reached = List.of(new RoomState(room, echoes + 1));
        Set<Moment> seen = new HashSet<>();
        for (int step = 0; step < GameSession.STEPS_PER_CYCLE; step++) {
            List<RoomState> next = new ArrayList<>();
            for (RoomState state : reached) {
                for (List<GameCommand> commands : choices) {
                    RoomState changed = new RoomState(state);
                    changed.step(commands);
                    if (changed.isAtExit(player)) {
                        return true;
                    }
                    if (seen.add(new Moment(changed.heroes(), changed.objects()))) {
                        next.add(changed);
                    }
                }
            }
            reached = next;
        }
        return false;
    }

    /** Every combination of one command per hero. */
    private static List<List<GameCommand>> choicesFor(int heroes) {
        List<List<GameCommand>> choices = List.of(List.of());
        for (int hero = 0; hero < heroes; hero++) {
            choices = choices.stream()
                    .flatMap(start -> COMMANDS.stream().map(command -> append(start, command)))
                    .toList();
        }
        return choices;
    }

    private static List<GameCommand> append(List<GameCommand> start, GameCommand command) {
        return Stream.concat(start.stream(), Stream.of(command)).toList();
    }

    private record Moment(List<Position> heroes, List<ObjectSnapshot> objects) {
    }
}
