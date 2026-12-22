package bg.tues.echo12.storage;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import bg.tues.echo12.game.MechanismLink;
import bg.tues.echo12.game.ObjectKind;
import bg.tues.echo12.game.Position;
import bg.tues.echo12.game.Room;
import bg.tues.echo12.game.RoomObject;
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

    /** One transaction, so that the four queries share one connection and see the same moment of the database. */
    @Override
    @Transactional(readOnly = true)
    public Optional<Room> findById(int roomId) {
        return jdbc.sql("SELECT * FROM rooms WHERE room_id = ?")
                .param(roomId)
                .query((row, rowNumber) -> toRoom(row))
                .optional();
    }

    private Room toRoom(ResultSet row) throws SQLException {
        int roomId = row.getInt("room_id");
        return new Room(
                roomId,
                row.getString("title"),
                row.getString("goal_text"),
                row.getInt("echo_limit"),
                row.getInt("width"),
                row.getInt("height"),
                new Position(row.getInt("spawn_x"), row.getInt("spawn_y")),
                new Position(row.getInt("exit_x"), row.getInt("exit_y")),
                findObjects(roomId),
                findLinks(roomId),
                findHints(roomId));
    }

    private List<RoomObject> findObjects(int roomId) {
        return jdbc.sql("SELECT object_no, kind, x, y FROM room_objects WHERE room_id = ? ORDER BY object_no")
                .param(roomId)
                .query((row, rowNumber) -> new RoomObject(
                        row.getInt("object_no"),
                        ObjectKind.valueOf(row.getString("kind").toUpperCase(Locale.ROOT)),
                        new Position(row.getInt("x"), row.getInt("y"))))
                .list();
    }

    private List<MechanismLink> findLinks(int roomId) {
        return jdbc.sql("SELECT source_no, target_no FROM mechanism_links WHERE room_id = ?")
                .param(roomId)
                .query((row, rowNumber) -> new MechanismLink(row.getInt("source_no"), row.getInt("target_no")))
                .list();
    }

    private List<String> findHints(int roomId) {
        return jdbc.sql("SELECT hint_text FROM room_hints WHERE room_id = ? ORDER BY hint_order")
                .param(roomId)
                .query(String.class)
                .list();
    }
}
