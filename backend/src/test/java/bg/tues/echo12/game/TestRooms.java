package bg.tues.echo12.game;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds small rooms from a drawing: @ start, X exit, # wall, . floor, a-f plates, s socket, 1-4 levers,
 * A-F doors, G H gates, o crate, ~ ice. A link "aA" means that plate a controls door A.
 */
final class TestRooms {

    private TestRooms() {
    }

    static Room room(int echoLimit, String map, String... links) {
        List<String> rows = map.strip().lines().map(String::strip).toList();
        List<RoomObject> objects = new ArrayList<>();
        Map<Character, Position> marks = new HashMap<>();
        Map<Character, Integer> numbers = new HashMap<>();
        for (int y = 0; y < rows.size(); y++) {
            for (int x = 0; x < rows.get(y).length(); x++) {
                char symbol = rows.get(y).charAt(x);
                Position position = new Position(x, y);
                marks.put(symbol, position);
                ObjectKind kind = kindOf(symbol);
                if (kind != null) {
                    objects.add(new RoomObject(objects.size() + 1, kind, position));
                    numbers.put(symbol, objects.size());
                }
            }
        }
        List<MechanismLink> mechanismLinks = List.of(links).stream()
                .map(link -> new MechanismLink(numbers.get(link.charAt(0)), numbers.get(link.charAt(1))))
                .toList();
        return new Room(1, "Test", "Reach the exit", echoLimit, rows.getFirst().length(), rows.size(),
                marks.get('@'), marks.get('X'), objects, mechanismLinks, List.of());
    }

    /** One letter per step: U D L R move, * pulls a lever, . waits. */
    static List<GameCommand> commands(String keys) {
        return keys.chars().mapToObj(key -> command((char) key)).toList();
    }

    static GameCommand command(char key) {
        return switch (key) {
            case 'U' -> new MoveCommand(Direction.UP);
            case 'D' -> new MoveCommand(Direction.DOWN);
            case 'L' -> new MoveCommand(Direction.LEFT);
            case 'R' -> new MoveCommand(Direction.RIGHT);
            case '*' -> new InteractCommand();
            case '.' -> new WaitCommand();
            default -> throw new IllegalArgumentException("Unknown key " + key);
        };
    }

    private static ObjectKind kindOf(char symbol) {
        return switch (symbol) {
            case '#' -> ObjectKind.WALL;
            case 'a', 'b', 'c', 'd', 'e', 'f' -> ObjectKind.PLATE;
            case 's' -> ObjectKind.SOCKET;
            case '1', '2', '3', '4' -> ObjectKind.LEVER;
            case 'A', 'B', 'C', 'D', 'E', 'F' -> ObjectKind.DOOR;
            case 'G', 'H' -> ObjectKind.GATE;
            case 'o' -> ObjectKind.CRATE;
            case '~' -> ObjectKind.ICE;
            default -> null;
        };
    }
}
