package bg.tues.echo12.storage;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import bg.tues.echo12.game.ProgressRepository;

@Repository
class JdbcProgressRepository implements ProgressRepository {

    private final JdbcClient jdbc;

    JdbcProgressRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void markCompleted(int roomId) {
        jdbc.sql("INSERT INTO room_progress (room_id) VALUES (?) ON CONFLICT (room_id) DO NOTHING")
                .param(roomId)
                .update();
    }
}
