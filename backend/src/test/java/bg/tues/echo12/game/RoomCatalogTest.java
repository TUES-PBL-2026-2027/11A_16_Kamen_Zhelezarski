package bg.tues.echo12.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;

import bg.tues.echo12.DatabaseTest;

/** Proves for every room in the database that it can be solved and that it needs all its echoes. */
@DatabaseTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class RoomCatalogTest {

    private static final int SPARE_STEPS = 12;

    /** One recording per echo and the player's own cycle at the end. See {@link TestRooms#commands}. */
    private static final Map<Integer, List<String>> SOLUTIONS = Map.of(
            1, List.of("UU", "RRRRRRRRR"),
            2, List.of("UUDU", "RRRRRRRRR"),
            3, List.of("UURRRRRRRRR", "UU...DDDDRRRRRRRRR"),
            4, List.of("UDRRRURRRDLLLLLLLLDDLUUU", "LLLUU.....DD.DDD.RRRRRRRRRR"),
            5, List.of(".RRRRR..RU", "RRRRRRRRRRDDLLLL"),
            6, List.of(".RRRRRRRRUURR", "UU*...*DDDDRRRRRRRRRR"),
            7, List.of("UU..RRRRRR..RRRRR", "DDRRRR..RRRRR...RRR"),
            8, List.of("UUDDRRRRDDRRRU", "UUDDRRRRUURRR", "UURR*DDRRR.RRRRRR"),
            9, List.of("DLLLUU........RRRRDLLLU", "ULLL.......DD.UU", "U.DRRRURRRDLLLL.LDDDRRRRRR"),
            10, List.of("U....DRRURRR*DLLLLLLLU", "U..LLL...........DDDD", "DLLDDL...........RRRRRRRRR"));

    @Autowired
    private RoomRepository rooms;

    private Stream<Room> rooms() {
        return rooms.findAll().stream().map(room -> rooms.findById(room.id()).orElseThrow());
    }

    @Test
    void everyRoomHasASolutionHere() {
        assertThat(rooms().map(Room::id)).containsExactlyInAnyOrderElementsOf(SOLUTIONS.keySet());
    }

    @ParameterizedTest
    @MethodSource("rooms")
    void roomCanBeSolvedWithTimeToSpare(Room room) {
        List<String> recordings = SOLUTIONS.get(room.id());
        GameSession session = new GameSession(room);
        for (String echo : recordings.subList(0, recordings.size() - 1)) {
            TestRooms.commands(echo).forEach(session::step);
            session.keepAsEcho();
        }

        TestRooms.commands(recordings.getLast()).forEach(session::step);

        assertThat(session.isSolved()).isTrue();
        assertThat(session.snapshot().step()).isLessThanOrEqualTo(GameSession.STEPS_PER_CYCLE - SPARE_STEPS);
    }

    @ParameterizedTest
    @MethodSource("rooms")
    void roomNeedsAllItsEchoes(Room room) {
        assertThat(RoomSolver.canSolve(room, room.echoLimit() - 1)).isFalse();
    }

    @Test
    void solverFindsASolutionWhenThereIsOne() {
        assertThat(rooms().filter(room -> room.echoLimit() == 1))
                .isNotEmpty()
                .allMatch(room -> RoomSolver.canSolve(room, 1));
    }

    @ParameterizedTest
    @MethodSource("rooms")
    void roomHasThreeHints(Room room) {
        assertThat(room.hints()).hasSize(3);
    }
}
