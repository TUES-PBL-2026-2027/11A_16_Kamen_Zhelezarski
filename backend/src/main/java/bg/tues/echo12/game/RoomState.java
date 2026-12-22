package bg.tues.echo12.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Everything that changes in a room during one cycle, and the rules by which it changes. */
public class RoomState {

    private final Room room;
    private final List<Position> heroes;
    private final Map<Integer, Position> crates = new HashMap<>();
    private final Map<Position, RoomObject> fixedObjects;
    private final Map<RoomObject, List<RoomObject>> sourcesByBarrier;
    private final Set<Position> pulledLevers;
    private final Set<Position> brokenIce;
    private Set<Position> closedBarriers;

    RoomState(Room room, int heroCount) {
        this.room = room;
        heroes = new ArrayList<>(Collections.nCopies(heroCount, room.spawn()));
        fixedObjects = new HashMap<>();
        sourcesByBarrier = new HashMap<>();
        pulledLevers = new HashSet<>();
        brokenIce = new HashSet<>();
        for (RoomObject object : room.objects()) {
            if (object.kind() == ObjectKind.CRATE) {
                crates.put(object.number(), object.position());
            } else {
                fixedObjects.put(object.position(), object);
            }
            if (object.kind().isBarrier()) {
                sourcesByBarrier.put(object, room.sourcesOf(object));
            }
        }
        closedBarriers = findClosedBarriers();
    }

    /** Lets the room solver try different commands from the same moment. */
    RoomState(RoomState other) {
        room = other.room;
        heroes = new ArrayList<>(other.heroes);
        crates.putAll(other.crates);
        fixedObjects = other.fixedObjects;
        sourcesByBarrier = other.sourcesByBarrier;
        pulledLevers = new HashSet<>(other.pulledLevers);
        brokenIce = new HashSet<>(other.brokenIce);
        closedBarriers = other.closedBarriers;
    }

    /** Every hero acts once, in order. Doors and ice react after everyone has acted. */
    void step(List<GameCommand> commands) {
        List<Position> loadedIce = occupiedIce();
        for (int hero = 0; hero < heroes.size(); hero++) {
            commands.get(hero).execute(this, hero);
        }
        loadedIce.stream().filter(ice -> !isOccupied(ice)).forEach(brokenIce::add);
        closedBarriers = findClosedBarriers();
    }

    void move(int hero, Direction direction) {
        Position target = heroes.get(hero).next(direction);
        if (canEnter(target) && (!hasCrate(target) || pushCrate(target, direction))) {
            heroes.set(hero, target);
        }
    }

    void pullLever(int hero) {
        Position position = heroes.get(hero);
        if (kindAt(position) == ObjectKind.LEVER && !pulledLevers.remove(position)) {
            pulledLevers.add(position);
        }
    }

    boolean isAtExit(int hero) {
        return heroes.get(hero).equals(room.exit());
    }

    List<Position> heroes() {
        return List.copyOf(heroes);
    }

    List<ObjectSnapshot> objects() {
        return room.objects().stream()
                .filter(object -> object.kind() != ObjectKind.WALL)
                .map(object -> new ObjectSnapshot(
                        object.number(), crates.getOrDefault(object.number(), object.position()), isActive(object)))
                .toList();
    }

    private boolean pushCrate(Position from, Direction direction) {
        Position to = from.next(direction);
        if (!canEnter(to) || isOccupied(to)) {
            return false;
        }
        crates.replaceAll((number, position) -> position.equals(from) ? to : position);
        return true;
    }

    /** Someone already inside a closing barrier is never trapped: only entering is forbidden. */
    private boolean canEnter(Position position) {
        return room.contains(position)
                && kindAt(position) != ObjectKind.WALL
                && !closedBarriers.contains(position)
                && !brokenIce.contains(position);
    }

    private boolean isActive(RoomObject object) {
        Position position = object.position();
        return switch (object.kind()) {
            case PLATE -> isOccupied(position);
            case SOCKET -> hasCrate(position);
            case LEVER -> pulledLevers.contains(position);
            case DOOR, GATE -> !closedBarriers.contains(position);
            case ICE -> !brokenIce.contains(position);
            case WALL, CRATE -> true;
        };
    }

    private Set<Position> findClosedBarriers() {
        Set<Position> closed = new HashSet<>();
        sourcesByBarrier.forEach((barrier, sources) -> {
            boolean powered = sources.stream().allMatch(this::isActive);
            if (powered == (barrier.kind() == ObjectKind.GATE)) {
                closed.add(barrier.position());
            }
        });
        return closed;
    }

    private List<Position> occupiedIce() {
        return fixedObjects.values().stream()
                .filter(object -> object.kind() == ObjectKind.ICE)
                .map(RoomObject::position)
                .filter(this::isOccupied)
                .toList();
    }

    private ObjectKind kindAt(Position position) {
        RoomObject object = fixedObjects.get(position);
        return object == null ? null : object.kind();
    }

    private boolean isOccupied(Position position) {
        return heroes.contains(position) || hasCrate(position);
    }

    private boolean hasCrate(Position position) {
        return crates.containsValue(position);
    }
}
