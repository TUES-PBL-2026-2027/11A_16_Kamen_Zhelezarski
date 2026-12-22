package bg.tues.echo12.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

class RoomStateTest {

    @Test
    void wallsAndTheEdgeOfTheRoomStopTheHero() {
        RoomState state = new RoomState(TestRooms.room(0, "@#X"), 1);

        play(state, "RUDL");

        assertThat(state.heroes()).containsExactly(new Position(0, 0));
    }

    @Test
    void doorIsOpenOnlyWhileItsPlateIsPressed() {
        Room room = TestRooms.room(1, "a@.AX", "aA");
        RoomState state = new RoomState(room, 2);

        play(state, "L...", ".RR.");
        assertThat(state.heroes().get(1)).isEqualTo(new Position(3, 0));
        assertThat(isOpen(room, state)).isTrue();

        play(state, "R", ".");
        assertThat(isOpen(room, state)).isFalse();
    }

    @Test
    void doorReactsAfterEveryoneHasActed() {
        RoomState state = new RoomState(TestRooms.room(1, "a@AX", "aA"), 2);

        play(state, "L", "R");
        assertThat(state.heroes().get(1)).isEqualTo(new Position(1, 0));

        play(state, "R", "R");
        assertThat(state.heroes().get(1)).isEqualTo(new Position(2, 0));
    }

    @Test
    void closedDoorCannotBeEntered() {
        RoomState state = new RoomState(TestRooms.room(0, "a@AX", "aA"), 1);

        play(state, "RRR");

        assertThat(state.heroes()).containsExactly(new Position(1, 0));
    }

    @Test
    void heroInsideAClosingDoorCanStillLeave() {
        RoomState state = new RoomState(TestRooms.room(1, "a@AX", "aA"), 2);

        play(state, "L.RR", ".R.R");

        assertThat(state.isAtExit(1)).isTrue();
    }

    @Test
    void doorWithTwoSourcesNeedsBoth() {
        Room room = TestRooms.room(1, """
                a@b
                XA.
                """, "aA", "bA");

        RoomState onePlate = new RoomState(room, 2);
        play(onePlate, "L", ".");
        assertThat(isOpen(room, onePlate)).isFalse();

        RoomState bothPlates = new RoomState(room, 2);
        play(bothPlates, "L", "R");
        assertThat(isOpen(room, bothPlates)).isTrue();
    }

    @Test
    void gateIsClosedWhileItsPlateIsPressed() {
        RoomState state = new RoomState(TestRooms.room(1, "a@GX", "aG"), 2);

        play(state, "L..", ".RR");
        assertThat(state.heroes().get(1)).isEqualTo(new Position(1, 0));

        play(state, "R.", ".R");
        assertThat(state.heroes().get(1)).isEqualTo(new Position(2, 0));
    }

    @Test
    void gateWithTwoSourcesClosesOnlyForBoth() {
        Room room = TestRooms.room(1, """
                a@b
                XG.
                """, "aG", "bG");
        RoomState state = new RoomState(room, 2);

        play(state, "L", ".");
        assertThat(isOpen(room, state)).isTrue();

        play(state, ".", "R");
        assertThat(isOpen(room, state)).isFalse();
    }

    @Test
    void secondPullReturnsTheLever() {
        Room room = TestRooms.room(0, "1@AX", "1A");

        RoomState pulledOnce = new RoomState(room, 1);
        play(pulledOnce, "L*");
        assertThat(isOpen(room, pulledOnce)).isTrue();

        RoomState pulledTwice = new RoomState(room, 1);
        play(pulledTwice, "L**");
        assertThat(isOpen(room, pulledTwice)).isFalse();
    }

    @Test
    void interactingAwayFromALeverDoesNothing() {
        Room room = TestRooms.room(0, "1@AX", "1A");
        RoomState state = new RoomState(room, 1);

        play(state, "*");

        assertThat(isOpen(room, state)).isFalse();
    }

