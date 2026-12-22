package bg.tues.echo12.api;

import java.util.List;

import bg.tues.echo12.game.GameSession;
import bg.tues.echo12.game.MechanismLink;
import bg.tues.echo12.game.Position;
import bg.tues.echo12.game.Room;
import bg.tues.echo12.game.RoomObject;

/** A room as the browser needs it to draw it, without the text of the hints. */
record RoomView(
        int id,
        String title,
        String goal,
        int echoLimit,
        int width,
        int height,
        Position spawn,
        Position exit,
        List<RoomObject> objects,
        List<MechanismLink> links,
        int hintCount,
        int cycleSeconds,
        int stepsPerCycle) {

    static RoomView of(Room room) {
        return new RoomView(room.id(), room.title(), room.goal(), room.echoLimit(), room.width(), room.height(),
                room.spawn(), room.exit(), room.objects(), room.links(), room.hints().size(),
                GameSession.CYCLE_SECONDS, GameSession.STEPS_PER_CYCLE);
    }
}
