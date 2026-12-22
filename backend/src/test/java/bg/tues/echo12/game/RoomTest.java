package bg.tues.echo12.game;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;

import org.junit.jupiter.api.Test;

class RoomTest {

    private static final RoomObject PLATE = new RoomObject(1, ObjectKind.PLATE, new Position(1, 0));
    private static final RoomObject DOOR = new RoomObject(2, ObjectKind.DOOR, new Position(2, 0));

    @Test
    void rejectsAnObjectOutsideTheRoom() {
        RoomObject outside = new RoomObject(1, ObjectKind.WALL, new Position(4, 0));

        assertRejected("outside", List.of(outside), List.of());
    }

    @Test
    void rejectsAnObjectOnTheStart() {
        RoomObject onStart = new RoomObject(1, ObjectKind.WALL, new Position(0, 0));

        assertRejected("taken", List.of(onStart), List.of());
    }

    @Test
    void rejectsADoorThatNothingControls() {
        assertRejected("Nothing controls", List.of(PLATE, DOOR), List.of());
    }

    @Test
    void rejectsALinkThatStartsFromADoor() {
        assertRejected("cannot control", List.of(PLATE, DOOR), List.of(new MechanismLink(2, 2)));
    }

    @Test
    void rejectsALinkThatEndsInAPlate() {
        assertRejected("cannot be controlled", List.of(PLATE, DOOR), List.of(new MechanismLink(1, 1)));
    }

    @Test
    void rejectsALinkToAMissingObject() {
        assertRejected("no object 7", List.of(PLATE, DOOR), List.of(new MechanismLink(1, 7)));
    }

    private static void assertRejected(String message, List<RoomObject> objects, List<MechanismLink> links) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new Room(1, "Test", "Test", 1, 4, 1,
                        new Position(0, 0), new Position(3, 0), objects, links, List.of()))
                .withMessageContaining(message);
    }
}
