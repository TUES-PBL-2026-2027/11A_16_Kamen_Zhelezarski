package bg.tues.echo12.game;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The unchanging description of a room. {@link RoomState} holds what happens in it during a cycle. */
public record Room(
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
        List<String> hints) {

    public Room {
        objects = List.copyOf(objects);
        links = List.copyOf(links);
        hints = List.copyOf(hints);
        require(echoLimit >= 0, "The echo limit cannot be %d", echoLimit);
        requireFreeCells(objects, spawn, exit, width, height);
        requireValidLinks(objects, links);
    }

    boolean contains(Position position) {
        return isInside(position, width, height);
    }

    List<RoomObject> sourcesOf(RoomObject barrier) {
        return links.stream()
                .filter(link -> link.target() == barrier.number())
                .map(link -> find(objects, link.source()))
                .toList();
    }

    private static boolean isInside(Position position, int width, int height) {
        return position.x() >= 0 && position.x() < width && position.y() >= 0 && position.y() < height;
    }

    private static void requireFreeCells(
            List<RoomObject> objects, Position spawn, Position exit, int width, int height) {
        Set<Position> taken = new HashSet<>(List.of(spawn, exit));
        for (RoomObject object : objects) {
            require(isInside(object.position(), width, height), "Object %d is outside the room", object.number());
            require(taken.add(object.position()), "Object %d is on a taken cell", object.number());
        }
    }

    private static void requireValidLinks(List<RoomObject> objects, List<MechanismLink> links) {
        for (MechanismLink link : links) {
            require(find(objects, link.source()).kind().isSource(), "Object %d cannot control others", link.source());
            require(find(objects, link.target()).kind().isBarrier(), "Object %d cannot be controlled", link.target());
        }
        for (RoomObject object : objects) {
            require(!object.kind().isBarrier() || links.stream().anyMatch(link -> link.target() == object.number()),
                    "Nothing controls barrier %d", object.number());
        }
    }

    private static RoomObject find(List<RoomObject> objects, int number) {
        return objects.stream()
                .filter(object -> object.number() == number)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("There is no object " + number));
    }

    private static void require(boolean condition, String message, int value) {
        if (!condition) {
            throw new IllegalArgumentException(message.formatted(value));
        }
    }
}
