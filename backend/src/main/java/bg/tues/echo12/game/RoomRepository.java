package bg.tues.echo12.game;

import java.util.List;

public interface RoomRepository {

    /** All rooms in the order they should be played. */
    List<RoomSummary> findAll();
}
