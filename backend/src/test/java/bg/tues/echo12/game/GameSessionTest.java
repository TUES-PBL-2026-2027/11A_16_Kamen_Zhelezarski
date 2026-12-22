package bg.tues.echo12.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class GameSessionTest {

    private static final Room PLATE_AND_DOOR = TestRooms.room(1, "a@.AX", "aA");

    @Test
    void echoHoldsThePlateWhileThePlayerPassesTheDoor() {
        GameSession session = new GameSession(PLATE_AND_DOOR);
        play(session, "L");
        session.keepAsEcho();

        play(session, "RRR");

        assertThat(session.isSolved()).isTrue();
    }

    @Test
    void echoRepeatsTheCommandAndNotItsResult() {
        Room room = TestRooms.room(1, "a@AX", "aA");
        GameSession session = new GameSession(room);
        play(session, ".RR");
        assertThat(hero(session, 0)).as("the door is closed during the recording").isEqualTo(new Position(1, 0));
        session.keepAsEcho();

        play(session, "L..");

        assertThat(hero(session, 0)).as("the same commands pass the open door").isEqualTo(new Position(3, 0));
    }

    @Test
    void onlyThePlayerCanSolveTheRoom() {
        GameSession session = new GameSession(TestRooms.room(1, "@.X"));
        play(session, "RR");
        assertThat(session.isSolved()).isTrue();
        session.keepAsEcho();

        play(session, "...");

        assertThat(hero(session, 0)).isEqualTo(new Position(2, 0));
        assertThat(session.isSolved()).isFalse();
    }

    @Test
    void newCycleReturnsTheRoomToItsBeginning() {
        GameSession session = new GameSession(TestRooms.room(0, "@oaAX", "aA"));
        CycleSnapshot beginning = session.snapshot();
        play(session, "R");

        session.startCycle();

        assertThat(session.snapshot()).isEqualTo(beginning);
    }

    @Test
    void echoStandsStillAfterItsRecordingEnds() {
        GameSession session = new GameSession(PLATE_AND_DOOR);
        play(session, "L");
        session.keepAsEcho();

        play(session, "....");

        assertThat(hero(session, 0)).isEqualTo(new Position(0, 0));
    }

    @Test
    void cycleEndsAfterTwelveSeconds() {
        GameSession session = new GameSession(PLATE_AND_DOOR);

        play(session, ".".repeat(GameSession.STEPS_PER_CYCLE));

        assertThat(session.snapshot().over()).isTrue();
        assertThat(session.snapshot().solved()).isFalse();
        assertThatThrownBy(() -> play(session, ".")).isInstanceOf(NotAllowedException.class);
    }

    @Test
    void echoAboveTheLimitIsRejectedAndTheFirstOneStays() {
        GameSession session = new GameSession(PLATE_AND_DOOR);
        play(session, "L");
        session.keepAsEcho();
        play(session, "R");

        assertThatThrownBy(session::keepAsEcho).isInstanceOf(NotAllowedException.class);

        session.startCycle();
        play(session, ".");
        assertThat(hero(session, 0)).isEqualTo(new Position(0, 0));
    }

    @Test
    void replacedEchoFollowsTheNewRecording() {
        GameSession session = new GameSession(PLATE_AND_DOOR);
        play(session, "L");
        session.keepAsEcho();
        play(session, "R");

        session.replaceEcho(0);

        play(session, ".");
        assertThat(hero(session, 0)).isEqualTo(new Position(2, 0));
    }

    @Test
    void removedEchoNoLongerActs() {
        GameSession session = new GameSession(PLATE_AND_DOOR);
        play(session, "L");
        session.keepAsEcho();

        session.removeEcho(0);

        assertThat(session.snapshot().heroes()).hasSize(1);
    }

    @Test
    void emptyRecordingCannotBecomeAnEcho() {
        GameSession session = new GameSession(PLATE_AND_DOOR);

        assertThatThrownBy(session::keepAsEcho).isInstanceOf(NotAllowedException.class);
    }

    @Test
    void missingEchoCannotBeReplacedOrRemoved() {
        GameSession session = new GameSession(PLATE_AND_DOOR);
        play(session, "L");

        assertThatThrownBy(() -> session.replaceEcho(0)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> session.removeEcho(-1)).isInstanceOf(NotFoundException.class);
    }

    private static void play(GameSession session, String keys) {
        TestRooms.commands(keys).forEach(session::step);
    }

    private static Position hero(GameSession session, int index) {
        return session.snapshot().heroes().get(index);
    }
}
