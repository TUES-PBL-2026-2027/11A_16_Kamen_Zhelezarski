package bg.tues.echo12.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class GameServiceTest {

    private static final Room ROOM = TestRooms.room(1, "@.X");

    private final List<Integer> completedRooms = new ArrayList<>();
    private final GameService service = new GameService(new SingleRoom(), completedRooms::add);

    @Test
    void solvingARoomSavesTheProgress() {
        UUID game = service.enterRoom(ROOM.id());

        service.step(game, TestRooms.command('R'));
        assertThat(completedRooms).isEmpty();

        service.step(game, TestRooms.command('R'));
        assertThat(completedRooms).containsExactly(ROOM.id());
    }

    @Test
    void twoGamesInTheSameRoomAreIndependent() {
        UUID first = service.enterRoom(ROOM.id());
        UUID second = service.enterRoom(ROOM.id());

        service.step(first, TestRooms.command('R'));

        assertThat(service.startCycle(second).heroes()).containsExactly(new Position(0, 0));
    }

    @Test
    void unknownRoomsAndGamesAreReported() {
        assertThatThrownBy(() -> service.enterRoom(99)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.startCycle(UUID.randomUUID())).isInstanceOf(NotFoundException.class);
    }

    @Test
    void forgetsTheOldestGameWhenThereAreTooMany() {
        UUID oldest = service.enterRoom(ROOM.id());
        UUID second = service.enterRoom(ROOM.id());
        for (int game = 2; game <= GameService.MAX_SESSIONS; game++) {
            service.enterRoom(ROOM.id());
        }

        assertThatThrownBy(() -> service.startCycle(oldest)).isInstanceOf(NotFoundException.class);
        assertThat(service.startCycle(second).step()).isZero();
    }

    private static class SingleRoom implements RoomRepository {

        @Override
        public List<RoomSummary> findAll() {
            return List.of(new RoomSummary(ROOM.id(), ROOM.title(), ROOM.echoLimit(), false));
        }

        @Override
        public Optional<Room> findById(int roomId) {
            return roomId == ROOM.id() ? Optional.of(ROOM) : Optional.empty();
        }
    }
}
