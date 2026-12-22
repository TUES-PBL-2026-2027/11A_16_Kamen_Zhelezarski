package bg.tues.echo12.game;

public enum ObjectKind {
    WALL,
    /** Active while a hero or a crate is on it. */
    PLATE,
    /** Active while a crate is on it. */
    SOCKET,
    /** Stays the way it was last pulled. */
    LEVER,
    /** Open while all its sources are active. */
    DOOR,
    /** Closed while all its sources are active. */
    GATE,
    CRATE,
    /** Breaks when the last one on it steps off. */
    ICE;

    boolean isSource() {
        return this == PLATE || this == SOCKET || this == LEVER;
    }

    boolean isBarrier() {
        return this == DOOR || this == GATE;
    }
}
