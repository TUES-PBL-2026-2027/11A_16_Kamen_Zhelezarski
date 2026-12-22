package bg.tues.echo12.game;

import java.util.List;
import java.util.Optional;

public interface RoomRepository {

    /** All rooms in the order they should be played. */
    List<RoomSummary> findAll();

    Optional<Room> findById(int roomId);
}
