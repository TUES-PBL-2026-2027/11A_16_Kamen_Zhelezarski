package bg.tues.echo12.game;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/** What the player can do. Keeps the games in progress in memory and the completed rooms in storage. */
public class GameService {

    static final int MAX_SESSIONS = 500;

    private final RoomRepository rooms;
    private final ProgressRepository progress;
    /** Ordered by last use. When there are too many games, the one that was left longest ago is forgotten. */
    private final Map<UUID, GameSession> sessions = new LinkedHashMap<>(16, 0.75f, true) {
        private static final long serialVersionUID = 1L;

        @Override
        protected boolean removeEldestEntry(Map.Entry<UUID, GameSession> eldest) {
            return size() > MAX_SESSIONS;
        }
    };

    public GameService(RoomRepository rooms, ProgressRepository progress) {
        this.rooms = rooms;
        this.progress = progress;
    }

    public List<RoomSummary> rooms() {
        return rooms.findAll();
    }

    public Room room(int roomId) {
        return rooms.findById(roomId).orElseThrow(() -> new NotFoundException("There is no room " + roomId));
    }

    public synchronized NewGame enterRoom(int roomId) {
        UUID sessionId = UUID.randomUUID();
        GameSession session = new GameSession(room(roomId));
        sessions.put(sessionId, session);
        return new NewGame(sessionId, session.snapshot());
    }

    public CycleSnapshot step(UUID sessionId, GameCommand command) {
        return change(sessionId, session -> {
            session.step(command);
            if (session.isSolved()) {
                progress.markCompleted(session.roomId());
            }
        });
    }

    public CycleSnapshot startCycle(UUID sessionId) {
        return change(sessionId, GameSession::startCycle);
    }

    public CycleSnapshot keepAsEcho(UUID sessionId) {
        return change(sessionId, GameSession::keepAsEcho);
    }

    public CycleSnapshot replaceEcho(UUID sessionId, int index) {
        return change(sessionId, session -> session.replaceEcho(index));
    }

    public CycleSnapshot removeEcho(UUID sessionId, int index) {
        return change(sessionId, session -> session.removeEcho(index));
    }

    /** Synchronized, because requests for the same game may arrive at the same time. */
    private synchronized CycleSnapshot change(UUID sessionId, Consumer<GameSession> action) {
        GameSession session = sessions.get(sessionId);
        if (session == null) {
            throw new NotFoundException("There is no game " + sessionId);
        }
        action.accept(session);
        return session.snapshot();
    }
}