    @Test
    void crateMovesWithTheHeroAndPressesAPlate() {
        Room room = TestRooms.room(0, "@oaAX", "aA");
        RoomState state = new RoomState(room, 1);

        play(state, "R");

        assertThat(state.heroes()).containsExactly(new Position(1, 0));
        assertThat(isOpen(room, state)).isTrue();
    }

    @Test
    void crateInACornerStaysThere() {
        RoomState state = new RoomState(TestRooms.room(0, """
                @o
                X.
                """), 1);

        play(state, "R");

        assertThat(state.heroes()).containsExactly(new Position(0, 0));
    }

    @Test
    void crateCannotBePushedIntoACrateOrAHero() {
        RoomState crates = new RoomState(TestRooms.room(0, "@oo.X"), 1);
        play(crates, "R");
        assertThat(crates.heroes()).containsExactly(new Position(0, 0));

        RoomState heroes = new RoomState(TestRooms.room(1, """
                @o.
                ..X
                """), 2);
        play(heroes, "DRRU.", "....R");
        assertThat(heroes.heroes()).containsExactly(new Position(2, 0), new Position(0, 0));
    }

    @Test
    void echoActsBeforeThePlayer() {
        RoomState state = new RoomState(TestRooms.room(1, """
                @o.
                ..X
                """), 2);

        play(state, "DRRUD", "....R");

        assertThat(state.heroes()).containsExactly(new Position(2, 1), new Position(1, 0));
    }

    @Test
    void crateIsStoppedByAWallAClosedDoorAndBrokenIce() {
        RoomState wall = new RoomState(TestRooms.room(0, "@o#X"), 1);
        play(wall, "R");
        assertThat(wall.heroes()).containsExactly(new Position(0, 0));

        RoomState door = new RoomState(TestRooms.room(0, "@oAXa", "aA"), 1);
        play(door, "R");
        assertThat(door.heroes()).containsExactly(new Position(0, 0));

        RoomState brokenIce = new RoomState(TestRooms.room(0, """
                ~o.X
                @...
                """), 1);
        play(brokenIce, "UDRRUL");
        assertThat(brokenIce.heroes()).containsExactly(new Position(2, 0));
    }

    @Test
    void socketIgnoresHeroesAndReactsToACrate() {
        Room heroOnSocket = TestRooms.room(0, "@sAXo", "sA");
        RoomState hero = new RoomState(heroOnSocket, 1);
        play(hero, "R");
        assertThat(isOpen(heroOnSocket, hero)).isFalse();

        Room crateOnSocket = TestRooms.room(0, "@osAX", "sA");
        RoomState crate = new RoomState(crateOnSocket, 1);
        play(crate, "R");
        assertThat(isOpen(crateOnSocket, crate)).isTrue();
    }

    @Test
    void iceBreaksBehindTheHero() {
        RoomState state = new RoomState(TestRooms.room(0, "@~.X"), 1);

        play(state, "RRL");

        assertThat(state.heroes()).containsExactly(new Position(2, 0));
    }

    @Test
    void iceHoldsForAHeroRightBehindAnother() {
        RoomState together = new RoomState(TestRooms.room(1, "@~.X"), 2);
        play(together, "RR.", ".RR");
        assertThat(together.heroes()).containsExactly(new Position(2, 0), new Position(2, 0));

        RoomState tooLate = new RoomState(TestRooms.room(1, "@~.X"), 2);
        play(tooLate, "RR.", "..R");
        assertThat(tooLate.heroes()).containsExactly(new Position(2, 0), new Position(0, 0));
    }

    /** Plays the same number of steps for every hero. */
    private static void play(RoomState state, String... keysByHero) {
        IntStream.range(0, keysByHero[0].length())
                .mapToObj(step -> List.of(keysByHero).stream()
                        .map(keys -> TestRooms.command(keys.charAt(step)))
                        .toList())
                .forEach(state::step);
    }

    private static boolean isOpen(Room room, RoomState state) {
        int barrier = room.objects().stream()
                .filter(object -> object.kind().isBarrier())
                .findFirst().orElseThrow().number();
        return state.objects().stream()
                .filter(object -> object.number() == barrier)
                .findFirst().orElseThrow().active();
    }
}
