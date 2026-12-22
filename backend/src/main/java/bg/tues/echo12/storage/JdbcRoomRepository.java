package bg.tues.echo12.storage;

import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import bg.tues.echo12.game.RoomRepository;
import bg.tues.echo12.game.RoomSummary;

@Repository
class JdbcRoomRepository implements RoomRepository {

    private final JdbcClient jdbc;

    JdbcRoomRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<RoomSummary> findAll() {
        return jdbc.sql("""
                SELECT room_id AS id, title, echo_limit, completed_at IS NOT NULL AS completed
                FROM rooms LEFT JOIN room_progress USING (room_id)
                ORDER BY play_order
                """).query(RoomSummary.class).list();
    }
}
